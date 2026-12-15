package com.usj.petcare.model

import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Decides when a task's reminder should fire. Pure functions, so the rules are unit tested.
 *
 * - The reminder is at the chosen time on the task's next due date.
 * - If that moment has passed and the task is still not done, the owner is nudged again at
 *   the chosen time on the next day, and so on until it is marked done. A reminder is never
 *   fired immediately just because a task was saved late in the day.
 */
object ReminderPlanner {

    fun nextReminder(task: CareTask, now: LocalDateTime): LocalDateTime? {
        val time = task.reminderTime ?: return null
        val onDueDate = task.nextDueDate.atTime(time)
        if (onDueDate.isAfter(now)) return onDueDate
        val todayAt = now.toLocalDate().atTime(time)
        return if (todayAt.isAfter(now)) todayAt else todayAt.plusDays(1)
    }

    /** The worker shows a notification only for a task that has reminders on and is due. */
    fun shouldNotify(task: CareTask, today: LocalDate): Boolean =
        task.reminderTime != null && !task.nextDueDate.isAfter(today)
}
