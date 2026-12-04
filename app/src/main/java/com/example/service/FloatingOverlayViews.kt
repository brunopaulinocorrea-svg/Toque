package com.example.service

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.example.data.ExecutionState
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Lightweight, custom-drawn floating trigger button for Accessibility overlay.
 * Avoids heavy Compose trees in background overlays for minimal RAM and battery usage.
 */
@SuppressLint("ViewConstructor")
class FloatingTriggerView(
    context: Context,
    private val onTap: () -> Unit,
    private val onLongPress: () -> Unit,
    private val onMove: (deltaX: Int, deltaY: Int) -> Unit,
    private val onMoveFinished: () -> Unit,
) : View(context) {

    private val density = resources.displayMetrics.density
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    private var executionState: ExecutionState = ExecutionState.Idle

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#EE101824")
        style = Paint.Style.FILL
    }
    private val ringBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#332C3E57")
        style = Paint.Style.STROKE
        strokeWidth = 3f * density
    }
    private val ringAccentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FF00E5D4")
        style = Paint.Style.STROKE
        strokeWidth = 3f * density
        strokeCap = Paint.Cap.ROUND
    }
    private val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FF00E5D4")
        style = Paint.Style.FILL
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textSize = 15f * density
    }
    private val subTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FF9FB0C4")
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textSize = 9.5f * density
    }

    private var downRawX = 0f
    private var downRawY = 0f
    private var lastRawX = 0f
    private var lastRawY = 0f
    private var isDragging = false
    private var longPressTriggered = false

    private val longPressRunnable = Runnable {
        if (!isDragging) {
            longPressTriggered = true
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            onLongPress()
        }
    }

    init {
        isClickable = true
        isFocusable = false
        contentDescription = "Botão flutuante Toque Rápido"
        elevation = 8f * density
    }

    fun updateState(state: ExecutionState) {
        executionState = state
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val sizePx = (58f * density).roundToInt()
        setMeasuredDimension(sizePx, sizePx)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val radius = (width / 2f) - (3f * density)

        canvas.drawCircle(cx, cy, radius, bgPaint)
        canvas.drawCircle(cx, cy, radius - 1.5f * density, ringBgPaint)

        when (val state = executionState) {
            is ExecutionState.Idle -> {
                ringAccentPaint.color = Color.parseColor("#FF00E5D4")
                canvas.drawCircle(cx, cy, radius - 1.5f * density, ringAccentPaint)
                // Draw sleek lightning / play triangle
                glyphPaint.color = Color.parseColor("#FF00E5D4")
                val triSize = 10f * density
                val path = android.graphics.Path().apply {
                    moveTo(cx - triSize * 0.38f, cy - triSize * 0.72f)
                    lineTo(cx + triSize * 0.72f, cy)
                    lineTo(cx - triSize * 0.38f, cy + triSize * 0.72f)
                    close()
                }
                canvas.drawPath(path, glyphPaint)
            }

            is ExecutionState.Running -> {
                ringAccentPaint.color = if (state.countdownSeconds != null) {
                    Color.parseColor("#FFFFB020")
                } else {
                    Color.parseColor("#FF00E5D4")
                }
                val sweep = (state.stepIndex.toFloat() / state.totalSteps.toFloat()) * 360f
                val inset = 4.5f * density
                canvas.drawArc(
                    inset,
                    inset,
                    width - inset,
                    height - inset,
                    -90f,
                    sweep,
                    false,
                    ringAccentPaint,
                )

                val mainLabel = state.countdownSeconds?.let { "${it}s" } ?: when (state.stepIndex) {
                    1 -> "OFF"
                    2 -> "T1"
                    4 -> "ON"
                    6 -> "T2"
                    else -> "${state.stepIndex}/${state.totalSteps}"
                }
                val yOffset = (textPaint.descent() + textPaint.ascent()) / 2f
                canvas.drawText(mainLabel, cx, cy - yOffset - 3f * density, textPaint)
                canvas.drawText("PARAR", cx, cy + 12f * density, subTextPaint)
            }

            is ExecutionState.Completed -> {
                ringAccentPaint.color = Color.parseColor("#FF2EE59D")
                canvas.drawCircle(cx, cy, radius - 1.5f * density, ringAccentPaint)
                textPaint.color = Color.parseColor("#FF2EE59D")
                val yOffset = (textPaint.descent() + textPaint.ascent()) / 2f
                canvas.drawText("OK", cx, cy - yOffset, textPaint)
                textPaint.color = Color.WHITE
            }

            is ExecutionState.Error -> {
                ringAccentPaint.color = Color.parseColor("#FFFF5A6E")
                canvas.drawCircle(cx, cy, radius - 1.5f * density, ringAccentPaint)
                textPaint.color = Color.parseColor("#FFFF5A6E")
                val yOffset = (textPaint.descent() + textPaint.ascent()) / 2f
                canvas.drawText("!", cx, cy - yOffset, textPaint)
                textPaint.color = Color.WHITE
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downRawX = event.rawX
                downRawY = event.rawY
                lastRawX = event.rawX
                lastRawY = event.rawY
                isDragging = false
                longPressTriggered = false
                postDelayed(longPressRunnable, ViewConfiguration.getLongPressTimeout().toLong())
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val totalDist = hypot(event.rawX - downRawX, event.rawY - downRawY)
                if (!isDragging && totalDist > touchSlop) {
                    isDragging = true
                    removeCallbacks(longPressRunnable)
                }
                if (isDragging) {
                    val dx = (event.rawX - lastRawX).roundToInt()
                    val dy = (event.rawY - lastRawY).roundToInt()
                    lastRawX = event.rawX
                    lastRawY = event.rawY
                    if (dx != 0 || dy != 0) {
                        onMove(dx, dy)
                    }
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                removeCallbacks(longPressRunnable)
                if (isDragging) {
                    onMoveFinished()
                } else if (!longPressTriggered) {
                    performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                    onTap()
                }
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(longPressRunnable)
                if (isDragging) onMoveFinished()
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}

/**
 * Non-touchable brief pulse animation view drawn at the exact tap location.
 */
class TapPulseView(context: Context) : View(context) {
    private val density = resources.displayMetrics.density
    private val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#CC00E5D4")
        style = Paint.Style.STROKE
        strokeWidth = 3f * density
    }
    private val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#5500E5D4")
        style = Paint.Style.FILL
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val size = (44f * density).roundToInt()
        setMeasuredDimension(size, size)
    }

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        canvas.drawCircle(cx, cy, cx - 4f * density, innerPaint)
        canvas.drawCircle(cx, cy, cx - 2f * density, outerPaint)
    }
}

