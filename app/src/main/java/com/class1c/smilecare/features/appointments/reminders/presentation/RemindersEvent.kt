package com.class1c.smilecare.features.appointments.reminders.presentation

sealed interface RemindersEvent {
    data class ToggleReminders(val enabled: Boolean) : RemindersEvent
    data class SelectLeadTime(val leadTime: String) : RemindersEvent
}
