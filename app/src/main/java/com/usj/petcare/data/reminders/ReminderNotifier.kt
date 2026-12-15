package com.usj.petcare.data.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.usj.petcare.MainActivity
import com.usj.petcare.R
import com.usj.petcare.model.CareSchedule
import com.usj.petcare.model.CareTask
import java.time.LocalDate

class ReminderNotifier(context: Context) {
    private val appContext = context.applicationContext

    /** False when the user denied the permission or turned notifications off for the app. */
    fun canNotify(): Boolean {
        val permissionGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        return permissionGranted && NotificationManagerCompat.from(appContext).areNotificationsEnabled()
    }

    /**
     * Shows the reminder. The notification id is the task id, so a second reminder for the
     * same task replaces the first instead of stacking up. Returns false if it could not be shown.
     */
    fun show(task: CareTask, petName: String, today: LocalDate): Boolean {
        val title = if (petName.isBlank()) task.title else "$petName: ${task.title}"
        return post(
            id = notificationId(task.id),
            title = "${task.category.emoji} $title",
            text = CareSchedule.dueLabel(task.nextDueDate, today)
        )
    }

    /** From Settings: checks that notifications really appear on this phone. */
    fun showTest(): Boolean = post(
        id = TEST_NOTIFICATION_ID,
        title = "🐾 Test reminder",
        text = "Care reminders will look like this."
    )

    private fun post(id: Int, title: String, text: String): Boolean {
        if (!canNotify()) return false
        ensureChannel()

        val openToday = PendingIntent.getActivity(
            appContext,
            id,
            Intent(appContext, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_OPEN_TODAY, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(openToday)
            .setAutoCancel(true)
            .build()

        // Checked again right before posting, as lint requires.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        NotificationManagerCompat.from(appContext).notify(id, notification)
        return true
    }

    private fun ensureChannel() {
        val channel = NotificationChannel(CHANNEL_ID, "Care reminders", NotificationManager.IMPORTANCE_DEFAULT)
            .apply { description = "Reminders for your pets' care tasks" }
        appContext.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "care_reminders"
        /** Task ids start at 1, so this never replaces a task's notification. */
        const val TEST_NOTIFICATION_ID = 0
        fun notificationId(taskId: Long): Int = taskId.toInt()
    }
}
