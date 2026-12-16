package com.usj.petcare.ui.view_model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.usj.petcare.data.reminders.ReminderSync
import com.usj.petcare.data.settings.ReminderSettingsStore
import com.usj.petcare.model.ReminderSettings
import java.time.LocalTime
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface SettingsUiState {
    data object Loading : SettingsUiState
    data class Content(val reminders: ReminderSettings) : SettingsUiState
}

class SettingsViewModel(
    private val store: ReminderSettingsStore,
    private val reminderSync: ReminderSync
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = store.settings
        .map { SettingsUiState.Content(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState.Loading)

    /** Saves the switch, then cancels or reschedules every task's reminder to match. */
    fun setRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            store.setEnabled(enabled)
            reminderSync.refreshAll()
        }
    }

    /** Only affects new tasks; existing tasks keep their own time. */
    fun setDefaultTime(time: LocalTime) {
        viewModelScope.launch { store.setDefaultTime(time.withSecond(0).withNano(0)) }
    }
}
