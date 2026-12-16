package com.usj.petcare.data

import androidx.lifecycle.SavedStateHandle
import com.usj.petcare.data.repository.CareLogRepository
import com.usj.petcare.data.repository.CareTaskRepository
import com.usj.petcare.fakes.FakeCareLogDao
import com.usj.petcare.fakes.FakeCareTaskDao
import com.usj.petcare.model.CareCategory
import com.usj.petcare.model.CareTask
import com.usj.petcare.model.RepeatRule
import com.usj.petcare.model.RepeatUnit
import com.usj.petcare.ui.navigation.PetCareDestinations
import com.usj.petcare.ui.view_model.CareTaskFormViewModel
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TaskEditKeepsDueDateTest {
    private val zone = ZoneOffset.UTC
    private val taskDao = FakeCareTaskDao()
    private val logDao = FakeCareLogDao(taskDao)
    private val tasks = CareTaskRepository(taskDao, logDao = logDao, zone = zone)
    private val logs = CareLogRepository(logDao, taskDao, zone = zone)
    private val today = LocalDate.of(2026, 12, 16)
    private val start = LocalDate.of(2026, 12, 6)

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private suspend fun dailyTaskDoneToday(): Long {
        val id = tasks.saveTask(
            CareTask(0, 1, "Feed", CareCategory.FOOD, RepeatRule(1, RepeatUnit.DAY), start, start),
            today
        )
        logs.completeTask(id, today, today.atTime(9, 0))
        return id
    }

    @Test
    fun renamingAfterDoneKeepsTheNextDueDate() = runTest {
        val id = dailyTaskDoneToday()

        tasks.saveTask(tasks.getTask(id)!!.copy(title = "Feed breakfast", notes = "Half a cup"), today)

        assertEquals(today.plusDays(1), tasks.getTask(id)!!.nextDueDate)
    }

    @Test
    fun unchangedScheduleShowsTheSavedDateInThePreview() = runTest {
        val id = dailyTaskDoneToday()

        val form = CareTaskFormViewModel(
            SavedStateHandle(mapOf(PetCareDestinations.PET_ID_ARG to 1L, PetCareDestinations.TASK_ID_ARG to id)),
            tasks
        ) { today }

        assertEquals(today.plusDays(1), form.uiState.value.previewNextDue(today))
    }
}
