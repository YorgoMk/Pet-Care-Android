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
import java.time.ZoneOffset
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Changing a task's repeat rule or start date must respect care that is already logged. */
class TaskEditAfterCompletionTest {
    private val zone = ZoneOffset.UTC
    private val taskDao = FakeCareTaskDao()
    private val logDao = FakeCareLogDao(taskDao)
    private val tasks = CareTaskRepository(taskDao, logDao = logDao, zone = zone)
    private val logs = CareLogRepository(logDao, taskDao, zone = zone)
    private val today = LocalDate.of(2026, 12, 6)
    private val now = today.atTime(9, 0)

    private suspend fun dailyTask(start: LocalDate = LocalDate.of(2026, 12, 1)): Long =
        tasks.saveTask(
            CareTask(
                petId = 1,
                title = "Walk",
                category = CareCategory.WALK,
                repeat = RepeatRule(1, RepeatUnit.DAY),
                startDate = start,
                nextDueDate = start
            ),
            today
        )

    private suspend fun edit(id: Long, rule: RepeatRule, start: LocalDate) {
        val task = tasks.getTask(id)!!
        tasks.saveTask(task.copy(repeat = rule, startDate = start), today)
    }

    @Test
    fun changingTheRuleAfterDoneTodayDoesNotMakeItDueTodayAgain() = runTest {
        val id = dailyTask()
        assertTrue(logs.completeTask(id, today, now) is CompletionResult.Done)

        // Every 2 days from 2 Dec falls on 6 Dec (today), which is already done.
        edit(id, RepeatRule(2, RepeatUnit.DAY), LocalDate.of(2026, 12, 2))

        assertEquals(LocalDate.of(2026, 12, 8), tasks.getTask(id)!!.nextDueDate)
        assertEquals(CompletionResult.NotDue, logs.completeTask(id, today, now))
    }

    @Test
    fun catchingUpAnOverdueTaskTodayAlsoCountsAsDoneToday() = runTest {
        val id = dailyTask()
        taskDao.forceNextDue(id, LocalDate.of(2026, 12, 3).toEpochDay())
        logs.completeTask(id, today, now) // logs the 3 Dec occurrence, done today

        edit(id, RepeatRule(2, RepeatUnit.DAY), LocalDate.of(2026, 12, 2))

        assertEquals(LocalDate.of(2026, 12, 8), tasks.getTask(id)!!.nextDueDate)
    }

    @Test
    fun changingTheRuleOfAnOverdueTaskKeepsItOverdue() = runTest {
        val id = dailyTask()
        taskDao.forceNextDue(id, LocalDate.of(2026, 12, 2).toEpochDay())

        // Every 3 days from 1 Dec: 1, 4, 7 Dec. The first one not yet handled is 4 Dec.
        edit(id, RepeatRule(3, RepeatUnit.DAY), LocalDate.of(2026, 12, 1))

        assertEquals(LocalDate.of(2026, 12, 4), tasks.getTask(id)!!.nextDueDate)
    }

    @Test
    fun anOccurrenceAlreadyInTheLogIsSkipped() = runTest {
        val id = dailyTask()
        logs.completeTask(id, today, now)
        logs.completeTask(id, today.plusDays(1), now.plusDays(1)) // 7 Dec done in advance of the edit

        // Back on "every day" from 1 Dec, edited on 6 Dec after today's walk: 7 Dec is done too.
        edit(id, RepeatRule(1, RepeatUnit.DAY), LocalDate.of(2026, 11, 30))

        assertEquals(LocalDate.of(2026, 12, 8), tasks.getTask(id)!!.nextDueDate)
    }

    @Test
    fun aTaskWithNothingDoneStillGetsTheFirstDateFromToday() = runTest {
        val id = dailyTask()
        edit(id, RepeatRule(2, RepeatUnit.DAY), LocalDate.of(2026, 12, 2))
        assertEquals(today, tasks.getTask(id)!!.nextDueDate)
    }
}
