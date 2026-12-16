package com.usj.petcare.fakes

import com.usj.petcare.data.settings.ReminderSettingsStore
import com.usj.petcare.model.ReminderSettings
import java.time.LocalTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class FakeReminderSettingsStore(initial: ReminderSettings = ReminderSettings()) : ReminderSettingsStore {
    private val state = MutableStateFlow(initial)
    override val settings: StateFlow<ReminderSettings> = state

    override suspend fun setEnabled(enabled: Boolean) {
        state.value = state.value.copy(enabled = enabled)
    }

    override suspend fun setDefaultTime(time: LocalTime) {
        state.value = state.value.copy(defaultTime = time)
    }
}
