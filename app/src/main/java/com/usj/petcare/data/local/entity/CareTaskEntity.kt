package com.usj.petcare.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.usj.petcare.model.CareCategory
import com.usj.petcare.model.CareTask
import com.usj.petcare.model.RepeatRule
import com.usj.petcare.model.RepeatUnit
import java.time.LocalDate
import java.time.LocalTime

@Entity(
    tableName = "care_tasks",
    foreignKeys = [
        ForeignKey(
            entity = PetEntity::class,
            parentColumns = ["id"],
            childColumns = ["petId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("petId")]
)
data class CareTaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val petId: Long,
    val title: String,
    val category: String,
    val repeatInterval: Int,
    val repeatUnit: String,
    val startDateEpochDay: Long,
    val nextDueEpochDay: Long,
    val notes: String,
    /** Minutes after midnight for the reminder, or null when reminders are off. */
    val reminderMinuteOfDay: Int? = null
) {
    fun toDomain(): CareTask = CareTask(
        id = id,
        petId = petId,
        title = title,
        category = CareCategory.fromName(category),
        repeat = RepeatRule(repeatInterval.coerceAtLeast(1), RepeatUnit.fromName(repeatUnit)),
        startDate = LocalDate.ofEpochDay(startDateEpochDay),
        nextDueDate = LocalDate.ofEpochDay(nextDueEpochDay),
        notes = notes,
        reminderTime = reminderMinuteOfDay?.let { LocalTime.of(it / 60, it % 60) }
    )
}

fun CareTask.toEntity(): CareTaskEntity = CareTaskEntity(
    id = id,
    petId = petId,
    title = title,
    category = category.name,
    repeatInterval = repeat.interval,
    repeatUnit = repeat.unit.name,
    startDateEpochDay = startDate.toEpochDay(),
    nextDueEpochDay = nextDueDate.toEpochDay(),
    notes = notes,
    reminderMinuteOfDay = reminderTime?.let { it.hour * 60 + it.minute }
)
