package com.example.automation

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Point
import android.os.Build
import android.view.WindowManager
import com.example.data.ExecutionState
import com.example.data.MacroConfig
import com.example.data.MacroStateStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class MacroSequenceRunner(
    private val service: AccessibilityService,
    private val dataController: MobileDataController,
    private val scope: CoroutineScope,
    private val onShowTapPulse: (x: Float, y: Float) -> Unit,
    private val onSetOverlayTouchable: (touchable: Boolean) -> Unit,
) {
    private var activeJob: Job? = null

    val isRunning: Boolean
        get() = activeJob?.isActive == true

    fun toggleOrStart(config: MacroConfig) {
        if (isRunning) {
            cancel()
        } else {
            start(config)
        }
    }

    fun cancel() {
        activeJob?.cancel()
        activeJob = null
        onSetOverlayTouchable(true)
        MacroStateStore.setExecutionState(
            ExecutionState.Idle,
            note = "Sequência cancelada",
        )
    }

    fun start(config: MacroConfig) {
        activeJob?.cancel()
        activeJob = scope.launch {
            try {
                // Step 1: Desligar os dados móveis
                MacroStateStore.setExecutionState(
                    ExecutionState.Running(
                        stepIndex = 1,
                        totalSteps = 6,
                        label = "Desligando dados móveis",
                    ),
                    note = "1/6 • Desligando dados móveis...",
                )
                val disableResult = dataController.setMobileDataEnabled(
                    enable = false,
                    mode = config.dataToggleMode,
                )
                MacroStateStore.setMobileDataEnabled(dataController.readMobileDataState())

                val (tapX, tapY) = resolveTapCoordinates(config)

                // Step 2: Realizar o 1º toque na parte inferior configurada
                MacroStateStore.setExecutionState(
                    ExecutionState.Running(
                        stepIndex = 2,
                        totalSteps = 6,
                        label = "1º toque na parte inferior",
                    ),
                    note = "2/6 • 1º toque em (${tapX.toInt()}, ${tapY.toInt()})",
                )
                val firstTapOk = performSafeTap(tapX, tapY, config.showTapIndicator)
                if (!firstTapOk) {
                    throw IllegalStateException("Não foi possível executar o 1º toque")
                }

                // Step 3: Aguardar 4 segundos
                for (remaining in config.firstDelaySeconds downTo 1) {
                    MacroStateStore.setExecutionState(
                        ExecutionState.Running(
                            stepIndex = 3,
                            totalSteps = 6,
                            label = "Aguardando (${remaining}s)",
                            countdownSeconds = remaining,
                        ),
                        note = "3/6 • Aguardando ${remaining}s para reativar dados...",
                    )
                    delay(1000L)
                }

                // Step 4: Reativar os dados móveis
                MacroStateStore.setExecutionState(
                    ExecutionState.Running(
                        stepIndex = 4,
                        totalSteps = 6,
                        label = "Reativando dados móveis",
                    ),
                    note = "4/6 • Reativando dados móveis...",
                )
                val enableResult = dataController.setMobileDataEnabled(
                    enable = true,
                    mode = config.dataToggleMode,
                )
                MacroStateStore.setMobileDataEnabled(dataController.readMobileDataState())

                // Step 5: Aguardar 3 segundos
                for (remaining in config.secondDelaySeconds downTo 1) {
                    MacroStateStore.setExecutionState(
                        ExecutionState.Running(
                            stepIndex = 5,
                            totalSteps = 6,
                            label = "Aguardando (${remaining}s)",
                            countdownSeconds = remaining,
                        ),
                        note = "5/6 • Aguardando ${remaining}s para o 2º toque...",
                    )
                    delay(1000L)
                }

                // Step 6: Realizar o 2º toque na parte inferior configurada
                MacroStateStore.setExecutionState(
                    ExecutionState.Running(
                        stepIndex = 6,
                        totalSteps = 6,
                        label = "2º toque na parte inferior",
                    ),
                    note = "6/6 • 2º toque em (${tapX.toInt()}, ${tapY.toInt()})",
                )
                val secondTapOk = performSafeTap(tapX, tapY, config.showTapIndicator)
                if (!secondTapOk) {
                    throw IllegalStateException("Não foi possível executar o 2º toque")
                }

                val summary = if (disableResult.success && enableResult.success) {
                    "Ciclo concluído (${enableResult.methodUsed})"
                } else {
                    "Toques executados • ${disableResult.detail}"
                }
                MacroStateStore.setExecutionState(ExecutionState.Completed(summary), note = summary)
                delay(1800L)
                MacroStateStore.setExecutionState(ExecutionState.Idle, note = "Pronto para iniciar")
            } catch (cancel: CancellationException) {
                onSetOverlayTouchable(true)
                throw cancel
            } catch (e: Exception) {
                onSetOverlayTouchable(true)
                val msg = e.message ?: "Erro ao executar sequência"
                MacroStateStore.setExecutionState(ExecutionState.Error(msg), note = msg)
                delay(2400L)
                MacroStateStore.setExecutionState(ExecutionState.Idle, note = "Pronto para iniciar")
            }
        }
    }

    suspend fun performSingleTestTap(config: MacroConfig): Boolean {
        val (tapX, tapY) = resolveTapCoordinates(config)
        return performSafeTap(tapX, tapY, config.showTapIndicator)
    }

    private suspend fun performSafeTap(x: Float, y: Float, showIndicator: Boolean): Boolean {
        // Make floating button temporarily pass-through during the tap stroke
        // so it can never intercept dispatchGesture if positioned near the target.
        onSetOverlayTouchable(false)
        delay(40L)
        return try {
            if (showIndicator) {
                onShowTapPulse(x, y)
            }
            dispatchTap(x, y)
        } finally {
            onSetOverlayTouchable(true)
        }
    }

    fun resolveTapCoordinates(config: MacroConfig): Pair<Float, Float> {
        val (width, height) = getScreenDimensions()
        val x = (width * config.tapXFraction).coerceIn(12f, (width - 12).toFloat())
        val y = (height * config.tapYFraction).coerceIn(12f, (height - 12).toFloat())
        return x to y
    }

    @Suppress("DEPRECATION")
    private fun getScreenDimensions(): Pair<Int, Int> {
        val wm = service.getSystemService(AccessibilityService.WINDOW_SERVICE) as WindowManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = wm.currentWindowMetrics.bounds
            bounds.width() to bounds.height()
        } else {
            val point = Point()
            wm.defaultDisplay.getRealSize(point)
            point.x to point.y
        }
    }

    private suspend fun dispatchTap(x: Float, y: Float): Boolean =
        suspendCancellableCoroutine { continuation ->
            val path = Path().apply { moveTo(x, y) }
            val stroke = GestureDescription.StrokeDescription(path, 0L, 65L)
            val gesture = GestureDescription.Builder().addStroke(stroke).build()

            val dispatched = service.dispatchGesture(
                gesture,
                object : AccessibilityService.GestureResultCallback() {
                    override fun onCompleted(gestureDescription: GestureDescription?) {
                        if (continuation.isActive) continuation.resume(true)
                    }

                    override fun onCancelled(gestureDescription: GestureDescription?) {
                        if (continuation.isActive) continuation.resume(false)
                    }
                },
                null,
            )

            if (!dispatched && continuation.isActive) {
                continuation.resume(false)
            }
        }
}
