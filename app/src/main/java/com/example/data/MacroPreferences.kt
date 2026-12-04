package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class DataToggleMode(val label: String, val description: String) {
    AUTO(
        label = "Automático",
        description = "Usa Root/Sistema se disponível, ou Painel Rápido via Acessibilidade",
    ),
    QUICK_SETTINGS(
        label = "Painel Rápido",
        description = "Abre as Configurações Rápidas e alterna o bloco de Dados Móveis",
    ),
    ROOT(
        label = "Root (su)",
        description = "Executa 'svc data disable/enable' instantaneamente sem abrir painéis",
    ),
}

data class MacroConfig(
    val tapXFraction: Float = 0.50f,
    val tapYFraction: Float = 0.88f,
    val firstDelaySeconds: Int = 4,
    val secondDelaySeconds: Int = 3,
    val dataToggleMode: DataToggleMode = DataToggleMode.AUTO,
    val showTapIndicator: Boolean = true,
    val floatingButtonX: Int = -1,
    val floatingButtonY: Int = -1,
)

class MacroPreferences private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _config = MutableStateFlow(readConfig())
    val config: StateFlow<MacroConfig> = _config.asStateFlow()

    private fun readConfig(): MacroConfig {
        val modeName = prefs.getString(KEY_TOGGLE_MODE, DataToggleMode.AUTO.name)
        val mode = runCatching { DataToggleMode.valueOf(modeName ?: DataToggleMode.AUTO.name) }
            .getOrDefault(DataToggleMode.AUTO)
        return MacroConfig(
            tapXFraction = prefs.getFloat(KEY_TAP_X, 0.50f).coerceIn(0.05f, 0.95f),
            tapYFraction = prefs.getFloat(KEY_TAP_Y, 0.88f).coerceIn(0.15f, 0.98f),
            firstDelaySeconds = prefs.getInt(KEY_DELAY_1, 4).coerceIn(1, 30),
            secondDelaySeconds = prefs.getInt(KEY_DELAY_2, 3).coerceIn(1, 30),
            dataToggleMode = mode,
            showTapIndicator = prefs.getBoolean(KEY_SHOW_INDICATOR, true),
            floatingButtonX = prefs.getInt(KEY_FLOAT_X, -1),
            floatingButtonY = prefs.getInt(KEY_FLOAT_Y, -1),
        )
    }

    fun updateTapPosition(xFraction: Float, yFraction: Float) {
        val clampedX = xFraction.coerceIn(0.05f, 0.95f)
        val clampedY = yFraction.coerceIn(0.15f, 0.98f)
        prefs.edit()
            .putFloat(KEY_TAP_X, clampedX)
            .putFloat(KEY_TAP_Y, clampedY)
            .apply()
        _config.value = _config.value.copy(tapXFraction = clampedX, tapYFraction = clampedY)
    }

    fun updateDelays(firstSeconds: Int, secondSeconds: Int) {
        val d1 = firstSeconds.coerceIn(1, 30)
        val d2 = secondSeconds.coerceIn(1, 30)
        prefs.edit()
            .putInt(KEY_DELAY_1, d1)
            .putInt(KEY_DELAY_2, d2)
            .apply()
        _config.value = _config.value.copy(firstDelaySeconds = d1, secondDelaySeconds = d2)
    }

    fun updateDataToggleMode(mode: DataToggleMode) {
        prefs.edit().putString(KEY_TOGGLE_MODE, mode.name).apply()
        _config.value = _config.value.copy(dataToggleMode = mode)
    }

    fun updateShowTapIndicator(show: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_INDICATOR, show).apply()
        _config.value = _config.value.copy(showTapIndicator = show)
    }

    fun updateFloatingPosition(x: Int, y: Int) {
        prefs.edit()
            .putInt(KEY_FLOAT_X, x)
            .putInt(KEY_FLOAT_Y, y)
            .apply()
        _config.value = _config.value.copy(floatingButtonX = x, floatingButtonY = y)
    }

    fun resetDefaults() {
        prefs.edit()
            .putFloat(KEY_TAP_X, 0.50f)
            .putFloat(KEY_TAP_Y, 0.88f)
            .putInt(KEY_DELAY_1, 4)
            .putInt(KEY_DELAY_2, 3)
            .apply()
        _config.value = _config.value.copy(
            tapXFraction = 0.50f,
            tapYFraction = 0.88f,
            firstDelaySeconds = 4,
            secondDelaySeconds = 3,
        )
    }

    companion object {
        private const val PREFS_NAME = "toque_rapido_prefs"
        private const val KEY_TAP_X = "tap_x_fraction"
        private const val KEY_TAP_Y = "tap_y_fraction"
        private const val KEY_DELAY_1 = "delay_1_seconds"
        private const val KEY_DELAY_2 = "delay_2_seconds"
        private const val KEY_TOGGLE_MODE = "data_toggle_mode"
        private const val KEY_SHOW_INDICATOR = "show_tap_indicator"
        private const val KEY_FLOAT_X = "floating_button_x"
        private const val KEY_FLOAT_Y = "floating_button_y"

        @Volatile
        private var instance: MacroPreferences? = null

        fun getInstance(context: Context): MacroPreferences {
            return instance ?: synchronized(this) {
                instance ?: MacroPreferences(context).also { instance = it }
            }
        }
    }
}
