package com.usj.petcare.model

import java.time.LocalDate
import java.time.LocalDateTime

/**
 * One completed occurrence of a care task. The task's title and category are copied in,
 * so the history still reads correctly after the task is renamed or deleted.
 */
data class CareLog(
    val id: Long = 0,
    val taskId: Long?,
    val petId: Long,
    val taskTitle: String,
    val category: CareCategory,
    val dueDate: LocalDate,
    val completedAt: LocalDateTime
) {
    val completedOn: LocalDate get() = completedAt.toLocalDate()

    /** True when the occurrence was done on a later day than it was due. */
    val wasLate: Boolean get() = completedOn.isAfter(dueDate)
}
