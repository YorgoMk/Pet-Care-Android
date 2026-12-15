package com.usj.petcare.data.repository

import com.usj.petcare.data.local.dao.CareTaskDao
import com.usj.petcare.data.local.entity.toEntity
import com.usj.petcare.data.reminders.ReminderSync
import com.usj.petcare.model.CareSchedule
import com.usj.petcare.model.CareTask
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CareTaskRepository(
    private val dao: CareTaskDao,
    private val reminders: ReminderSync = ReminderSync.None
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
        val nextDue = if (scheduleChanged) {
            CareSchedule.firstOnOrAfter(task.startDate, task.repeat, today)
        } else {
            existing!!.nextDueDate
        }
        val rowId = dao.upsert(task.copy(nextDueDate = nextDue).toEntity())
        val id = if (rowId == -1L) task.id else rowId
        reminders.refresh(id)
        return id
    }

    suspend fun deleteTask(id: Long) {
        dao.deleteById(id)
        reminders.refresh(id)
    }
}
