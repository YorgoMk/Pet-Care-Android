package com.usj.petcare.ui.view_model

data class CareTaskFormErrors(
    val title: String? = null,
    val interval: String? = null
) {
    val hasErrors: Boolean get() = title != null || interval != null
}

object CareTaskValidator {
    const val MAX_TITLE_LENGTH = 40
    const val MAX_INTERVAL = 99

    fun validate(title: String, intervalText: String): CareTaskFormErrors {
        val trimmed = title.trim()
        val titleError = when {
            trimmed.isEmpty() -> "Please enter a task name"
            trimmed.length > MAX_TITLE_LENGTH -> "Task name must be $MAX_TITLE_LENGTH characters or fewer"
            else -> null
        }
        val interval = parseInterval(intervalText)
        val intervalError = when {
            interval == null -> "Enter a whole number, for example 2"
            interval < 1 || interval > MAX_INTERVAL -> "Choose a number from 1 to $MAX_INTERVAL"
            else -> null
        }
        return CareTaskFormErrors(title = titleError, interval = intervalError)
    }

    fun parseInterval(text: String): Int? = text.trim().toIntOrNull()
}
