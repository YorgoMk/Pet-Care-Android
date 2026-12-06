package com.usj.petcare.model

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CareScheduleTest {
    private val daily = RepeatRule(1, RepeatUnit.DAY)
    private val everyThreeDays = RepeatRule(3, RepeatUnit.DAY)
    private val weekly = RepeatRule(1, RepeatUnit.WEEK)
    private val everyTwoWeeks = RepeatRule(2, RepeatUnit.WEEK)
    private val monthly = RepeatRule(1, RepeatUnit.MONTH)
    private val everyThreeMonths = RepeatRule(3, RepeatUnit.MONTH)

    @Test
    fun futureStartIsTheFirstDueDate() {
        val start = LocalDate.of(2026, 12, 20)
        assertEquals(start, CareSchedule.firstOnOrAfter(start, weekly, LocalDate.of(2026, 12, 6)))
    }

    @Test
    fun startTodayIsDueToday() {
        val today = LocalDate.of(2026, 12, 6)
        assertEquals(today, CareSchedule.firstOnOrAfter(today, daily, today))
    }

    @Test
    fun everyThreeDaysSkipsToTheNextMatchingDay() {
        val start = LocalDate.of(2026, 12, 1)
        assertEquals(LocalDate.of(2026, 12, 7), CareSchedule.firstOnOrAfter(start, everyThreeDays, LocalDate.of(2026, 12, 6)))
    }

    @Test
    fun everyTwoWeeksKeepsTheSameWeekday() {
        val start = LocalDate.of(2026, 11, 2)
        val next = CareSchedule.firstOnOrAfter(start, everyTwoWeeks, LocalDate.of(2026, 12, 6))
        assertEquals(LocalDate.of(2026, 12, 14), next)
        assertEquals(start.dayOfWeek, next.dayOfWeek)
    }

    @Test
    fun monthlyFromThe31stUsesTheLastDayOfShortMonths() {
        val start = LocalDate.of(2026, 1, 31)
        assertEquals(LocalDate.of(2026, 2, 28), CareSchedule.occurrence(start, monthly, 1))
        assertEquals(LocalDate.of(2026, 3, 31), CareSchedule.occurrence(start, monthly, 2))
        assertEquals(LocalDate.of(2026, 4, 30), CareSchedule.occurrence(start, monthly, 3))
    }

    @Test
    fun monthlyInALeapYearLandsOnFebruary29() {
        val start = LocalDate.of(2028, 1, 31)
        assertEquals(LocalDate.of(2028, 2, 29), CareSchedule.firstOnOrAfter(start, monthly, LocalDate.of(2028, 2, 15)))
    }

    @Test
    fun everyThreeMonthsAcrossTheYearEnd() {
        val start = LocalDate.of(2026, 3, 15)
        assertEquals(LocalDate.of(2026, 12, 15), CareSchedule.firstOnOrAfter(start, everyThreeMonths, LocalDate.of(2026, 12, 6)))
        assertEquals(LocalDate.of(2027, 3, 15), CareSchedule.firstAfter(start, everyThreeMonths, LocalDate.of(2026, 12, 15)))
    }

    @Test
    fun firstAfterNeverReturnsTheSameDay() {
        val start = LocalDate.of(2026, 12, 6)
        assertEquals(LocalDate.of(2026, 12, 13), CareSchedule.firstAfter(start, weekly, start))
    }

    @Test
    fun farPastStartIsComputedWithoutLooping() {
        val start = LocalDate.of(2000, 1, 1)
        assertEquals(LocalDate.of(2026, 12, 6), CareSchedule.firstOnOrAfter(start, daily, LocalDate.of(2026, 12, 6)))
    }

    @Test
    fun labels() {
        assertEquals("Every day", daily.label())
        assertEquals("Every 3 days", everyThreeDays.label())
        assertEquals("Every week", weekly.label())
        assertEquals("Every 3 months", everyThreeMonths.label())
    }

    @Test
    fun dueLabels() {
        val today = LocalDate.of(2026, 12, 6)
        assertEquals("Due today", CareSchedule.dueLabel(today, today))
        assertEquals("Due tomorrow", CareSchedule.dueLabel(today.plusDays(1), today))
        assertEquals("Due in 5 days", CareSchedule.dueLabel(today.plusDays(5), today))
        assertEquals("Overdue by 1 day", CareSchedule.dueLabel(today.minusDays(1), today))
        assertEquals("Overdue by 4 days", CareSchedule.dueLabel(today.minusDays(4), today))
        assertTrue(CareSchedule.isOverdue(today.minusDays(1), today))
        assertFalse(CareSchedule.isOverdue(today, today))
    }

    @Test(expected = IllegalArgumentException::class)
    fun zeroIntervalIsRejected() {
        RepeatRule(0, RepeatUnit.DAY)
    }
}
