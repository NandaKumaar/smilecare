package com.class1c.smilecare.features.appointments.findnextavailable.presentation

import com.class1c.smilecare.domain.model.OpenSlot
import com.class1c.smilecare.domain.model.Service
import com.class1c.smilecare.domain.model.user.Dentist

data class FindNextAvailableUIState(
    val services: List<Service> = emptyList(),
    val dentists: List<Dentist> = emptyList(),
    val selectedServiceId: String = "",
    val selectedDentistId: String = "", // empty = any available dentist

    val results: List<OpenSlot> = emptyList(), // first one is the earliest
    val hasSearched: Boolean = false,

    val isLoading: Boolean = false,
    val isSearching: Boolean = false,
    val isBooking: Boolean = false,
    val bookedAppointmentId: String? = null,
    val errorMessage: String? = null,

    // errors:
    val invalidService: String? = null,
)
