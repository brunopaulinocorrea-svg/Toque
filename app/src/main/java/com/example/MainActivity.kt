package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.MainScreen
import com.example.ui.MainViewModel
import com.example.ui.theme.ToqueRapidoTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ToqueRapidoTheme {
                val config by viewModel.config.collectAsStateWithLifecycle()
                val runtime by viewModel.runtime.collectAsStateWithLifecycle()

                MainScreen(
                    config = config,
                    runtime = runtime,
                    onEnableAccessibility = viewModel::openAccessibilitySettings,
                    onToggleSequence = viewModel::toggleSequenceExecution,
                    onOpenTargetPicker = viewModel::openOnScreenTargetPicker,
                    onTestTap = viewModel::testTapPosition,
                    onTapPositionChange = viewModel::updateTapPosition,
                    onDelaysChange = viewModel::updateDelays,
                    onDataToggleModeChange = viewModel::updateDataToggleMode,
                    onShowIndicatorChange = viewModel::updateShowTapIndicator,
                    onResetDefaults = viewModel::resetPositionAndDelays,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshSystemStatus()
    }
}
