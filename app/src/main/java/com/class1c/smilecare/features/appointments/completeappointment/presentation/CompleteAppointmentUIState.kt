package com.class1c.smilecare.features.appointments.completeappointment.presentation

import com.class1c.smilecare.domain.model.Appointment
import com.class1c.smilecare.domain.model.Service

data class CompleteAppointmentUIState(
    val appointment: Appointment? = null,
    val services: List<Service> = emptyList(), // whole catalogue so the dentist can pick what was done
    val selectedServiceIds: Set<String> = emptySet(),
    val clinicalNotes: String = "",

    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isComplete: Boolean = false,
    val errorMessage: String? = null,

    // errors:
    val invalidServices: String? = null,
    val invalidNotes: String? = null,
)
