package com.usj.petcare.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.usj.petcare.data.local.entity.CareTaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CareTaskDao {
    @Query("SELECT * FROM care_tasks WHERE petId = :petId ORDER BY nextDueEpochDay, title COLLATE NOCASE")
    fun observeForPet(petId: Long): Flow<List<CareTaskEntity>>

    @Query("SELECT * FROM care_tasks ORDER BY nextDueEpochDay, title COLLATE NOCASE")
    fun observeAll(): Flow<List<CareTaskEntity>>

    @Query("SELECT * FROM care_tasks WHERE id = :id")
    suspend fun getById(id: Long): CareTaskEntity?

    @Upsert
    suspend fun upsert(task: CareTaskEntity): Long

    @Query("DELETE FROM care_tasks WHERE id = :id")
    suspend fun deleteById(id: Long)
}
