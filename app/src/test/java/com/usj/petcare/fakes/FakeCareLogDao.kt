package com.usj.petcare.fakes

import com.usj.petcare.data.local.dao.CareLogDao
import com.usj.petcare.data.local.entity.CareLogEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** In-memory log table. Mirrors the unique (taskId, dueEpochDay) index and updates the task fake. */
class FakeCareLogDao(private val taskDao: FakeCareTaskDao) : CareLogDao() {
    private val rows = MutableStateFlow<List<CareLogEntity>>(emptyList())
    private var nextId = 1L

    val all: List<CareLogEntity> get() = rows.value

    override fun observeAll(): Flow<List<CareLogEntity>> =
        rows.map { list -> list.sortedWith(compareByDescending<CareLogEntity> { it.completedAtMillis }.thenByDescending { it.id }) }

    override suspend fun getById(id: Long): CareLogEntity? = rows.value.find { it.id == id }

    override suspend fun insert(log: CareLogEntity): Long {
        val duplicate = log.taskId != null &&
            rows.value.any { it.taskId == log.taskId && it.dueEpochDay == log.dueEpochDay }
        if (duplicate) return -1L
        val saved = log.copy(id = nextId++)
        rows.value = rows.value + saved
        return saved.id
    }

    override suspend fun loggedDueDaysFrom(taskId: Long, fromEpochDay: Long): List<Long> =
        rows.value.filter { it.taskId == taskId && it.dueEpochDay >= fromEpochDay }.map { it.dueEpochDay }

    override suspend fun wasCompletedBetween(taskId: Long, fromMillis: Long, untilMillis: Long): Boolean =
        rows.value.any { it.taskId == taskId && it.completedAtMillis >= fromMillis && it.completedAtMillis < untilMillis }

    override suspend fun deleteById(id: Long) {
        rows.value = rows.value.filterNot { it.id == id }
    }

    override suspend fun setNextDue(taskId: Long, nextDueEpochDay: Long) =
        taskDao.forceNextDue(taskId, nextDueEpochDay)
}
