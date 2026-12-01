package com.class1c.smilecare.features.appointments.cancelappointment.presentation

sealed interface CancelAppointmentEvent {
    data class Load(val appointmentId: String) : CancelAppointmentEvent
    data object ConfirmCancel : CancelAppointmentEvent
}
