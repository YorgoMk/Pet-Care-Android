package com.usj.petcare.ui

import androidx.lifecycle.SavedStateHandle
import com.usj.petcare.data.repository.CareTaskRepository
import com.usj.petcare.fakes.FakeCareTaskDao
import com.usj.petcare.fakes.FakeReminderSettingsStore
import com.usj.petcare.model.CareCategory
import com.usj.petcare.model.CareTask
import com.usj.petcare.model.ReminderSettings
import com.usj.petcare.model.RepeatRule
import com.usj.petcare.model.RepeatUnit
import com.usj.petcare.ui.navigation.PetCareDestinations
import com.usj.petcare.ui.view_model.CareTaskFormViewModel
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CareTaskFormViewModelTest {
    private val repository = CareTaskRepository(FakeCareTaskDao())
    private val today = LocalDate.of(2026, 12, 6)
    private fun handle(taskId: Long? = null) = SavedStateHandle(
        buildMap {
            put(PetCareDestinations.PET_ID_ARG, 7L)
            if (taskId != null) put(PetCareDestinations.TASK_ID_ARG, taskId)
        }
    )

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun newFormStartsTodayEveryDay() {
        val vm = CareTaskFormViewModel(handle(), repository) { today }
        val state = vm.uiState.value
        assertEquals(today, state.startDate)
        assertEquals("Every day", state.repeatRule!!.label())
        assertFalse(state.isEditing)
    }

    @Test
    fun invalidFormShowsErrorsAndSavesNothing() = runTest {
        val vm = CareTaskFormViewModel(handle(), repository) { today }
        vm.onIntervalChange("0")
        vm.save()
        assertEquals("Please enter a task name", vm.uiState.value.errors.title)
        assertEquals("Choose a number from 1 to 99", vm.uiState.value.errors.interval)
        assertTrue(repository.observeTasksForPet(7).first().isEmpty())
    }

    @Test
    fun validFormSavesForThePetAndPreviewsTheDueDate() = runTest {
        val vm = CareTaskFormViewModel(handle(), repository) { today }
        vm.onTitleChange("  Bath ")
        vm.onCategoryChange(CareCategory.GROOMING)
        vm.onIntervalChange("2")
        vm.onUnitChange(RepeatUnit.WEEK)
        vm.onStartDateChange(LocalDate.of(2026, 11, 30))
        assertEquals(LocalDate.of(2026, 12, 14), vm.uiState.value.previewNextDue(today))
        vm.save()

        assertTrue(vm.uiState.value.isSaved)
        val saved = repository.observeTasksForPet(7).first().single()
        assertEquals("Bath", saved.title)
        assertEquals(RepeatRule(2, RepeatUnit.WEEK), saved.repeat)
        assertEquals(LocalDate.of(2026, 12, 14), saved.nextDueDate)
    }

    @Test
    fun intervalKeepsOnlyDigits() {
        val vm = CareTaskFormViewModel(handle(), repository) { today }
        vm.onIntervalChange("1a2b3")
        assertEquals("12", vm.uiState.value.intervalText)
    }

    @Test
    fun editLoadsTheTaskAndDeleteRemovesIt() = runTest {
        val id = repository.saveTask(
            CareTask(0, 7, "Vet check", CareCategory.VET, RepeatRule(6, RepeatUnit.MONTH), today, today), today
        )
        val vm = CareTaskFormViewModel(handle(id), repository) { today }
        assertTrue(vm.uiState.value.isEditing)
        assertEquals("Vet check", vm.uiState.value.title)
        assertEquals("6", vm.uiState.value.intervalText)
        assertEquals(RepeatUnit.MONTH, vm.uiState.value.unit)

        vm.delete()
        assertTrue(vm.uiState.value.isDeleted)
        assertNull(repository.getTask(id))
    }

    @Test
    fun reminderIsSavedOnlyWhenSwitchedOn() = runTest {
        val vm = CareTaskFormViewModel(handle(), repository) { today }
        assertFalse(vm.uiState.value.reminderEnabled)
        vm.onTitleChange("Dinner")
        vm.onReminderEnabledChange(true)
        vm.onReminderTimeChange(LocalTime.of(18, 30, 15))
        vm.save()
        assertEquals(LocalTime.of(18, 30), repository.observeTasksForPet(7).first().single().reminderTime)
    }

    @Test
    fun editLoadsTheReminderAndSwitchingOffClearsIt() = runTest {
        val id = repository.saveTask(
            CareTask(0, 7, "Pill", CareCategory.MEDICATION, RepeatRule(1, RepeatUnit.DAY), today, today,
                reminderTime = LocalTime.of(8, 15)),
            today
        )
        val vm = CareTaskFormViewModel(handle(id), repository) { today }
        assertTrue(vm.uiState.value.reminderEnabled)
        assertEquals(LocalTime.of(8, 15), vm.uiState.value.reminderTime)

        vm.onReminderEnabledChange(false)
        vm.save()
        assertNull(repository.getTask(id)!!.reminderTime)
    }

    @Test
    fun newTaskUsesTheDefaultTimeFromSettings() {
        val settings = FakeReminderSettingsStore(ReminderSettings(defaultTime = LocalTime.of(7, 30)))
        val vm = CareTaskFormViewModel(handle(), repository, settings) { today }
        assertEquals(LocalTime.of(7, 30), vm.uiState.value.reminderTime)
        assertFalse(vm.uiState.value.remindersPaused)
    }

    @Test
    fun editingKeepsTheTasksOwnTimeAndShowsWhenRemindersArePaused() = runTest {
        val id = repository.saveTask(
            CareTask(0, 7, "Pill", CareCategory.MEDICATION, RepeatRule(1, RepeatUnit.DAY), today, today,
                reminderTime = LocalTime.of(21, 0)),
            today
        )
        val settings = FakeReminderSettingsStore(ReminderSettings(enabled = false, defaultTime = LocalTime.of(7, 30)))
        val vm = CareTaskFormViewModel(handle(id), repository, settings) { today }
        assertEquals(LocalTime.of(21, 0), vm.uiState.value.reminderTime)
        assertTrue(vm.uiState.value.remindersPaused)
    }
}
