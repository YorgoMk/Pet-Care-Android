package com.usj.petcare.data

import com.usj.petcare.data.repository.CareLogRepository
import com.usj.petcare.data.repository.CareTaskRepository
import com.usj.petcare.data.repository.CompletionResult
import com.usj.petcare.fakes.FakeCareLogDao
import com.usj.petcare.fakes.FakeCareTaskDao
import com.usj.petcare.model.CareCategory
import com.usj.petcare.model.CareTask
import com.usj.petcare.model.RepeatRule
import com.usj.petcare.model.RepeatUnit
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CareLogRepositoryTest {
    private val taskDao = FakeCareTaskDao()
    private val logDao = FakeCareLogDao(taskDao)
    private val tasks = CareTaskRepository(taskDao)
    private val logs = CareLogRepository(logDao, taskDao, ZoneId.of("Asia/Beirut"))
    private val today = LocalDate.of(2026, 12, 6)
    private val now = today.atTime(9, 30)

    private suspend fun saveTask(
        rule: RepeatRule = RepeatRule(1, RepeatUnit.DAY),
        start: LocalDate = LocalDate.of(2026, 12, 1)
    ): Long = tasks.saveTask(CareTask(0, 1, "Feed", CareCategory.FOOD, rule, start, start), today)

    @Test
    fun completingADueTaskLogsItAndMovesItToTheNextDate() = runTest {
        val id = saveTask()

        val result = logs.completeTask(id, today, now)

        assertTrue(result is CompletionResult.Done)
        val log = logs.observeLogs().first().single()
        assertEquals(today, log.dueDate)
        assertEquals(now, log.completedAt)
        assertEquals("Feed", log.taskTitle)
        assertEquals(LocalDate.of(2026, 12, 7), tasks.getTask(id)!!.nextDueDate)
    }

    @Test
    fun aSecondTapTheSameDayLogsNothing() = runTest {
        val id = saveTask()
        logs.completeTask(id, today, now)

        assertEquals(CompletionResult.NotDue, logs.completeTask(id, today, now.plusMinutes(1)))
        assertEquals(1, logDao.all.size)
    }

    @Test
    fun anOccurrenceAlreadyLoggedIsNotLoggedTwiceButTheTaskStillMovesOn() = runTest {
        val id = saveTask()
        logs.completeTask(id, today, now)
        // e.g. the task was edited and its due date went back to today
        taskDao.forceNextDue(id, today.toEpochDay())

        assertEquals(CompletionResult.AlreadyDone, logs.completeTask(id, today, now.plusHours(1)))
        assertEquals(1, logDao.all.size)
        assertEquals(LocalDate.of(2026, 12, 7), tasks.getTask(id)!!.nextDueDate)
    }

    @Test
    fun aTaskThatIsNotDueYetCannotBeCompleted() = runTest {
        val id = saveTask(start = LocalDate.of(2026, 12, 10))

        assertEquals(CompletionResult.NotDue, logs.completeTask(id, today, now))
        assertTrue(logDao.all.isEmpty())
        assertEquals(LocalDate.of(2026, 12, 10), tasks.getTask(id)!!.nextDueDate)
    }

    @Test
    fun anOverdueTaskIsLoggedAsLateAndCatchesUpPastToday() = runTest {
        val id = saveTask()
        taskDao.forceNextDue(id, LocalDate.of(2026, 12, 3).toEpochDay())

        logs.completeTask(id, today, now)

        val log = logs.observeLogs().first().single()
        assertEquals(LocalDate.of(2026, 12, 3), log.dueDate)
        assertTrue(log.wasLate)
        assertEquals(LocalDate.of(2026, 12, 7), tasks.getTask(id)!!.nextDueDate)
    }

    @Test
    fun aWeeklyTaskMovesOneWeekAhead() = runTest {
        val id = saveTask(rule = RepeatRule(1, RepeatUnit.WEEK), start = LocalDate.of(2026, 11, 29))
        taskDao.forceNextDue(id, today.toEpochDay())

        logs.completeTask(id, today, now)

        assertEquals(LocalDate.of(2026, 12, 13), tasks.getTask(id)!!.nextDueDate)
    }

    @Test
    fun undoRemovesTheLogAndMakesTheTaskDueAgain() = runTest {
        val id = saveTask()
        val done = logs.completeTask(id, today, now) as CompletionResult.Done

        logs.undoCompletion(done.logId)

        assertTrue(logDao.all.isEmpty())
        assertEquals(today, tasks.getTask(id)!!.nextDueDate)
    }

    @Test
    fun aMissingTaskIsReported() = runTest {
        assertEquals(CompletionResult.NotFound, logs.completeTask(42, today, now))
    }

    @Test
    fun logsAreListedNewestFirst() = runTest {
        val feed = saveTask()
        val walk = tasks.saveTask(
            CareTask(0, 1, "Walk", CareCategory.WALK, RepeatRule(1, RepeatUnit.DAY), today, today), today
        )
        logs.completeTask(feed, today, now)
        logs.completeTask(walk, today, now.plusHours(2))

        assertEquals(listOf("Walk", "Feed"), logs.observeLogs().first().map { it.taskTitle })
    }
}
