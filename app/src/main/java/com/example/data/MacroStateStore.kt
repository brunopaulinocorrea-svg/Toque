package com.example.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

sealed interface ExecutionState {
    data object Idle : ExecutionState
    data class Running(
        val stepIndex: Int,
        val totalSteps: Int,
        val label: String,
        val countdownSeconds: Int? = null,
    ) : ExecutionState

    data class Completed(val summary: String) : ExecutionState
    data class Error(val message: String) : ExecutionState
}

data class MacroRuntimeSnapshot(
    val isServiceConnected: Boolean = false,
    val isTargetPickerOpen: Boolean = false,
    val executionState: ExecutionState = ExecutionState.Idle,
    val mobileDataEnabled: Boolean? = null,
    val lastStatusNote: String = "Pronto para iniciar",
)

object MacroStateStore {
    private val _state = MutableStateFlow(MacroRuntimeSnapshot())
    val state: StateFlow<MacroRuntimeSnapshot> = _state.asStateFlow()

    fun setServiceConnected(connected: Boolean) {
        _state.update { it.copy(isServiceConnected = connected) }
    }

    fun setTargetPickerOpen(open: Boolean) {
        _state.update { it.copy(isTargetPickerOpen = open) }
    }

    fun setExecutionState(executionState: ExecutionState, note: String? = null) {
        _state.update {
            it.copy(
                executionState = executionState,
                lastStatusNote = note ?: it.lastStatusNote,
            )
        }
    }

    fun setMobileDataEnabled(enabled: Boolean?) {
        _state.update { it.copy(mobileDataEnabled = enabled) }
    }
}
