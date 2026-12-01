package com.class1c.smilecare.features.appointments.findnextavailable.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.class1c.smilecare.di.UserSession
import com.class1c.smilecare.domain.model.Appointment
import com.class1c.smilecare.domain.model.AppointmentStatus
import com.class1c.smilecare.domain.model.ClinicSchedule
import com.class1c.smilecare.domain.model.OpenSlot
import com.class1c.smilecare.domain.model.user.Dentist
import com.class1c.smilecare.domain.model.user.Patient
import com.class1c.smilecare.domain.repository.AppointmentRepository
import com.class1c.smilecare.domain.repository.ServiceRepository
import com.class1c.smilecare.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

@HiltViewModel
class FindNextAvailableViewModel @Inject constructor(
    private val appointmentRepository: AppointmentRepository,
    private val serviceRepository: ServiceRepository,
    private val userRepository: UserRepository,
    private val userSession: UserSession,
) : ViewModel() {

    private val _uiState = MutableStateFlow(FindNextAvailableUIState())

    val uiState: StateFlow<FindNextAvailableUIState> = _uiState.asStateFlow()

    init {
        loadChoices()
    }

    fun onEvent(event: FindNextAvailableEvent) = when (event) {
        is FindNextAvailableEvent.SelectService -> _uiState.update {
            it.copy(selectedServiceId = event.serviceId, invalidService = null)
        }

        // different dentist = different free slots, so clear the old results
        is FindNextAvailableEvent.SelectDentist -> _uiState.update {
            it.copy(selectedDentistId = event.dentistId, results = emptyList(), hasSearched = false)
        }

        FindNextAvailableEvent.FindSlots -> findSlots()
        is FindNextAvailableEvent.BookSlot -> bookSlot(event.slot)
    }

    private fun loadChoices() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                val services = serviceRepository.listServices().filter { it.isActive }
                val dentists = userRepository.listUsers(1).filterIsInstance<Dentist>()
                services to dentists
            }.onSuccess { (services, dentists) ->
                _uiState.update { it.copy(isLoading = false, services = services, dentists = dentists) }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = error.message ?: "Could not load services and dentists.")
                }
            }
        }
    }

    private fun dentistChoices(state: FindNextAvailableUIState): List<String> {
        return if (state.selectedDentistId.isBlank()) state.dentists.map { it.id } else listOf(state.selectedDentistId)
    }

    private fun findSlots() {
        val state = _uiState.value
        if (state.selectedServiceId.isBlank()) {
            _uiState.update { it.copy(invalidService = "Please choose a service.") }
            return
        }
        val patientId = (userSession.currentUser.value as? Patient)?.id ?: ""

        viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true, errorMessage = null) }
            runCatching {
                // everything booked in the next 14 days, then look for gaps
                val today = LocalDate.now()
                val booked = appointmentRepository.listBookedSlots(
                    today.toString(),
                    today.plusDays(ClinicSchedule.DAYS_AHEAD.toLong()).toString(),
                )
                ClinicSchedule.findOpenSlots(booked, dentistChoices(state), patientId, LocalDateTime.now(), limit = 4)
            }.onSuccess { slots ->
                _uiState.update { it.copy(isSearching = false, hasSearched = true, results = slots) }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(isSearching = false, errorMessage = error.message ?: "Could not search for free slots.")
                }
            }
        }
    }

    private fun bookSlot(slot: OpenSlot) {
        val state = _uiState.value
        val patient = userSession.currentUser.value as? Patient
        if (patient == null) {
            _uiState.update { it.copy(errorMessage = "Only patients can book from this screen.") }
            return
        }
        if (state.isBooking) return

        viewModelScope.launch {
            _uiState.update { it.copy(isBooking = true, errorMessage = null) }
            runCatching {
                // make sure the slot is still free before saving
                val booked = appointmentRepository.listBookedSlots(slot.date, slot.date)
                val stillFree = ClinicSchedule.isSlotAvailable(
                    booked, listOf(slot.dentistId), patient.id, slot.date, slot.startTime, LocalDateTime.now()
                )
                if (!stillFree) return@runCatching null

                appointmentRepository.bookAppointment(
                    Appointment(
                        appointmentID = "",
                        patientID = patient.id,
                        dentistID = slot.dentistId,
                        date = slot.date,
                        startTime = slot.startTime,
                        endTime = null,
                        reason = "",
                        status = AppointmentStatus.SCHEDULED,
                    ),
                    serviceId = state.selectedServiceId,
                )
            }.onSuccess { newId ->
                if (newId == null) {
                    // remove the slot that got taken from the results
                    _uiState.update {
                        it.copy(
                            isBooking = false,
                            results = it.results - slot,
                            errorMessage = "Sorry, this slot was just taken. Please pick another one or search again.",
                        )
                    }
                } else {
                    _uiState.update { it.copy(isBooking = false, bookedAppointmentId = newId) }
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(isBooking = false, errorMessage = error.message ?: "Could not book this slot.")
                }
            }
        }
    }
}
