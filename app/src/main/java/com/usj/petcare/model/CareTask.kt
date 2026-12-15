package com.usj.petcare.model

import java.time.LocalDate
import java.time.LocalTime

data class CareTask(
    val id: Long = 0,
    val petId: Long,
    val title: String,
    val category: CareCategory,
    val repeat: RepeatRule,
    val startDate: LocalDate,
    val nextDueDate: LocalDate,
    val notes: String = "",
    /** Time of day to be reminded on each due date; null means no reminder. */
    val reminderTime: LocalTime? = null
)

enum class CareCategory(val label: String, val emoji: String) {
    FOOD("Food", "🍖"),
    GROOMING("Grooming", "✂️"),
    MEDICATION("Medication", "💊"),
    VET("Vet visit", "🩺"),
    WALK("Walk / play", "🦮"),
    OTHER("Other", "📌");

    companion object {
        fun fromName(name: String): CareCategory = entries.firstOrNull { it.name == name } ?: OTHER
    }
}

enum class RepeatUnit(val singular: String, val plural: String) {
    DAY("day", "days"),
    WEEK("week", "weeks"),
    MONTH("month", "months");

    companion object {
        fun fromName(name: String): RepeatUnit = entries.firstOrNull { it.name == name } ?: DAY
    }
}

data class RepeatRule(val interval: Int, val unit: RepeatUnit) {
    init {
        require(interval >= 1) { "interval must be at least 1" }
    }

    fun label(): String = when {
        interval == 1 && unit == RepeatUnit.DAY -> "Every day"
        interval == 1 -> "Every ${unit.singular}"
        else -> "Every $interval ${unit.plural}"
    }
}
