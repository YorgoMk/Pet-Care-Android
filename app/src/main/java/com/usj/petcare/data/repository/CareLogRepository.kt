package com.usj.petcare.data.repository

import com.usj.petcare.data.local.dao.CareLogDao
import com.usj.petcare.data.local.dao.CareTaskDao
import com.usj.petcare.data.local.entity.toEntity
import com.usj.petcare.data.reminders.ReminderSync
import com.usj.petcare.model.CareLog
import com.usj.petcare.model.CareSchedule
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

sealed interface CompletionResult {
    /** The occurrence was logged and the task moved to its next due date. */
    data class Done(val logId: Long, val taskTitle: String) : CompletionResult

    /** This occurrence was already in the log (for example a double tap). */
    data object AlreadyDone : CompletionResult

    /** The task is not due yet, so there is nothing to complete. */
    data object NotDue : CompletionResult

    data object NotFound : CompletionResult
}

class CareLogRepository(
    private val logDao: CareLogDao,
    private val taskDao: CareTaskDao,
    private val zone: ZoneId = ZoneId.systemDefault(),
    private val reminders: ReminderSync = ReminderSync.None
) {
    fun observeLogs(): Flow<List<CareLog>> =
        logDao.observeAll().map { rows -> rows.map { it.toDomain(zone) } }

    /**
     * Marks the task's current occurrence as done. The task is read again from the database,
     * so a stale screen cannot complete an occurrence twice. An overdue task catches up: its
     * next due date becomes the first occurrence after today, not the one after the missed day.
     */
    suspend fun completeTask(taskId: Long, today: LocalDate, now: LocalDateTime): CompletionResult {
        val task = taskDao.getById(taskId)?.toDomain() ?: return CompletionResult.NotFound
        if (task.nextDueDate.isAfter(today)) return CompletionResult.NotDue

        val log = CareLog(
            taskId = task.id,
            petId = task.petId,
            taskTitle = task.title,
            category = task.category,
            dueDate = task.nextDueDate,
            completedAt = now
        )
        val nextDue = CareSchedule.firstAfter(task.startDate, task.repeat, today)
        val logId = logDao.logAndAdvance(log.toEntity(zone), task.id, nextDue.toEpochDay())
        reminders.refresh(task.id)
        return if (logId == null) CompletionResult.AlreadyDone else CompletionResult.Done(logId, task.title)
    }

    /** Undoes a completion: removes the log and makes the task due again on that date. */
    suspend fun undoCompletion(logId: Long) {
        val log = logDao.getById(logId) ?: return
        logDao.undo(log)
        log.taskId?.let { reminders.refresh(it) }
    }
}
