package com.example.automation

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.graphics.Path
import android.graphics.Rect
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import com.example.data.DataToggleMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

data class DataToggleResult(
    val success: Boolean,
    val methodUsed: String,
    val detail: String,
)

class MobileDataController(private val service: AccessibilityService) {

    fun readMobileDataState(): Boolean? {
        return readMobileDataEnabled(service)
    }

    suspend fun setMobileDataEnabled(
        enable: Boolean,
        mode: DataToggleMode,
    ): DataToggleResult {
        return when (mode) {
            DataToggleMode.ROOT -> toggleViaRoot(enable)
            DataToggleMode.QUICK_SETTINGS -> toggleViaQuickSettings(enable)
            DataToggleMode.AUTO -> {
                val rootResult = toggleViaRoot(enable)
                if (rootResult.success) return rootResult

                val secureResult = toggleViaSecureSettings(enable)
                if (secureResult.success) return secureResult

                toggleViaQuickSettings(enable)
            }
        }
    }

    private suspend fun toggleViaRoot(enable: Boolean): DataToggleResult = withContext(Dispatchers.IO) {
        try {
            val cmd = if (enable) "svc data enable" else "svc data disable"
            val process = ProcessBuilder("su", "-c", cmd)
                .redirectErrorStream(true)
                .start()
            val finished = process.waitFor(2500L, TimeUnit.MILLISECONDS)
            if (!finished) {
                process.destroyForcibly()
                return@withContext DataToggleResult(false, "Root", "Tempo esgotado ao executar su")
            }
            if (process.exitValue() == 0) {
                DataToggleResult(
                    success = true,
                    methodUsed = "Root (svc)",
                    detail = if (enable) "Dados móveis ativados via Root" else "Dados móveis desligados via Root",
                )
            } else {
                DataToggleResult(false, "Root", "Acesso Root indisponível")
            }
        } catch (_: Exception) {
            DataToggleResult(false, "Root", "Dispositivo sem acesso Root")
        }
    }

    private fun toggleViaSecureSettings(enable: Boolean): DataToggleResult {
        return try {
            val value = if (enable) 1 else 0
            val written = Settings.Global.putInt(service.contentResolver, "mobile_data", value)
            if (written) {
                DataToggleResult(
                    success = true,
                    methodUsed = "Sistema",
                    detail = if (enable) "Dados móveis ativados" else "Dados móveis desligados",
                )
            } else {
                DataToggleResult(false, "Sistema", "Sem permissão WRITE_SECURE_SETTINGS")
            }
        } catch (_: SecurityException) {
            DataToggleResult(false, "Sistema", "Sem permissão WRITE_SECURE_SETTINGS")
        } catch (_: Exception) {
            DataToggleResult(false, "Sistema", "Falha ao alterar configuração global")
        }
    }

    private suspend fun toggleViaQuickSettings(enable: Boolean): DataToggleResult {
        val opened = withContext(Dispatchers.Main) {
            service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)
        }
        if (!opened) {
            return DataToggleResult(false, "Painel Rápido", "Não foi possível abrir o Painel Rápido")
        }

        // Wait for Quick Settings panel to animate open
        delay(550L)

        var toggled = false
        var methodDetail = ""
        var swipedToSecondPage = false

        for (attempt in 0 until 5) {
            val systemNodes = collectSystemUiNodes()

            // 1. Try direct Mobile Data Quick Settings tile (Samsung, Xiaomi, Motorola, older AOSP)
            val directTile = findDirectMobileDataTile(systemNodes)
            if (directTile != null) {
                val currentState = inferNodeOnOffState(directTile)
                if (currentState == enable) {
                    toggled = true
                    methodDetail = if (enable) "Dados já estavam ativados" else "Dados já estavam desligados"
                    break
                }
                if (clickNodeOrParent(directTile)) {
                    toggled = true
                    methodDetail = if (enable) "Dados móveis ativados" else "Dados móveis desligados"
                    break
                }
            }

            // 2. Try Android 12+ unified "Internet" tile (only click once!)
            val internetTile = findInternetTile(systemNodes)
            if (internetTile != null && clickNodeOrParent(internetTile)) {
                val dialogResult = handleInternetDialog(enable)
                toggled = dialogResult.first
                methodDetail = dialogResult.second
                break
            }

            // 3. If neither tile is visible on page 1 after 2 attempts, swipe to page 2 of QS
            if (attempt == 1 && !swipedToSecondPage) {
                swipedToSecondPage = true
                swipeQuickSettingsNextPage(systemNodes)
                delay(400L)
                continue
            }

            delay(220L)
        }

