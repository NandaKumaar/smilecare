package com.class1c.smilecare.features.appointments.cancelappointment.presentation

import com.class1c.smilecare.domain.model.Appointment

data class CancelAppointmentUIState(
    val appointment: Appointment? = null,
    val isLoading: Boolean = false,
    val isCancelling: Boolean = false,
    val isCancelled: Boolean = false,
    val errorMessage: String? = null,
)
