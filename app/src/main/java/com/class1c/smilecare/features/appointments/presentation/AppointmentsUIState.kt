package com.class1c.smilecare.features.appointments.presentation

import com.class1c.smilecare.domain.model.Appointment

data class AppointmentsUIState(
    val appointments: List<Appointment> = emptyList(),
    val selectedTab: Int = 0, // 0 upcoming, 1 past, 2 cancelled
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)