        // Always close any open Internet dialog & Quick Settings shade completely before returning
        ensureSystemUiDismissed()

        return if (toggled) {
            DataToggleResult(true, "Painel Rápido", methodDetail)
        } else {
            DataToggleResult(
                false,
                "Painel Rápido",
                "Controle de Dados Móveis não encontrado no Painel Rápido",
            )
        }
    }

    private suspend fun handleInternetDialog(enable: Boolean): Pair<Boolean, String> {
        // Wait for Internet dialog to appear and populate
        for (waitAttempt in 0 until 6) {
            delay(250L)
            val nodes = collectSystemUiNodes()
            val switchNode = findInternetDialogMobileSwitch(nodes)
            if (switchNode != null) {
                val currentChecked = inferNodeOnOffState(switchNode)
                val success = if (currentChecked == enable) {
                    true
                } else {
                    clickNodeOrParent(switchNode)
                }
                delay(200L)
                closeInternetDialogIfPresent()
                return if (success) {
                    true to if (enable) "Dados ativados no painel Internet" else "Dados desligados no painel Internet"
                } else {
                    false to "Falha ao alternar dados no painel Internet"
                }
            }
        }
        closeInternetDialogIfPresent()
        return false to "Opção de dados móveis não encontrada no painel Internet"
    }

    private suspend fun closeInternetDialogIfPresent() {
        val nodes = collectSystemUiNodes()
        val doneBtn = nodes.firstOrNull { node ->
            val id = node.viewIdResourceName?.lowercase().orEmpty()
            val label = buildNodeLabel(node)
            id.contains("done_button") ||
                (node.isClickable && DONE_KEYWORDS.any { label == it || label.contains(it) })
        }
        if (doneBtn != null) {
            clickNodeOrParent(doneBtn)
            delay(250L)
        } else if (isInternetDialogVisible(nodes)) {
            withContext(Dispatchers.Main) {
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
            }
            delay(250L)
        }
    }

    private suspend fun ensureSystemUiDismissed() {
        // First dismiss dialog if any
        closeInternetDialogIfPresent()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            withContext(Dispatchers.Main) {
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)
            }
            delay(350L)
        }

        // Verify SystemUI shade/dialog is actually closed; press Back once or twice if still open
        repeat(2) {
            if (!isSystemUiExpanded()) {
                delay(150L)
                return
            }
            withContext(Dispatchers.Main) {
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
            }
            delay(300L)
        }
        delay(150L)
    }

    private fun isSystemUiExpanded(): Boolean {
        val windows = service.windows ?: return false
        for (window in windows) {
            val root = window.root ?: continue
            if (root.packageName?.toString() != SYSTEM_UI_PACKAGE) continue
            if (window.type == AccessibilityWindowInfo.TYPE_SYSTEM) {
                val bounds = Rect()
                window.getBoundsInScreen(bounds)
                // Ignore thin status bar or navigation bar windows; expanded QS/dialog covers > 220px height
                if (bounds.height() > 260 && bounds.width() > 260) {
                    val nodes = mutableListOf<AccessibilityNodeInfo>()
                    traverse(root, nodes)
                    if (nodes.any {
                            val id = it.viewIdResourceName?.lowercase().orEmpty()
                            id.contains("quick_settings") ||
                                id.contains("qs_") ||
                                id.contains("internet") ||
                                id.contains("notification_panel") ||
                                id.contains("mobile_toggle")
                        }
                    ) {
                        return true
                    }
                }
            }
        }
        return false
    }

    private fun isInternetDialogVisible(nodes: List<AccessibilityNodeInfo>): Boolean {
        return nodes.any { node ->
            val id = node.viewIdResourceName?.lowercase().orEmpty()
            id.contains("internet_connectivity_dialog") ||
                id.contains("mobile_network_layout") ||
                id.contains("done_button") ||
                id.contains("mobile_toggle")
        }
    }

    private fun collectSystemUiNodes(): List<AccessibilityNodeInfo> {
        val collected = mutableListOf<AccessibilityNodeInfo>()
        val seenRoots = mutableSetOf<AccessibilityNodeInfo>()

        service.windows?.forEach { window ->
            val root = window.root ?: return@forEach
            if (root.packageName?.toString() == SYSTEM_UI_PACKAGE && seenRoots.add(root)) {
                traverse(root, collected)
            }
        }

        service.rootInActiveWindow?.let { activeRoot ->
            if (activeRoot.packageName?.toString() == SYSTEM_UI_PACKAGE && seenRoots.add(activeRoot)) {
                traverse(activeRoot, collected)
            }
        }
        return collected
    }

    private fun traverse(node: AccessibilityNodeInfo, out: MutableList<AccessibilityNodeInfo>) {
        out.add(node)
        for (i in 0 until node.childCount) {
            node.getChild(i)?.let { traverse(it, out) }
        }
    }

    private fun findDirectMobileDataTile(nodes: List<AccessibilityNodeInfo>): AccessibilityNodeInfo? {
        // 1. Check by explicit SystemUI view ID first
        nodes.firstOrNull { node ->
            val id = node.viewIdResourceName?.lowercase().orEmpty()
            (id.contains("mobile_data") || id.contains("data_tile") || id.contains("cellular_tile")) &&
                !isExcludedLabel(buildNodeLabel(node))
        }?.let { return it }

        // 2. Check by localized tile label / contentDescription
        for (node in nodes) {
            val label = buildNodeLabel(node)
            if (label.isEmpty() || isExcludedLabel(label)) continue
            if (DATA_TILE_KEYWORDS.any { label.contains(it) }) {
                return node
            }
        }
        return null
    }

    private fun findInternetTile(nodes: List<AccessibilityNodeInfo>): AccessibilityNodeInfo? {
        for (node in nodes) {
            val id = node.viewIdResourceName?.lowercase().orEmpty()
            if (id.contains("dialog_title") || id.contains("header")) continue
            val label = buildNodeLabel(node)
            if (label.isEmpty() || isExcludedLabel(label)) continue
            if (INTERNET_TILE_KEYWORDS.any { kw -> label == kw || label.startsWith("$kw,") || label.contains(" $kw") || label.startsWith("$kw ") }) {
                if (hasClickableAncestor(node)) {
                    return node
                }
            }
        }
        return null
    }

    private fun findInternetDialogMobileSwitch(nodes: List<AccessibilityNodeInfo>): AccessibilityNodeInfo? {
        // 1. Exact AOSP InternetDialog mobile data Switch ID
        nodes.firstOrNull { node ->
            val id = node.viewIdResourceName?.lowercase().orEmpty()
            (id.endsWith(":id/mobile_toggle") || id.contains("mobile_data_toggle") || id.contains("cellular_toggle"))
        }?.let { return it }

        // 2. Mobile network container -> find checkable Switch inside it
        val mobileLayout = nodes.firstOrNull { node ->
            val id = node.viewIdResourceName?.lowercase().orEmpty()
            id.contains("mobile_network_layout") || id.contains("mobile_data_layout")
        }
        if (mobileLayout != null) {
            val subNodes = mutableListOf<AccessibilityNodeInfo>()
            traverse(mobileLayout, subNodes)
            subNodes.firstOrNull { it.isCheckable }?.let { return it }
        }

        // 3. Fallback by text/description matching mobile data -> find checkable sibling/node
        val anchor = nodes.firstOrNull { node ->
            val label = buildNodeLabel(node)
            label.isNotEmpty() && !isExcludedLabel(label) && DATA_TILE_KEYWORDS.any { label.contains(it) }
        }
        if (anchor != null) {
            if (anchor.isCheckable) return anchor
            findNearbySwitch(anchor, nodes)?.let { return it }
            return anchor
        }

        return null
    }

    private fun findNearbySwitch(
        anchor: AccessibilityNodeInfo,
        allNodes: List<AccessibilityNodeInfo>,
    ): AccessibilityNodeInfo? {
        var parent = anchor.parent
        var depth = 0
        while (parent != null && depth < 3) {
            val sub = mutableListOf<AccessibilityNodeInfo>()
            traverse(parent, sub)
            sub.firstOrNull {
                it.isCheckable || it.className?.toString()?.contains("Switch", ignoreCase = true) == true
            }?.let { return it }
            parent = parent.parent
            depth++
        }
        return allNodes.firstOrNull {
            it.isCheckable && (buildNodeLabel(it).contains("dados") || buildNodeLabel(it).contains("mobile"))
        }
    }

    private suspend fun swipeQuickSettingsNextPage(nodes: List<AccessibilityNodeInfo>) {
        val bounds = Rect()
        val targetNode = nodes.firstOrNull {
            val id = it.viewIdResourceName?.lowercase().orEmpty()
            id.contains("qs_pager") || id.contains("quick_settings")
        }
        if (targetNode != null) {
            targetNode.getBoundsInScreen(bounds)
        }
        val startX = if (bounds.width() > 200) bounds.right - bounds.width() * 0.15f else 850f
        val endX = if (bounds.width() > 200) bounds.left + bounds.width() * 0.15f else 150f
        val y = if (bounds.height() > 200) bounds.centerY().toFloat() else 500f

        val path = Path().apply {
            moveTo(startX, y)
            lineTo(endX, y)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 220L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()

        suspendCancellableCoroutine { cont ->
            val ok = service.dispatchGesture(
                gesture,
                object : AccessibilityService.GestureResultCallback() {
                    override fun onCompleted(gestureDescription: GestureDescription?) {
                        if (cont.isActive) cont.resume(Unit)
                    }

                    override fun onCancelled(gestureDescription: GestureDescription?) {
                        if (cont.isActive) cont.resume(Unit)
                    }
                },
                null,
            )
            if (!ok && cont.isActive) cont.resume(Unit)
        }
    }

    private fun buildNodeLabel(node: AccessibilityNodeInfo): String {
        val parts = listOfNotNull(
            node.text?.toString(),
            node.contentDescription?.toString(),
        )
        return parts.joinToString(" ").trim().lowercase()
    }

    private fun isExcludedLabel(label: String): Boolean {
        return EXCLUDED_WORDS.any { label.contains(it) }
    }

    private fun inferNodeOnOffState(node: AccessibilityNodeInfo): Boolean? {
        if (node.isCheckable) return node.isChecked

        // Check children for a Switch or checkable element
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            if (child.isCheckable) return child.isChecked
        }

        // Check this node and up to 3 ancestor containers (in QS, state/contentDescription often lives on the tile container)
        var current: AccessibilityNodeInfo? = node
        var depth = 0
        while (current != null && depth < 4) {
            if (current.isCheckable) return current.isChecked
            val desc = buildString {
                current.text?.let { append(it).append(' ') }
                current.contentDescription?.let { append(it).append(' ') }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    current.stateDescription?.let { append(it) }
                }
            }.lowercase()
            when {
                OFF_REGEX.containsMatchIn(desc) -> return false
                ON_REGEX.containsMatchIn(desc) -> return true
            }
            current = current.parent
            depth++
        }

        // Final fallback: read system mobile_data setting if accessible
        return readMobileDataEnabled(service)
    }

    private fun hasClickableAncestor(node: AccessibilityNodeInfo): Boolean {
        var current: AccessibilityNodeInfo? = node
        var depth = 0
        while (current != null && depth < 5) {
            if (current.isClickable) return true
            current = current.parent
            depth++
        }
        return false
    }

    private fun clickNodeOrParent(node: AccessibilityNodeInfo): Boolean {
        var current: AccessibilityNodeInfo? = node
        var depth = 0
        while (current != null && depth < 5) {
            if (current.isClickable && current.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                return true
            }
            current = current.parent
            depth++
        }
        return node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
    }

    companion object {
        private const val SYSTEM_UI_PACKAGE = "com.android.systemui"

        private val DATA_TILE_KEYWORDS = listOf(
            "dados móveis",
            "dados moveis",
            "mobile data",
            "cellular data",
            "dados celulares",
            "rede móvel",
            "rede movel",
        )
        private val INTERNET_TILE_KEYWORDS = listOf("internet")
        private val DONE_KEYWORDS = listOf("concluído", "concluido", "done", "fechar", "ok")
        private val EXCLUDED_WORDS = listOf("economia", "saver", "uso de dados", "data usage", "roaming", "hotspot", "roteador", "wi-fi", "wifi")

        private val OFF_REGEX = Regex("\\b(desativado|desativada|desligado|desligada|off|sem dados|disconnected|desconectado)\\b")
        private val ON_REGEX = Regex("\\b(ativado|ativada|ligado|ligada|on|5g|4g|lte|connected|conectado)\\b")

        fun readMobileDataEnabled(context: Context): Boolean? {
            val setting = runCatching {
                Settings.Global.getInt(context.contentResolver, "mobile_data", -1)
            }.getOrDefault(-1)
            if (setting == 1) return true
            if (setting == 0) return false

            return runCatching {
                val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                val active = cm?.activeNetwork ?: return@runCatching null
                val caps = cm.getNetworkCapabilities(active) ?: return@runCatching null
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
            }.getOrNull()
        }
    }
}
