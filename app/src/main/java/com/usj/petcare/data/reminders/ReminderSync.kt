package com.usj.petcare.data.reminders

import com.usj.petcare.data.local.dao.CareTaskDao
import com.usj.petcare.model.ReminderPlanner
import java.time.LocalDateTime
import kotlinx.coroutines.flow.first

/** Brings a task's scheduled reminder in line with what is stored for it. */
interface ReminderSync {
    suspend fun refresh(taskId: Long)

    /** Re-checks every task, e.g. after reminders are switched on or off in Settings. */
    suspend fun refreshAll()

    /** Used where reminders do not matter, such as most unit tests. */
    object None : ReminderSync {
        override suspend fun refresh(taskId: Long) = Unit
        override suspend fun refreshAll() = Unit
    }
}

/**
 * Reads the task again and reschedules, cancels or dismisses its reminder. Called after a task
 * is saved, edited, deleted, completed or un-completed, and by the worker after it fires.
 * Because everything is recomputed from the database, calling it twice never creates a second
 * reminder: WorkManager keeps one unique piece of work per task.
 */
class TaskReminderSync(
    private val taskDao: CareTaskDao,
    private val scheduler: ReminderScheduler,
    /** The master switch in Settings; when it is off every reminder is cancelled. */
    private val remindersEnabled: suspend () -> Boolean = { true },
    private val now: () -> LocalDateTime = { LocalDateTime.now() }
) : ReminderSync {

    override suspend fun refresh(taskId: Long) = refresh(taskId, afterRunning = false)

    override suspend fun refreshAll() {
        taskDao.observeAll().first().forEach { refresh(it.id, afterRunning = false) }
    }

    suspend fun refresh(taskId: Long, afterRunning: Boolean) {
        val task = taskDao.getById(taskId)?.toDomain()
        val time = now()
        val at = task?.takeIf { remindersEnabled() }?.let { ReminderPlanner.nextReminder(it, time) }
        if (task == null || at == null) {
            scheduler.cancel(taskId)
            scheduler.dismiss(taskId)
            return
        }
        if (task.nextDueDate.isAfter(time.toLocalDate())) scheduler.dismiss(taskId)
        scheduler.schedule(taskId, at, time, afterRunning)
    }
}