/**
 * Full-screen interactive crosshair picker overlay so the user can visually position
 * the bottom tap directly over any target app.
 */
@SuppressLint("ViewConstructor")
class TargetPickerOverlayView(
    context: Context,
    private val screenWidth: Int,
    private val screenHeight: Int,
    initialXFraction: Float,
    initialYFraction: Float,
    private val onConfirm: (xFraction: Float, yFraction: Float) -> Unit,
    private val onCancel: () -> Unit,
) : FrameLayout(context) {

    private val density = resources.displayMetrics.density
    private var currentXFraction = initialXFraction.coerceIn(0.05f, 0.95f)
    private var currentYFraction = initialYFraction.coerceIn(0.15f, 0.98f)

    private val coordLabel: TextView
    private val reticleView: View

    init {
        setBackgroundColor(Color.parseColor("#7A080D14"))

        reticleView = object : View(context) {
            private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FF00E5D4")
                style = Paint.Style.STROKE
                strokeWidth = 3f * density
            }
            private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#4400E5D4")
                style = Paint.Style.FILL
            }
            private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.FILL
            }

            override fun onDraw(canvas: Canvas) {
                val cx = width / 2f
                val cy = height / 2f
                canvas.drawCircle(cx, cy, 24f * density, fillPaint)
                canvas.drawCircle(cx, cy, 24f * density, ringPaint)
                canvas.drawLine(0f, cy, width.toFloat(), cy, ringPaint)
                canvas.drawLine(cx, 0f, cx, height.toFloat(), ringPaint)
                canvas.drawCircle(cx, cy, 4.5f * density, dotPaint)
            }
        }

        val reticleSize = (64f * density).roundToInt()
        addView(reticleView, LayoutParams(reticleSize, reticleSize))

        val toolbar = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#F0101824"))
            val pad = (16f * density).roundToInt()
            setPadding(pad, (40f * density).roundToInt(), pad, pad)
        }

        val title = TextView(context).apply {
            text = "Arraste o alvo para a posição do toque"
            setTextColor(Color.WHITE)
            textSize = 15f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        coordLabel = TextView(context).apply {
            setTextColor(Color.parseColor("#FF00E5D4"))
            textSize = 13f
            setPadding(0, (4f * density).roundToInt(), 0, (10f * density).roundToInt())
        }

        val buttonsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
        }

        val cancelBtn = TextView(context).apply {
            text = "Cancelar"
            setTextColor(Color.parseColor("#FF9FB0C4"))
            textSize = 14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            val hp = (16f * density).roundToInt()
            val vp = (10f * density).roundToInt()
            setPadding(hp, vp, hp, vp)
            setOnClickListener { onCancel() }
        }

        val confirmBtn = TextView(context).apply {
            text = "Confirmar Posição"
            setTextColor(Color.parseColor("#FF002623"))
            setBackgroundColor(Color.parseColor("#FF00E5D4"))
            textSize = 14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            val hp = (18f * density).roundToInt()
            val vp = (10f * density).roundToInt()
            setPadding(hp, vp, hp, vp)
            setOnClickListener { onConfirm(currentXFraction, currentYFraction) }
        }

        buttonsRow.addView(cancelBtn)
        buttonsRow.addView(confirmBtn)
        toolbar.addView(title)
        toolbar.addView(coordLabel)
        toolbar.addView(buttonsRow)

        addView(
            toolbar,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.TOP),
        )

        updateReticlePosition()
    }

    private fun updateReticlePosition() {
        val reticleHalf = (32f * density)
        val px = (screenWidth * currentXFraction) - reticleHalf
        val py = (screenHeight * currentYFraction) - reticleHalf
        reticleView.translationX = px
        reticleView.translationY = py
        val xPct = (currentXFraction * 100f).roundToInt()
        val yPct = (currentYFraction * 100f).roundToInt()
        coordLabel.text = "Posição: X $xPct% • Y $yPct%  (${(screenWidth * currentXFraction).roundToInt()} × ${(screenHeight * currentYFraction).roundToInt()} px)"
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN || event.actionMasked == MotionEvent.ACTION_MOVE) {
            currentXFraction = (event.rawX / screenWidth.toFloat()).coerceIn(0.05f, 0.95f)
            currentYFraction = (event.rawY / screenHeight.toFloat()).coerceIn(0.15f, 0.98f)
            updateReticlePosition()
            return true
        }
        return super.onTouchEvent(event)
    }
}
