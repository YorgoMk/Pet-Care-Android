package com.usj.petcare.model

import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderPlannerTest {
    private val today = LocalDate.of(2026, 12, 6)
    private val nine = LocalTime.of(9, 0)

    private fun task(nextDue: LocalDate, reminder: LocalTime? = nine) = CareTask(
        id = 1, petId = 1, title = "Feed", category = CareCategory.FOOD,
        repeat = RepeatRule(1, RepeatUnit.DAY), startDate = LocalDate.of(2026, 12, 1),
        nextDueDate = nextDue, reminderTime = reminder
    )

    @Test
    fun noReminderWhenTurnedOff() {
        assertNull(ReminderPlanner.nextReminder(task(today, reminder = null), today.atTime(8, 0)))
    }

    @Test
    fun remindsAtTheChosenTimeOnTheDueDate() {
        assertEquals(
            LocalDate.of(2026, 12, 10).atTime(9, 0),
            ReminderPlanner.nextReminder(task(LocalDate.of(2026, 12, 10)), today.atTime(20, 0))
        )
    }

    @Test
    fun dueTodayBeforeTheTimeRemindsLaterToday() {
        assertEquals(today.atTime(9, 0), ReminderPlanner.nextReminder(task(today), today.atTime(7, 30)))
    }

    @Test
    fun dueTodayAfterTheTimeWaitsForTomorrowInsteadOfFiringAtOnce() {
        assertEquals(today.plusDays(1).atTime(9, 0), ReminderPlanner.nextReminder(task(today), today.atTime(15, 0)))
    }

    @Test
    fun exactlyAtTheTimeMovesOnSoTheWorkerDoesNotRepeatItself() {
        assertEquals(today.plusDays(1).atTime(9, 0), ReminderPlanner.nextReminder(task(today), today.atTime(9, 0)))
    }

    @Test
    fun overdueTasksAreNudgedOnceADay() {
        val overdue = task(LocalDate.of(2026, 12, 2))
        assertEquals(today.atTime(9, 0), ReminderPlanner.nextReminder(overdue, today.atTime(6, 0)))
        assertEquals(today.plusDays(1).atTime(9, 0), ReminderPlanner.nextReminder(overdue, today.atTime(10, 0)))
    }

    @Test
    fun notifiesOnlyForDueTasksWithRemindersOn() {
        assertTrue(ReminderPlanner.shouldNotify(task(today), today))
        assertTrue(ReminderPlanner.shouldNotify(task(today.minusDays(3)), today))
        assertFalse(ReminderPlanner.shouldNotify(task(today.plusDays(1)), today))
        assertFalse(ReminderPlanner.shouldNotify(task(today, reminder = null), today))
    }
}
