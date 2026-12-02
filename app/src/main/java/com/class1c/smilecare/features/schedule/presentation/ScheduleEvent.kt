package com.class1c.smilecare.features.schedule.presentation

sealed interface ScheduleEvent {
    data class SelectDate(val date: String) : ScheduleEvent
    data object Refresh : ScheduleEvent
}
