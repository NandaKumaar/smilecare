package com.class1c.smilecare.features.appointments.completeappointment.presentation

sealed interface CompleteAppointmentEvent {
    data class Load(val appointmentId: String) : CompleteAppointmentEvent
    data class ToggleService(val serviceId: String) : CompleteAppointmentEvent
    data class UpdateNotes(val notes: String) : CompleteAppointmentEvent
    data object ConfirmComplete : CompleteAppointmentEvent
}
