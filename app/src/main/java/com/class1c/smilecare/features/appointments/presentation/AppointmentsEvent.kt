package com.class1c.smilecare.features.appointments.presentation

sealed interface AppointmentsEvent {
    data class SwitchTab(val index: Int) : AppointmentsEvent
    data object Refresh : AppointmentsEvent
}
