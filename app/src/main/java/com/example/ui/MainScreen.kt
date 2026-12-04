package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DataToggleMode
import com.example.data.ExecutionState
import com.example.data.MacroConfig
import com.example.data.MacroRuntimeSnapshot
import com.example.ui.components.DelayStepperRow
import com.example.ui.components.InteractiveTapPad
import com.example.ui.components.SequenceTimelineStrip
import com.example.ui.components.StatusDot
import com.example.ui.theme.LocalStatusPalette
import kotlin.math.roundToInt

@Composable
fun MainScreen(
    config: MacroConfig,
    runtime: MacroRuntimeSnapshot,
    onEnableAccessibility: () -> Unit,
    onToggleSequence: () -> Unit,
    onOpenTargetPicker: () -> Unit,
    onTestTap: () -> Unit,
    onTapPositionChange: (Float, Float) -> Unit,
    onDelaysChange: (Int, Int) -> Unit,
    onDataToggleModeChange: (DataToggleMode) -> Unit,
    onShowIndicatorChange: (Boolean) -> Unit,
    onResetDefaults: () -> Unit,
) {
    val bgTop = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
    val bgBottom = MaterialTheme.colorScheme.background

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(bgTop, bgBottom, bgBottom),
                    ),
                )
                .padding(innerPadding),
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWide = maxWidth >= 680.dp
                val scrollState = rememberScrollState()

                if (isWide) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(horizontal = 24.dp, vertical = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            HeaderHeroCard(
                                config = config,
                                runtime = runtime,
                                onEnableAccessibility = onEnableAccessibility,
                                onToggleSequence = onToggleSequence,
                                onOpenTargetPicker = onOpenTargetPicker,
                            )
                            TimingAndModeCard(
                                config = config,
                                onDelaysChange = onDelaysChange,
                                onDataToggleModeChange = onDataToggleModeChange,
                                onShowIndicatorChange = onShowIndicatorChange,
                                onResetDefaults = onResetDefaults,
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            TapPositionCard(
                                config = config,
                                isServiceConnected = runtime.isServiceConnected,
                                onTapPositionChange = onTapPositionChange,
                                onOpenTargetPicker = onOpenTargetPicker,
                                onTestTap = onTestTap,
                                onResetPosition = { onTapPositionChange(0.50f, 0.88f) },
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 580.dp)
                            .align(Alignment.TopCenter)
                            .verticalScroll(scrollState)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        HeaderHeroCard(
                            config = config,
                            runtime = runtime,
                            onEnableAccessibility = onEnableAccessibility,
                            onToggleSequence = onToggleSequence,
                            onOpenTargetPicker = onOpenTargetPicker,
                        )
                        TapPositionCard(
                            config = config,
                            isServiceConnected = runtime.isServiceConnected,
                            onTapPositionChange = onTapPositionChange,
                            onOpenTargetPicker = onOpenTargetPicker,
                            onTestTap = onTestTap,
                            onResetPosition = { onTapPositionChange(0.50f, 0.88f) },
                        )
                        TimingAndModeCard(
                            config = config,
                            onDelaysChange = onDelaysChange,
                            onDataToggleModeChange = onDataToggleModeChange,
                            onShowIndicatorChange = onShowIndicatorChange,
                            onResetDefaults = onResetDefaults,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderHeroCard(
    config: MacroConfig,
    runtime: MacroRuntimeSnapshot,
    onEnableAccessibility: () -> Unit,
    onToggleSequence: () -> Unit,
    onOpenTargetPicker: () -> Unit,
) {
    val statusPalette = LocalStatusPalette.current
    val isRunning = runtime.executionState is ExecutionState.Running
    val statusColor = when {
        !runtime.isServiceConnected -> statusPalette.inactive
        isRunning -> statusPalette.waiting
        else -> statusPalette.ready
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Botão flutuante leve e automático",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Surface(
                    color = statusColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        StatusDot(color = statusColor)
                        Text(
                            text = when {
                                !runtime.isServiceConnected -> "Desativado"
                                isRunning -> "Em execução"
                                else -> "Ativo"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = statusColor,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            SequenceTimelineStrip(
                executionState = runtime.executionState,
                firstDelaySeconds = config.firstDelaySeconds,
                secondDelaySeconds = config.secondDelaySeconds,
            )

            AnimatedVisibility(visible = runtime.isServiceConnected) {
                Text(
                    text = runtime.lastStatusNote,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            if (!runtime.isServiceConnected) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Ative o serviço de Acessibilidade para exibir o botão flutuante sobre qualquer aplicativo e realizar os toques.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = onEnableAccessibility,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("enable_service_button"),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccessibilityNew,
                            contentDescription = null,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_enable_service),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onToggleSequence,
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                            .testTag("run_sequence_button"),
                        colors = if (isRunning) {
                            ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError,
                            )
                        } else {
                            ButtonDefaults.buttonColors()
                        },
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Icon(
                            imageVector = if (isRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isRunning) {
                                stringResource(R.string.action_cancel_sequence)
                            } else {
                                stringResource(R.string.action_run_sequence)
                            },
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenTargetPicker,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pick_on_screen_button"),
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(horizontal = 12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CenterFocusStrong,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_pick_on_screen),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Dica: arraste o botão flutuante ou segure para reposicionar o alvo.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onEnableAccessibility,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("accessibility_settings_icon"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.action_disable_service),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TapPositionCard(
    config: MacroConfig,
    isServiceConnected: Boolean,
    onTapPositionChange: (Float, Float) -> Unit,
    onOpenTargetPicker: () -> Unit,
    onTestTap: () -> Unit,
    onResetPosition: () -> Unit,
) {
    val xPct = (config.tapXFraction * 100f).roundToInt()
    val yPct = (config.tapYFraction * 100f).roundToInt()

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column {
                        Text(
                            text = "Posição do Toque Inferior",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "X: $xPct%  •  Y: $yPct% (da tela)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                IconButton(
                    onClick = onResetPosition,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("reset_position_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.action_reset_position),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                InteractiveTapPad(
                    tapXFraction = config.tapXFraction,
                    tapYFraction = config.tapYFraction,
                    onPositionChange = onTapPositionChange,
                    modifier = Modifier.width(136.dp),
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Ajuste fino",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Column {
                        Text(
                            text = "Horizontal (X): $xPct%",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Slider(
                            value = config.tapXFraction,
                            onValueChange = { onTapPositionChange(it, config.tapYFraction) },
                            valueRange = 0.05f..0.95f,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier.testTag("tap_x_slider"),
                        )
                    }

                    Column {
                        Text(
                            text = "Vertical (Y): $yPct%",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Slider(
                            value = config.tapYFraction,
                            onValueChange = { onTapPositionChange(config.tapXFraction, it) },
                            valueRange = 0.15f..0.98f,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier.testTag("tap_y_slider"),
                        )
                    }
                }
            }

            // Quick bottom-zone presets
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PresetChip(
                    label = "Esq. Inf.",
                    selected = xPct in 18..28 && yPct in 84..92,
                    onClick = { onTapPositionChange(0.22f, 0.88f) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("preset_bottom_left"),
                )
                PresetChip(
                    label = "Centro Inf.",
                    selected = xPct in 46..54 && yPct in 84..92,
                    onClick = { onTapPositionChange(0.50f, 0.88f) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("preset_bottom_center"),
                )
                PresetChip(
                    label = "Dir. Inf.",
                    selected = xPct in 72..82 && yPct in 84..92,
                    onClick = { onTapPositionChange(0.78f, 0.88f) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("preset_bottom_right"),
                )
            }

            if (isServiceConnected) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onTestTap,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("test_tap_button"),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Text(stringResource(R.string.action_test_tap))
                    }
                    OutlinedButton(
                        onClick = onOpenTargetPicker,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("card_pick_on_screen_button"),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Text("Alvo Sobreposto")
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
            )
        },
        modifier = modifier,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimingAndModeCard(
    config: MacroConfig,
    onDelaysChange: (Int, Int) -> Unit,
    onDataToggleModeChange: (DataToggleMode) -> Unit,
    onShowIndicatorChange: (Boolean) -> Unit,
    onResetDefaults: () -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "Tempos e Dados Móveis",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                if (config.firstDelaySeconds != 4 || config.secondDelaySeconds != 3) {
                    TextButton(
                        onClick = onResetDefaults,
                        modifier = Modifier.testTag("reset_defaults_button"),
                    ) {
                        Text("Padrão 4s / 3s")
                    }
                }
            }

            DelayStepperRow(
                title = "Espera após 1º toque",
                subtitle = "Antes de reativar os dados móveis",
                seconds = config.firstDelaySeconds,
                onDecrement = { onDelaysChange(config.firstDelaySeconds - 1, config.secondDelaySeconds) },
                onIncrement = { onDelaysChange(config.firstDelaySeconds + 1, config.secondDelaySeconds) },
                testTagPrefix = "delay_1",
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            DelayStepperRow(
                title = "Espera após reativar dados",
                subtitle = "Antes de executar o 2º toque",
                seconds = config.secondDelaySeconds,
                onDecrement = { onDelaysChange(config.firstDelaySeconds, config.secondDelaySeconds - 1) },
                onIncrement = { onDelaysChange(config.firstDelaySeconds, config.secondDelaySeconds + 1) },
                testTagPrefix = "delay_2",
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Modo de controle dos dados móveis",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    DataToggleMode.entries.forEach { mode ->
                        FilterChip(
                            selected = config.dataToggleMode == mode,
                            onClick = { onDataToggleModeChange(mode) },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("mode_chip_${mode.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                        )
                    }
                }
                Text(
                    text = config.dataToggleMode.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pulso visual no toque",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Exibe um anel discreto onde o toque foi executado",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = config.showTapIndicator,
                    onCheckedChange = onShowIndicatorChange,
                    modifier = Modifier.testTag("tap_indicator_switch"),
                )
            }
        }
    }
}
