package com.class1c.smilecare.features.appointments.appointmentdetail.presentation

sealed interface AppointmentDetailEvent {
    data class Load(val appointmentId: String) : AppointmentDetailEvent
}
