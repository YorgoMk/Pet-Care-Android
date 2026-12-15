package com.usj.petcare.ui

import com.usj.petcare.data.reminders.TaskReminderSync
import com.usj.petcare.data.repository.CareTaskRepository
import com.usj.petcare.fakes.FakeCareTaskDao
import com.usj.petcare.fakes.FakeReminderScheduler
import com.usj.petcare.fakes.FakeReminderSettingsStore
import com.usj.petcare.model.CareCategory
import com.usj.petcare.model.CareTask
import com.usj.petcare.model.RepeatRule
import com.usj.petcare.model.RepeatUnit
import com.usj.petcare.ui.view_model.SettingsUiState
import com.usj.petcare.ui.view_model.SettingsViewModel
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    private val today = LocalDate.of(2026, 12, 16)
    private val store = FakeReminderSettingsStore()
    private val taskDao = FakeCareTaskDao()
    private val scheduler = FakeReminderScheduler()
    private val sync = TaskReminderSync(taskDao, scheduler, remindersEnabled = { store.current().enabled }) { today.atTime(7, 0) }
    private val tasks = CareTaskRepository(taskDao, sync)

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private suspend fun task(title: String, reminder: LocalTime?) = tasks.saveTask(
        CareTask(0, 1, title, CareCategory.FOOD, RepeatRule(1, RepeatUnit.DAY), today, today, reminderTime = reminder),
        today
    )

    @Test
    fun showsTheStoredSettings() = runTest {
        val vm = SettingsViewModel(store, sync)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        val state = vm.uiState.value as SettingsUiState.Content
        assertTrue(state.reminders.enabled)
        assertEquals(LocalTime.of(9, 0), state.reminders.defaultTime)
    }

    @Test
    fun switchingRemindersOffCancelsEveryTaskAndOnBringsThemBack() = runTest {
        val feed = task("Feed", LocalTime.of(9, 0))
        val pill = task("Pill", LocalTime.of(20, 0))
        task("Brush", reminder = null)
        val vm = SettingsViewModel(store, sync)

        vm.setRemindersEnabled(false)
        assertFalse(store.current().enabled)
        assertTrue(scheduler.pending.isEmpty())

        vm.setRemindersEnabled(true)
        assertEquals(mapOf(feed to today.atTime(9, 0), pill to today.atTime(20, 0)), scheduler.pending)
    }

    @Test
    fun savingATaskWhileRemindersAreOffSchedulesNothing() = runTest {
        store.setEnabled(false)
        task("Feed", LocalTime.of(9, 0))
        assertTrue(scheduler.pending.isEmpty())
    }

    @Test
    fun defaultTimeIsSavedWithoutSeconds() = runTest {
        SettingsViewModel(store, sync).setDefaultTime(LocalTime.of(7, 15, 42))
        assertEquals(LocalTime.of(7, 15), store.current().defaultTime)
    }
}
