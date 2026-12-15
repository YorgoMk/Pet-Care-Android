package com.usj.petcare.data.reminders

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/**
 * One unique OneTimeWorkRequest per task ("reminder-<taskId>"). WorkManager keeps it across
 * app restarts and reboots. Timing is approximate: Android may delay it (Doze, battery saver),
 * so a reminder can arrive some minutes after the chosen time, never before.
 */
class WorkManagerReminderScheduler(context: Context) : ReminderScheduler {
    private val appContext = context.applicationContext
    private val workManager get() = WorkManager.getInstance(appContext)

    override fun schedule(taskId: Long, at: LocalDateTime, now: LocalDateTime, afterRunning: Boolean) {
        val delay = Duration.between(now, at).coerceAtLeast(Duration.ZERO)
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delay.toMillis(), TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(ReminderWorker.KEY_TASK_ID to taskId))
            .addTag(TAG)
            .build()
        val policy = if (afterRunning) ExistingWorkPolicy.APPEND_OR_REPLACE else ExistingWorkPolicy.REPLACE
        workManager.enqueueUniqueWork(workName(taskId), policy, request)
    }

    override fun cancel(taskId: Long) {
        workManager.cancelUniqueWork(workName(taskId))
    }

    override fun dismiss(taskId: Long) {
        NotificationManagerCompat.from(appContext).cancel(ReminderNotifier.notificationId(taskId))
    }

    companion object {
        const val TAG = "care-reminder"
        fun workName(taskId: Long) = "reminder-$taskId"
    }
}
