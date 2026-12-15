package com.usj.petcare.data

import com.usj.petcare.data.reminders.TaskReminderSync
import com.usj.petcare.data.repository.CareLogRepository
import com.usj.petcare.data.repository.CareTaskRepository
import com.usj.petcare.data.repository.CompletionResult
import com.usj.petcare.fakes.FakeCareLogDao
import com.usj.petcare.fakes.FakeCareTaskDao
import com.usj.petcare.fakes.FakeReminderScheduler
import com.usj.petcare.model.CareCategory
import com.usj.petcare.model.CareTask
import com.usj.petcare.model.RepeatRule
import com.usj.petcare.model.RepeatUnit
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskReminderSyncTest {
    private val today = LocalDate.of(2026, 12, 6)
    private var now = today.atTime(7, 0)
    private val taskDao = FakeCareTaskDao()
    private val scheduler = FakeReminderScheduler()
    private val sync = TaskReminderSync(taskDao, scheduler) { now }
    private val tasks = CareTaskRepository(taskDao, sync)
    private val logs = CareLogRepository(FakeCareLogDao(taskDao), taskDao, ZoneId.of("UTC"), sync)

    private suspend fun save(reminder: LocalTime? = LocalTime.of(9, 0), start: LocalDate = today): Long =
        tasks.saveTask(
            CareTask(0, 1, "Feed", CareCategory.FOOD, RepeatRule(1, RepeatUnit.DAY), start, start, reminderTime = reminder),
            today
        )

    @Test
    fun savingATaskWithAReminderSchedulesIt() = runTest {
        val id = save()
        assertEquals(today.atTime(9, 0), scheduler.pending[id])
    }

    @Test
    fun aTaskWithoutAReminderSchedulesNothing() = runTest {
        val id = save(reminder = null)
        assertFalse(id in scheduler.pending)
    }

    @Test
    fun editingTheTimeReplacesTheReminderInsteadOfAddingOne() = runTest {
        val id = save()
        tasks.saveTask(tasks.getTask(id)!!.copy(reminderTime = LocalTime.of(18, 30)), today)
        assertEquals(mapOf(id to today.atTime(18, 30)), scheduler.pending)
    }

    @Test
    fun turningTheReminderOffCancelsIt() = runTest {
        val id = save()
        tasks.saveTask(tasks.getTask(id)!!.copy(reminderTime = null), today)
        assertTrue(scheduler.pending.isEmpty())
        assertTrue(id in scheduler.dismissed)
    }

    @Test
    fun deletingTheTaskCancelsItsReminder() = runTest {
        val id = save()
        tasks.deleteTask(id)
        assertTrue(scheduler.pending.isEmpty())
    }

    @Test
    fun completingMovesTheReminderToTheNextDueDateAndClearsTheNotification() = runTest {
        val id = save()
        now = today.atTime(9, 5)
        assertTrue(logs.completeTask(id, today, now) is CompletionResult.Done)
        assertEquals(today.plusDays(1).atTime(9, 0), scheduler.pending[id])
        assertTrue(id in scheduler.dismissed)
    }

    @Test
    fun undoingPutsTheReminderBackOnTheMissedDay() = runTest {
        val id = save()
        now = today.atTime(8, 0)
        val done = logs.completeTask(id, today, now) as CompletionResult.Done
        logs.undoCompletion(done.logId)
        assertEquals(today.atTime(9, 0), scheduler.pending[id])
    }

    @Test
    fun refreshingTwiceStillLeavesOneReminder() = runTest {
        val id = save()
        sync.refresh(id)
        sync.refresh(id, afterRunning = true)
        assertEquals(1, scheduler.pending.size)
        assertEquals(3, scheduler.scheduleCalls)
    }
}
