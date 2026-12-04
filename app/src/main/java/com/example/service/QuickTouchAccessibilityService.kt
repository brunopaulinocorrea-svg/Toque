package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.Point
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import com.example.automation.MacroSequenceRunner
import com.example.automation.MobileDataController
import com.example.data.MacroPreferences
import com.example.data.MacroStateStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference

class QuickTouchAccessibilityService : AccessibilityService() {

    private lateinit var windowManager: WindowManager
    private lateinit var preferences: MacroPreferences
    private lateinit var dataController: MobileDataController
    private lateinit var runner: MacroSequenceRunner

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var floatingView: FloatingTriggerView? = null
    private var floatingParams: WindowManager.LayoutParams? = null
    private var pickerView: TargetPickerOverlayView? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        instanceRef = WeakReference(this)
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        preferences = MacroPreferences.getInstance(this)
        dataController = MobileDataController(this)
        runner = MacroSequenceRunner(
            service = this,
            dataController = dataController,
            scope = serviceScope,
            onShowTapPulse = { x, y -> showTapPulse(x, y) },
            onSetOverlayTouchable = { touchable -> setFloatingButtonTouchable(touchable) },
        )

        MacroStateStore.setServiceConnected(true)
        MacroStateStore.setMobileDataEnabled(dataController.readMobileDataState())

        attachFloatingButton()
        observeState()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Window state read on-demand during Quick Settings automation; no heavy per-event work.
    }

    override fun onInterrupt() {
        runner.cancel()
    }

    override fun onDestroy() {
        super.onDestroy()
        instanceRef = null
        MacroStateStore.setServiceConnected(false)
        MacroStateStore.setTargetPickerOpen(false)
        detachPickerOverlay()
        detachFloatingButton()
        serviceScope.cancel()
    }

    private fun observeState() {
        serviceScope.launch {
            MacroStateStore.state.collectLatest { snapshot ->
                floatingView?.updateState(snapshot.executionState)
            }
        }
    }

    private fun attachFloatingButton() {
        if (floatingView != null) return

        val (screenW, screenH) = getScreenDimensions()
        val density = resources.displayMetrics.density
        val defaultX = screenW - (74f * density).toInt()
        val defaultY = (screenH * 0.56f).toInt()

        val saved = preferences.config.value
        val initialX = if (saved.floatingButtonX >= 0) saved.floatingButtonX.coerceIn(0, screenW - 60) else defaultX
        val initialY = if (saved.floatingButtonY >= 0) saved.floatingButtonY.coerceIn(0, screenH - 60) else defaultY

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = initialX
            y = initialY
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        val view = FloatingTriggerView(
            context = this,
            onTap = { runner.toggleOrStart(preferences.config.value) },
            onLongPress = { openTargetPicker() },
            onMove = { dx, dy ->
                val (w, h) = getScreenDimensions()
                val sizePx = (58f * density).toInt()
                params.x = (params.x + dx).coerceIn(0, (w - sizePx).coerceAtLeast(0))
                params.y = (params.y + dy).coerceIn(0, (h - sizePx).coerceAtLeast(0))
                runCatching { windowManager.updateViewLayout(floatingView, params) }
            },
            onMoveFinished = {
                preferences.updateFloatingPosition(params.x, params.y)
            },
        )

        floatingParams = params
        floatingView = view
        runCatching { windowManager.addView(view, params) }
    }

    private fun setFloatingButtonTouchable(touchable: Boolean) {
        val view = floatingView ?: return
        val params = floatingParams ?: return
        val baseFlags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        params.flags = if (touchable) {
            baseFlags
        } else {
            baseFlags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }
        runCatching { windowManager.updateViewLayout(view, params) }
    }

    private fun detachFloatingButton() {
        floatingView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        floatingView = null
        floatingParams = null
    }

    private fun showTapPulse(x: Float, y: Float) {
        val pulse = TapPulseView(this)
        val half = (22f * resources.displayMetrics.density).toInt()
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            this.x = (x - half).toInt()
            this.y = (y - half).toInt()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        runCatching { windowManager.addView(pulse, params) }
        serviceScope.launch {
            pulse.animate().scaleX(1.35f).scaleY(1.35f).alpha(0f).setDuration(420L).start()
            delay(440L)
            runCatching { windowManager.removeView(pulse) }
        }
    }

    fun openTargetPicker() {
        if (pickerView != null) return
        val (screenW, screenH) = getScreenDimensions()
        val config = preferences.config.value

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        val view = TargetPickerOverlayView(
            context = this,
            screenWidth = screenW,
            screenHeight = screenH,
            initialXFraction = config.tapXFraction,
            initialYFraction = config.tapYFraction,
            onConfirm = { xFrac, yFrac ->
                preferences.updateTapPosition(xFrac, yFrac)
                detachPickerOverlay()
            },
            onCancel = {
                detachPickerOverlay()
            },
        )

        pickerView = view
        MacroStateStore.setTargetPickerOpen(true)
        runCatching { windowManager.addView(view, params) }
    }

    private fun detachPickerOverlay() {
        pickerView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        pickerView = null
        MacroStateStore.setTargetPickerOpen(false)
    }

    fun triggerSequenceFromUi() {
        runner.toggleOrStart(preferences.config.value)
    }

    fun cancelSequenceFromUi() {
        runner.cancel()
    }

    fun testTapFromUi() {
        serviceScope.launch {
            runner.performSingleTestTap(preferences.config.value)
        }
    }

    @Suppress("DEPRECATION")
    private fun getScreenDimensions(): Pair<Int, Int> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.currentWindowMetrics.bounds
            bounds.width() to bounds.height()
        } else {
            val point = Point()
            windowManager.defaultDisplay.getRealSize(point)
            point.x to point.y
        }
    }

    companion object {
        @Volatile
        private var instanceRef: WeakReference<QuickTouchAccessibilityService>? = null

        fun currentInstance(): QuickTouchAccessibilityService? = instanceRef?.get()

        fun isAccessibilityEnabledInSystem(context: Context): Boolean {
            if (instanceRef?.get() != null) return true
            val expected = "${context.packageName}/${QuickTouchAccessibilityService::class.java.name}"
            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ) ?: return false
            return enabledServices.split(':').any { it.equals(expected, ignoreCase = true) }
        }

        fun openAccessibilitySettings(context: Context) {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
