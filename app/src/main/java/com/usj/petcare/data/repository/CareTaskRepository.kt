package com.usj.petcare.data.repository

import com.usj.petcare.data.local.dao.CareLogDao
import com.usj.petcare.data.local.dao.CareTaskDao
import com.usj.petcare.data.local.entity.toEntity
import com.usj.petcare.data.reminders.ReminderSync
import com.usj.petcare.model.CareSchedule
import com.usj.petcare.model.CareTask
import com.usj.petcare.model.RepeatRule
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
            scheduleChanged -> rescheduleBasis(existing, today).dueDate(task.startDate, task.repeat)
            else -> existing.nextDueDate
        }
        val rowId = dao.upsert(task.copy(nextDueDate = nextDue).toEntity())
        val id = if (rowId == -1L) task.id else rowId
        reminders.refresh(id)
        return id
    }

    /**
     * What an existing task's new due date is based on when its repeat rule or start date
     * changes. Shared with the form, so its "Next due" preview matches what is saved.
     */
    suspend fun rescheduleBasis(existing: CareTask, today: LocalDate): RescheduleBasis {
        var from = minOf(existing.nextDueDate, today)
        val log = logDao ?: return RescheduleBasis(from, emptySet())

        val startOfToday = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val startOfTomorrow = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        if (log.wasCompletedBetween(existing.id, startOfToday, startOfTomorrow)) {
            from = maxOf(from, today.plusDays(1))
        }
        val done = log.loggedDueDaysFrom(existing.id, from.toEpochDay()).map(LocalDate::ofEpochDay).toSet()
        return RescheduleBasis(from, done)
    }

    suspend fun deleteTask(id: Long) {
        dao.deleteById(id)
        reminders.refresh(id)
    }
}

/**
 * A rescheduled task starts at [from], not simply today: an overdue task stays overdue (the
 * missed care still needs doing), and care already done today is not asked for again. Dates in
 * [done] are already in the care log, which would refuse them as already done, so they're skipped.
 */
data class RescheduleBasis(val from: LocalDate, val done: Set<LocalDate>) {
    fun dueDate(start: LocalDate, rule: RepeatRule): LocalDate {
        var due = CareSchedule.firstOnOrAfter(start, rule, from)
        while (due in done) due = CareSchedule.firstAfter(start, rule, due)
        return due
    }
}
