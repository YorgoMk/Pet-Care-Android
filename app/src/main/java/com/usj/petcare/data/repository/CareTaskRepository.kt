package com.usj.petcare.data.repository

import com.usj.petcare.data.local.dao.CareLogDao
import com.usj.petcare.data.local.dao.CareTaskDao
import com.usj.petcare.data.local.entity.toEntity
import com.usj.petcare.data.reminders.ReminderSync
import com.usj.petcare.model.CareSchedule
import com.usj.petcare.model.CareTask
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CareTaskRepository(
    private val dao: CareTaskDao,
    private val reminders: ReminderSync = ReminderSync.None,
    private val logDao: CareLogDao? = null,
    private val zone: ZoneId = ZoneId.systemDefault()
) {

    fun observeTasksForPet(petId: Long): Flow<List<CareTask>> =
        dao.observeForPet(petId).map { rows -> rows.map { it.toDomain() } }

    fun observeAllTasks(): Flow<List<CareTask>> =
        dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    suspend fun getTask(id: Long): CareTask? = dao.getById(id)?.toDomain()

    suspend fun saveTask(task: CareTask, today: LocalDate): Long {
        val existing = if (task.id == 0L) null else dao.getById(task.id)?.toDomain()
        val scheduleChanged = existing == null ||
            existing.repeat != task.repeat ||
            existing.startDate != task.startDate
        val nextDue = when {
            existing == null -> CareSchedule.firstOnOrAfter(task.startDate, task.repeat, today)
            scheduleChanged -> rescheduledDueDate(existing, task, today)
            else -> existing.nextDueDate
        }
        val rowId = dao.upsert(task.copy(nextDueDate = nextDue).toEntity())
        val id = if (rowId == -1L) task.id else rowId
        reminders.refresh(id)
        return id
    }

    /**
     * The due date after the repeat rule or start date of an existing task changes. It starts from
     * today, except that an overdue task stays overdue (the missed care still needs doing), care
     * already done today is not asked for again, and an occurrence already in the log is skipped
     * (the log would refuse it as already done).
     */
    private suspend fun rescheduledDueDate(existing: CareTask, task: CareTask, today: LocalDate): LocalDate {
        var from = minOf(existing.nextDueDate, today)
        val log = logDao ?: return CareSchedule.firstOnOrAfter(task.startDate, task.repeat, from)

        val startOfToday = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val startOfTomorrow = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        if (log.wasCompletedBetween(task.id, startOfToday, startOfTomorrow)) {
            from = maxOf(from, today.plusDays(1))
        }
        var due = CareSchedule.firstOnOrAfter(task.startDate, task.repeat, from)
        while (log.isLogged(task.id, due.toEpochDay())) {
            due = CareSchedule.firstAfter(task.startDate, task.repeat, due)
        }
        return due
    }

    suspend fun deleteTask(id: Long) {
        dao.deleteById(id)
        reminders.refresh(id)
    }
}
