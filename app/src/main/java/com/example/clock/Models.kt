package com.example.clock

import java.time.LocalTime

/**
 * Defines the core types of scheduled events, driving the color engine across the UI.
 */
enum class EventType { FOCUS, COLLABORATION, REST }

/**
 * Represents a single block of time on the calendar.
 *
 * @property name The display title of the event.
 * @property startTime The starting boundary.
 * @property endTime The ending boundary.
 * @property type Determines the visual treatment and gradient map.
 * @property details Optional extended notes.
 */
data class ScheduleEvent(
    val name: String,
    val startTime: LocalTime,
    val endTime: LocalTime,
    val type: EventType,
    val details: String? = null
) {
    val startDecimal: Float get() = startTime.hour + (startTime.minute / 60f)
    val endDecimal: Float get() = endTime.hour + (endTime.minute / 60f)
}
