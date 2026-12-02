package com.class1c.smilecare.features.schedule.presentation

import com.class1c.smilecare.domain.model.Appointment
import java.time.LocalDate

data class ScheduleUIState(
    val appointments: List<Appointment> = emptyList(),
    val selectedDate: String = LocalDate.now().toString(), // yyyy-MM-dd
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)
