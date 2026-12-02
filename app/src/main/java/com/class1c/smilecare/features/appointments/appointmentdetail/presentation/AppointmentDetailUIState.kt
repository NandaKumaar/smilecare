package com.class1c.smilecare.features.appointments.appointmentdetail.presentation

import com.class1c.smilecare.domain.model.Appointment
import com.class1c.smilecare.domain.model.user.Patient

data class AppointmentDetailUIState(
    val appointment: Appointment? = null,
    val patient: Patient? = null, // only loaded for the dentist and nurse (allergies etc.)
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)
