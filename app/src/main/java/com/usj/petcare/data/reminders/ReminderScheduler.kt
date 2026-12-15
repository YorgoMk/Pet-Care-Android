package com.usj.petcare.data.reminders

import java.time.LocalDateTime

/** Schedules at most one pending reminder per task. Implemented with WorkManager in the app. */
interface ReminderScheduler {
    /**
     * Replaces the task's pending reminder with one at [at].
     * [afterRunning] is true when called from the reminder worker itself: the next reminder is
     * queued after the running one instead of cancelling it.
     */
    fun schedule(taskId: Long, at: LocalDateTime, now: LocalDateTime, afterRunning: Boolean = false)

    fun cancel(taskId: Long)

    /** Removes the task's notification if it is showing (for example once the task is done). */
    fun dismiss(taskId: Long)
}
