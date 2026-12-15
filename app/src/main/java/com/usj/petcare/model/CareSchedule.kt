package com.usj.petcare.model

import java.time.LocalDate
import java.time.temporal.ChronoUnit

object CareSchedule {

    fun occurrence(start: LocalDate, rule: RepeatRule, index: Long): LocalDate = when (rule.unit) {
        RepeatUnit.DAY -> start.plusDays(index * rule.interval)
        RepeatUnit.WEEK -> start.plusWeeks(index * rule.interval)
        RepeatUnit.MONTH -> start.plusMonths(index * rule.interval)
    }

    fun firstOnOrAfter(start: LocalDate, rule: RepeatRule, date: LocalDate): LocalDate {
        if (!start.isBefore(date)) return start
        var index = estimateIndex(start, rule, date)
        while (index > 0 && !occurrence(start, rule, index - 1).isBefore(date)) index--
        while (occurrence(start, rule, index).isBefore(date)) index++
        return occurrence(start, rule, index)
    }

    fun firstAfter(start: LocalDate, rule: RepeatRule, date: LocalDate): LocalDate =
        firstOnOrAfter(start, rule, date.plusDays(1))

    fun dueLabel(nextDue: LocalDate, today: LocalDate): String {
        val days = ChronoUnit.DAYS.between(today, nextDue)
        return when {
            days < -1 -> "Overdue by ${-days} days"
            days == -1L -> "Overdue by 1 day"
            days == 0L -> "Due today"
            days == 1L -> "Due tomorrow"
            else -> "Due in $days days"
        }
    }

    fun isOverdue(nextDue: LocalDate, today: LocalDate): Boolean = nextDue.isBefore(today)

    private fun estimateIndex(start: LocalDate, rule: RepeatRule, date: LocalDate): Long {
        val elapsed = when (rule.unit) {
            RepeatUnit.DAY -> ChronoUnit.DAYS.between(start, date)
            RepeatUnit.WEEK -> ChronoUnit.WEEKS.between(start, date)
            RepeatUnit.MONTH -> ChronoUnit.MONTHS.between(start, date)
        }
        return (elapsed / rule.interval).coerceAtLeast(0)
    }
}
