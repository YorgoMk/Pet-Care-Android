package com.usj.petcare.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.usj.petcare.data.local.entity.CareLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class CareLogDao {
    @Query("SELECT * FROM care_logs ORDER BY completedAtMillis DESC, id DESC")
    abstract fun observeAll(): Flow<List<CareLogEntity>>

    @Query("SELECT * FROM care_logs WHERE id = :id")
    abstract suspend fun getById(id: Long): CareLogEntity?

    /** Returns the new row id, or -1 if this occurrence was already logged. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insert(log: CareLogEntity): Long

    /** Due dates of the task's logged occurrences on or after [fromEpochDay]. */
    @Query("SELECT dueEpochDay FROM care_logs WHERE taskId = :taskId AND dueEpochDay >= :fromEpochDay")
    abstract suspend fun loggedDueDaysFrom(taskId: Long, fromEpochDay: Long): List<Long>

    /** Whether any occurrence of the task was completed in [fromMillis, untilMillis). */
    @Query(
        "SELECT EXISTS(SELECT 1 FROM care_logs WHERE taskId = :taskId " +
            "AND completedAtMillis >= :fromMillis AND completedAtMillis < :untilMillis)"
    )
    abstract suspend fun wasCompletedBetween(taskId: Long, fromMillis: Long, untilMillis: Long): Boolean

    @Query("DELETE FROM care_logs WHERE id = :id")
    abstract suspend fun deleteById(id: Long)

    @Query("UPDATE care_tasks SET nextDueEpochDay = :nextDueEpochDay WHERE id = :taskId")
    abstract suspend fun setNextDue(taskId: Long, nextDueEpochDay: Long)

    /**
     * Logs the occurrence and moves the task to its next due date in one transaction.
     * The task is advanced even if the occurrence was already logged, so it never stays stuck
     * on a date that is already done. Returns the log id, or null if it already existed.
     */
    @Transaction
    open suspend fun logAndAdvance(log: CareLogEntity, taskId: Long, nextDueEpochDay: Long): Long? {
        val rowId = insert(log)
        setNextDue(taskId, nextDueEpochDay)
        return rowId.takeIf { it != -1L }
    }

    /** Removes a log and puts its task back on the date that was due (undo). */
    @Transaction
    open suspend fun undo(log: CareLogEntity) {
        deleteById(log.id)
        log.taskId?.let { setNextDue(it, log.dueEpochDay) }
    }
}
