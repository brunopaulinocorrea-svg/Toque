package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.automation.MobileDataController
import com.example.data.DataToggleMode
import com.example.data.MacroConfig
import com.example.data.MacroPreferences
import com.example.data.MacroRuntimeSnapshot
import com.example.data.MacroStateStore
import com.example.service.QuickTouchAccessibilityService
import kotlinx.coroutines.flow.StateFlow

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = MacroPreferences.getInstance(application)

    val config: StateFlow<MacroConfig> = preferences.config
    val runtime: StateFlow<MacroRuntimeSnapshot> = MacroStateStore.state

    fun refreshSystemStatus() {
        val context = getApplication<Application>()
        val isServiceAlive = QuickTouchAccessibilityService.isAccessibilityEnabledInSystem(context)
        if (QuickTouchAccessibilityService.currentInstance() == null && !isServiceAlive) {
            MacroStateStore.setServiceConnected(false)
        } else if (QuickTouchAccessibilityService.currentInstance() != null) {
            MacroStateStore.setServiceConnected(true)
        }
        MacroStateStore.setMobileDataEnabled(MobileDataController.readMobileDataEnabled(context))
    }

    fun openAccessibilitySettings() {
        QuickTouchAccessibilityService.openAccessibilitySettings(getApplication())
    }

    fun updateTapPosition(xFraction: Float, yFraction: Float) {
        preferences.updateTapPosition(xFraction, yFraction)
    }

    fun updateDelays(firstSeconds: Int, secondSeconds: Int) {
        preferences.updateDelays(firstSeconds, secondSeconds)
    }

    fun updateDataToggleMode(mode: DataToggleMode) {
        preferences.updateDataToggleMode(mode)
    }

    fun updateShowTapIndicator(show: Boolean) {
        preferences.updateShowTapIndicator(show)
    }

    fun resetPositionAndDelays() {
        preferences.resetDefaults()
    }

    fun toggleSequenceExecution() {
        val service = QuickTouchAccessibilityService.currentInstance() ?: return
        service.triggerSequenceFromUi()
    }

    fun cancelSequence() {
        QuickTouchAccessibilityService.currentInstance()?.cancelSequenceFromUi()
    }

    fun openOnScreenTargetPicker() {
        QuickTouchAccessibilityService.currentInstance()?.openTargetPicker()
    }

    fun testTapPosition() {
        QuickTouchAccessibilityService.currentInstance()?.testTapFromUi()
    }
}
