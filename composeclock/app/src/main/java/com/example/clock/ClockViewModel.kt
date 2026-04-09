package com.example.clock

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import kotlin.random.Random

data class ClockUiState(
    val isDarkTheme: Boolean = false,
    val isDetailsOpen: Boolean = false,
    val isCalendarOpen: Boolean = false,
    val isCreatingEvent: Boolean = false,
    val selectedEvent: ScheduleEvent? = null,
    val currentTime: LocalTime = LocalTime.now(),
    val todaySchedule: List<ScheduleEvent> = emptyList()
)

class ClockViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(ClockUiState())
    val uiState: StateFlow<ClockUiState> = _uiState.asStateFlow()

    init {
        val initialSchedule = generateScheduleForDate(LocalDate.now())
        _uiState.update { it.copy(todaySchedule = initialSchedule) }
        
        viewModelScope.launch {
            while (true) {
                _uiState.update { it.copy(currentTime = LocalTime.now()) }
                delay(1000)
            }
        }
    }

    /**
     * Generates a deterministically random schedule for a given date to populate the calendar minimap.
     * Reverts to a hardcoded base schedule for the current physical day.
     */
    @RequiresApi(Build.VERSION_CODES.O)
    fun generateScheduleForDate(date: LocalDate): List<ScheduleEvent> {
        val seed = date.toEpochDay()
        val random = Random(seed)
        val baseEvents = listOf(
            ScheduleEvent(
                name = "Morning Coffee",
                startTime = LocalTime.of(8, 10),
                endTime = LocalTime.of(9, 0),
                type = EventType.REST,
                details = "Reviewing overnight emails."
            ),
            ScheduleEvent(
                name = "Deep Work Block",
                startTime = LocalTime.of(9, 0),
                endTime = LocalTime.of(10, 50),
                type = EventType.FOCUS,
                details = "No-distraction coding session."
            ),
            ScheduleEvent(
                name = "Team Sync",
                startTime = LocalTime.of(13, 10),
                endTime = LocalTime.of(14, 30),
                type = EventType.COLLABORATION,
                details = "Weekly standup with the design leads."
            ),
            ScheduleEvent(
                name = "Project Review",
                startTime = LocalTime.of(15, 30),
                endTime = LocalTime.of(16, 30),
                type = EventType.COLLABORATION,
                details = "Final sign-off on the Q3 roadmap."
            ),
            ScheduleEvent(
                name = "Focused Polish",
                startTime = LocalTime.of(17, 0),
                endTime = LocalTime.of(18, 30),
                type = EventType.FOCUS,
                details = "Nailing those precise animation curves."
            ),
            ScheduleEvent(
                name = "Evening Wind Down",
                startTime = LocalTime.of(20, 0),
                endTime = LocalTime.of(21, 0),
                type = EventType.REST,
                details = "Reading design articles and disconnecting."
            )
        )
        if (date == LocalDate.now()) return baseEvents
        val numEvents = random.nextInt(1, 5)
        return baseEvents.shuffled(random).take(numEvents).sortedBy { it.startTime }
    }

    fun toggleTheme() {
        _uiState.update { it.copy(isDarkTheme = !it.isDarkTheme) }
    }

    fun toggleDetails() {
        _uiState.update { 
            val nextDetailsOpen = !it.isDetailsOpen
            it.copy(
                isDetailsOpen = nextDetailsOpen,
                selectedEvent = if (!nextDetailsOpen) null else it.selectedEvent,
                isCreatingEvent = if (!nextDetailsOpen) false else it.isCreatingEvent
            )
        }
    }

    fun toggleCalendar() {
        _uiState.update { 
            val nextCalendarOpen = !it.isCalendarOpen
            it.copy(
                isCalendarOpen = nextCalendarOpen,
                isDetailsOpen = if (nextCalendarOpen) false else it.isDetailsOpen,
                isCreatingEvent = if (nextCalendarOpen) false else it.isCreatingEvent
            )
        }
    }

    fun updateCreatingEvent(creating: Boolean) {
        _uiState.update { it.copy(isCreatingEvent = creating) }
    }

    fun selectEvent(event: ScheduleEvent?) {
        _uiState.update { 
            it.copy(selectedEvent = if (it.selectedEvent == event) null else event)
        }
    }

    fun addEvent(event: ScheduleEvent) {
        _uiState.update { 
            it.copy(
                todaySchedule = it.todaySchedule + event,
                isCreatingEvent = false
            )
        }
    }
}
