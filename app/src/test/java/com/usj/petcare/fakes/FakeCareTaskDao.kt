package com.usj.petcare.fakes

import com.usj.petcare.data.local.dao.CareTaskDao
import com.usj.petcare.data.local.entity.CareTaskEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeCareTaskDao : CareTaskDao {
    private val rows = MutableStateFlow<List<CareTaskEntity>>(emptyList())
    private var nextId = 1L

    private fun sorted(list: List<CareTaskEntity>) =
        list.sortedWith(compareBy({ it.nextDueEpochDay }, { it.title.lowercase() }))

    override fun observeForPet(petId: Long): Flow<List<CareTaskEntity>> =
        rows.map { list -> sorted(list.filter { it.petId == petId }) }

    override fun observeAll(): Flow<List<CareTaskEntity>> = rows.map { sorted(it) }

    override suspend fun getById(id: Long): CareTaskEntity? = rows.value.find { it.id == id }

    override suspend fun upsert(task: CareTaskEntity): Long =
        if (task.id == 0L) {
            val saved = task.copy(id = nextId++)
            rows.value = rows.value + saved
            saved.id
        } else {
            rows.value = rows.value.map { if (it.id == task.id) task else it }
            -1L
        }

    override suspend fun deleteById(id: Long) {
        rows.value = rows.value.filterNot { it.id == id }
    }

    suspend fun forceNextDue(id: Long, epochDay: Long) {
        rows.value = rows.value.map { if (it.id == id) it.copy(nextDueEpochDay = epochDay) else it }
    }
}
