package com.class1c.smilecare.features.appointments.reminders.presentation

import com.class1c.smilecare.domain.model.Appointment
import com.class1c.smilecare.features.appointments.components.formatDate
import com.class1c.smilecare.features.appointments.components.formatTime
import com.class1c.smilecare.features.appointments.components.serviceNames

val LEAD_TIME_OPTIONS: List<String> = listOf(
    "1 day before",
    "3 hours before",
    "1 hour before",
)

data class RemindersUIState(
    val remindersEnabled: Boolean = true,
    val leadTime: String = LEAD_TIME_OPTIONS.first(),
    val nextAppointment: Appointment? = null, // the patient's next scheduled visit, used for the preview
    val isLoading: Boolean = false,
)

// text shown in the notification preview
fun RemindersUIState.previewMessage(): String {
    val appointment = nextAppointment ?: return "Reminder: you have an appointment coming up at SmileCare."
    val time = formatTime(appointment.startTime)
    val whenText = when (leadTime) {
        "3 hours before" -> "in 3 hours, at $time"
        "1 hour before" -> "in 1 hour, at $time"
        else -> "tomorrow at $time"
    }
    return "Reminder: ${serviceNames(appointment)} $whenText with ${appointment.dentistName} " +
        "(${formatDate(appointment.date)})"
}
