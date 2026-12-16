package com.usj.petcare.model

import java.time.LocalTime

/** App-wide reminder preferences, kept between app launches. */
data class ReminderSettings(
    /** Master switch: when off, no task sends a reminder (each task keeps its own setting). */
    val enabled: Boolean = true,
    /** Time pre-filled on the form when a new task's reminder is switched on. */
    val defaultTime: LocalTime = DEFAULT_TIME
) {
    companion object {
        val DEFAULT_TIME: LocalTime = LocalTime.of(9, 0)
    }
}
