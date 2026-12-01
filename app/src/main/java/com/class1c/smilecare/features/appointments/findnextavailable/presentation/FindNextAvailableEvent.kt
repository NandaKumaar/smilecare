package com.class1c.smilecare.features.appointments.findnextavailable.presentation

import com.class1c.smilecare.domain.model.OpenSlot

sealed interface FindNextAvailableEvent {
    data class SelectService(val serviceId: String) : FindNextAvailableEvent
    data class SelectDentist(val dentistId: String) : FindNextAvailableEvent
    data object FindSlots : FindNextAvailableEvent
    data class BookSlot(val slot: OpenSlot) : FindNextAvailableEvent
}
