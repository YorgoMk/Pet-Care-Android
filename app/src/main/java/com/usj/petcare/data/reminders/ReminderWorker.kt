package com.usj.petcare.data.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.usj.petcare.PetCareApplication
import com.usj.petcare.model.ReminderPlanner
import java.time.LocalDateTime

/**
 * Runs at (roughly) the reminder time. It reads the task again, so a task that was deleted,
 * completed or had its reminder turned off since scheduling never produces a notification.
 * Afterwards it queues the next reminder for the same task.
 */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val taskId = inputData.getLong(KEY_TASK_ID, -1L)
        if (taskId < 0) return Result.success()

        val container = (applicationContext as PetCareApplication).container
        // Reminders switched off in Settings: refresh() cancels this task's pending work.
        if (!container.reminderSettings.current().enabled) {
            container.reminderSync.refresh(taskId, afterRunning = true)
            return Result.success()
        }
        val task = container.careTaskRepository.getTask(taskId) ?: return Result.success()
        val today = LocalDateTime.now().toLocalDate()

        if (ReminderPlanner.shouldNotify(task, today)) {
            val petName = container.petRepository.getPet(task.petId)?.name.orEmpty()
            ReminderNotifier(applicationContext).show(task, petName, today)
        }
        container.reminderSync.refresh(taskId, afterRunning = true)
        return Result.success()
    }

    companion object {
        const val KEY_TASK_ID = "taskId"
    }
}
