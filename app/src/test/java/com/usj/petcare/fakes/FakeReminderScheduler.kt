package com.usj.petcare.fakes

import com.usj.petcare.data.reminders.ReminderScheduler
import java.time.LocalDateTime

/** Records what would be handed to WorkManager: at most one pending reminder per task. */
class FakeReminderScheduler : ReminderScheduler {
    val pending = mutableMapOf<Long, LocalDateTime>()
    val dismissed = mutableListOf<Long>()
    var scheduleCalls = 0

    override fun schedule(taskId: Long, at: LocalDateTime, now: LocalDateTime, afterRunning: Boolean) {
        scheduleCalls++
        pending[taskId] = at
    }

    override fun cancel(taskId: Long) {
        pending.remove(taskId)
    }

    override fun dismiss(taskId: Long) {
        dismissed += taskId
    }
}
