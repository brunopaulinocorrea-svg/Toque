package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ExecutionState
import com.example.ui.theme.LocalStatusPalette

@Composable
fun InteractiveTapPad(
    tapXFraction: Float,
    tapYFraction: Float,
    onPositionChange: (xFraction: Float, yFraction: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val surfaceHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val surfaceLow = MaterialTheme.colorScheme.surfaceContainerLowest
    val outline = MaterialTheme.colorScheme.outline
    val gridColor = LocalStatusPalette.current.gridLine
    val amberColor = LocalStatusPalette.current.waiting

    Box(
        modifier = modifier
            .aspectRatio(0.62f)
            .clip(RoundedCornerShape(22.dp))
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(surfaceLow, surfaceHigh),
                ),
            )
            .border(1.5.dp, outline, RoundedCornerShape(22.dp))
            .testTag("tap_pad_canvas")
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val xFrac = (offset.x / size.width.toFloat()).coerceIn(0.05f, 0.95f)
                    val yFrac = (offset.y / size.height.toFloat()).coerceIn(0.15f, 0.98f)
                    onPositionChange(xFrac, yFrac)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val xFrac = (change.position.x / size.width.toFloat()).coerceIn(0.05f, 0.95f)
                    val yFrac = (change.position.y / size.height.toFloat()).coerceIn(0.15f, 0.98f)
                    onPositionChange(xFrac, yFrac)
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Subtle speaker notch at top of miniature phone preview
            drawRoundRect(
                color = outline.copy(alpha = 0.55f),
                topLeft = Offset(w * 0.38f, 10.dp.toPx()),
                size = Size(w * 0.24f, 4.dp.toPx()),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            )

            // Blueprint grid lines
            val cols = 4
            val rows = 6
            for (i in 1 until cols) {
                val x = w * (i.toFloat() / cols)
                drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1.dp.toPx())
            }
            for (j in 1 until rows) {
                val y = h * (j.toFloat() / rows)
                drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
            }

            // Highlighted bottom zone (70% to 98% height)
            val zoneTop = h * 0.72f
            val zoneHeight = h * 0.25f
            drawRoundRect(
                color = primary.copy(alpha = 0.08f),
                topLeft = Offset(8.dp.toPx(), zoneTop),
                size = Size(w - 16.dp.toPx(), zoneHeight),
                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
            )
            drawRoundRect(
                color = primary.copy(alpha = 0.35f),
                topLeft = Offset(8.dp.toPx(), zoneTop),
                size = Size(w - 16.dp.toPx(), zoneHeight),
                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                style = Stroke(
                    width = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                ),
            )

            // Target crosshair coordinates
            val cx = w * tapXFraction
            val cy = h * tapYFraction

            // Guide lines to crosshair
            drawLine(
                color = primary.copy(alpha = 0.45f),
                start = Offset(cx, 0f),
                end = Offset(cx, h),
                strokeWidth = 1.dp.toPx(),
            )
            drawLine(
                color = primary.copy(alpha = 0.45f),
                start = Offset(0f, cy),
                end = Offset(w, cy),
                strokeWidth = 1.dp.toPx(),
            )

            // Outer glowing ring + core dot
            drawCircle(
                color = primary.copy(alpha = 0.22f),
                radius = 18.dp.toPx(),
                center = Offset(cx, cy),
            )
            drawCircle(
                color = primary,
                radius = 12.dp.toPx(),
                center = Offset(cx, cy),
                style = Stroke(width = 2.dp.toPx()),
            )
            drawCircle(
                color = Color.White,
                radius = 4.5.dp.toPx(),
                center = Offset(cx, cy),
            )

            // Subtle floating button preview dot on right edge
            drawCircle(
                color = amberColor.copy(alpha = 0.85f),
                radius = 6.dp.toPx(),
                center = Offset(w - 14.dp.toPx(), h * 0.52f),
            )
        }

        // Bottom zone caption pill
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
        ) {
            Text(
                text = "Arraste o alvo",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
fun SequenceTimelineStrip(
    executionState: ExecutionState,
    firstDelaySeconds: Int,
    secondDelaySeconds: Int,
    modifier: Modifier = Modifier,
) {
    val activeStep = when (executionState) {
        is ExecutionState.Running -> executionState.stepIndex
        is ExecutionState.Completed -> 7
        else -> 0
    }

    val steps = listOf(
        StepBadgeInfo(1, "Dados OFF", Icons.Rounded.CellTower),
        StepBadgeInfo(2, "Toque 1", Icons.Rounded.TouchApp),
        StepBadgeInfo(3, "${firstDelaySeconds}s", Icons.Rounded.Timer),
        StepBadgeInfo(4, "Dados ON", Icons.Rounded.CellTower),
        StepBadgeInfo(5, "${secondDelaySeconds}s", Icons.Rounded.Timer),
        StepBadgeInfo(6, "Toque 2", Icons.Rounded.TouchApp),
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        steps.forEach { step ->
            val isActive = activeStep == step.index
            val isDone = activeStep > step.index
            val targetColor = when {
                isActive -> MaterialTheme.colorScheme.primaryContainer
                isDone -> LocalStatusPalette.current.ready.copy(alpha = 0.16f)
                else -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f)
            }
            val bgColor by animateColorAsState(targetColor, tween(220), label = "stepBg")
            val contentColor = when {
                isActive -> MaterialTheme.colorScheme.primary
                isDone -> LocalStatusPalette.current.ready
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bgColor)
                    .border(
                        width = if (isActive) 1.2.dp else 0.6.dp,
                        color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(12.dp),
                    )
                    .padding(vertical = 8.dp, horizontal = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = if (isDone) Icons.Rounded.CheckCircle else step.icon,
                    contentDescription = step.label,
                    tint = contentColor,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = step.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                )
            }
        }
    }
}

private data class StepBadgeInfo(
    val index: Int,
    val label: String,
    val icon: ImageVector,
)

@Composable
fun DelayStepperRow(
    title: String,
    subtitle: String,
    seconds: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilledTonalIconButton(
                onClick = onDecrement,
                enabled = seconds > 1,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("${testTagPrefix}_minus"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = "Diminuir $title",
                )
            }
            Box(
                modifier = Modifier
                    .width(46.dp)
                    .height(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "${seconds}s",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            FilledTonalIconButton(
                onClick = onIncrement,
                enabled = seconds < 30,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("${testTagPrefix}_plus"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Aumentar $title",
                )
            }
        }
    }
}

@Composable
fun StatusDot(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(color),
    )
}
