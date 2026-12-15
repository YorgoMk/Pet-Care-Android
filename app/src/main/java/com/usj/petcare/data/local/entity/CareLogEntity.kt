package com.usj.petcare.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.usj.petcare.model.CareCategory
import com.usj.petcare.model.CareLog
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * A row per completed occurrence. The unique index on (taskId, dueEpochDay) means the same
 * occurrence can never be logged twice. Deleting a pet deletes its logs; deleting a task
 * keeps its logs (taskId becomes null) so the history stays complete.
 */
@Entity(
    tableName = "care_logs",
    foreignKeys = [
        ForeignKey(
            entity = PetEntity::class,
            parentColumns = ["id"],
            childColumns = ["petId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = CareTaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("petId"),
        Index(value = ["taskId", "dueEpochDay"], unique = true)
    ]
)
data class CareLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val taskId: Long?,
    val petId: Long,
    val taskTitle: String,
    val category: String,
    val dueEpochDay: Long,
    val completedAtMillis: Long
) {
    fun toDomain(zone: ZoneId): CareLog = CareLog(
        id = id,
        taskId = taskId,
        petId = petId,
        taskTitle = taskTitle,
        category = CareCategory.fromName(category),
        dueDate = LocalDate.ofEpochDay(dueEpochDay),
        completedAt = LocalDateTime.ofInstant(Instant.ofEpochMilli(completedAtMillis), zone)
    )
}

fun CareLog.toEntity(zone: ZoneId): CareLogEntity = CareLogEntity(
    id = id,
    taskId = taskId,
    petId = petId,
    taskTitle = taskTitle,
    category = category.name,
    dueEpochDay = dueDate.toEpochDay(),
    completedAtMillis = completedAt.atZone(zone).toInstant().toEpochMilli()
)
