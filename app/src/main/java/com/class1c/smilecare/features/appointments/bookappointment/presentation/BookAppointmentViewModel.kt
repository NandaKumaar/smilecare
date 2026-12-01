package com.class1c.smilecare.features.appointments.bookappointment.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.class1c.smilecare.di.UserSession
import com.class1c.smilecare.domain.model.Appointment
import com.class1c.smilecare.domain.model.AppointmentStatus
import com.class1c.smilecare.domain.model.ClinicSchedule
import com.class1c.smilecare.domain.model.user.Dentist
import com.class1c.smilecare.domain.model.user.Nurse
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
class BookAppointmentViewModel @Inject constructor(
    private val appointmentRepository: AppointmentRepository,
    private val serviceRepository: ServiceRepository,
    private val userRepository: UserRepository,
    private val userSession: UserSession,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BookAppointmentUIState())

    val uiState: StateFlow<BookAppointmentUIState> = _uiState.asStateFlow()

    init {
        val user = userSession.currentUser.value
        // a patient always books for himself, the nurse has to pick a patient
        _uiState.update {
            it.copy(
                isNurse = user is Nurse,
                selectedPatientId = if (user is Patient) user.id else "",
            )
        }
        loadChoices()
    }

    fun onEvent(event: BookAppointmentEvent) = when (event) {
        is BookAppointmentEvent.SelectPatient -> _uiState.update {
            it.copy(selectedPatientId = event.patientId, invalidPatient = null, errorMessage = null)
        }

        is BookAppointmentEvent.SelectService -> _uiState.update {
            it.copy(selectedServiceId = event.serviceId, invalidService = null, errorMessage = null)
        }

        // changing the dentist changes which slots are free, so the time is cleared
        is BookAppointmentEvent.SelectDentist -> _uiState.update {
            it.copy(selectedDentistId = event.dentistId, selectedTime = "", errorMessage = null)
        }

        is BookAppointmentEvent.UpdateReason -> _uiState.update {
            it.copy(reason = event.reason, invalidReason = null)
        }

        is BookAppointmentEvent.SelectDate -> selectDate(event.date)

        is BookAppointmentEvent.SelectTime -> _uiState.update {
            it.copy(selectedTime = event.time, invalidTime = null, errorMessage = null)
        }

        BookAppointmentEvent.NextStep -> nextStep()

        BookAppointmentEvent.PreviousStep -> _uiState.update {
            it.copy(step = (it.step - 1).coerceAtLeast(1), errorMessage = null)
        }

        BookAppointmentEvent.ConfirmBooking -> confirmBooking()
    }

    private fun loadChoices() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                // only services that are still offered can be booked
                val services = serviceRepository.listServices().filter { it.isActive }
                val dentists = userRepository.listUsers(1).filterIsInstance<Dentist>()
                val patients = if (_uiState.value.isNurse) {
                    userRepository.listUsers(0).filterIsInstance<Patient>()
                } else {
                    emptyList()
                }
                Triple(services, dentists, patients)
            }.onSuccess { (services, dentists, patients) ->
                _uiState.update {
                    it.copy(isLoading = false, services = services, dentists = dentists, patients = patients)
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "Could not load services and dentists.",
                    )
                }
            }
        }
    }

    private fun selectDate(date: String) {
        _uiState.update {
            it.copy(selectedDate = date, selectedTime = "", invalidDate = null, errorMessage = null)
        }
        loadBookedSlots(date)
    }

    private fun loadBookedSlots(date: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingSlots = true) }
            runCatching { appointmentRepository.listBookedSlots(date, date) }
                .onSuccess { booked ->
                    _uiState.update { it.copy(bookedSlots = booked, isLoadingSlots = false) }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingSlots = false,
                            errorMessage = error.message ?: "Could not check the available times.",
                        )
                    }
                }
        }
    }

    private fun nextStep() {
        val state = _uiState.value
        when (state.step) {
            1 -> {
                val patientError = if (state.isNurse) validatePatient(state.selectedPatientId) else null
                val serviceError = validateService(state.selectedServiceId)
                val reasonError = validateReason(state.reason)

                if (patientError != null || serviceError != null || reasonError != null) {
                    _uiState.update {
                        it.copy(invalidPatient = patientError, invalidService = serviceError, invalidReason = reasonError)
                    }
                    return
                }

                _uiState.update { it.copy(step = 2) }
                if (state.selectedDate.isBlank()) {
                    // start on the first day that can be booked so the slots show straight away
                    selectDate(ClinicSchedule.bookableDates(LocalDate.now()).first().toString())
                } else {
                    loadBookedSlots(state.selectedDate)
                }
            }

            2 -> {
                val dateError = if (state.selectedDate.isBlank()) "Please select a date." else null
                val timeError = validateTime(state)

                if (dateError != null || timeError != null) {
                    _uiState.update { it.copy(invalidDate = dateError, invalidTime = timeError) }
                    return
                }
                _uiState.update { it.copy(step = 3) }
            }
        }
    }

    private fun confirmBooking() {
        val state = _uiState.value
        if (state.isSaving) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            runCatching {
                // check again with fresh data, someone else might have booked the same slot a moment ago
                val booked = appointmentRepository.listBookedSlots(state.selectedDate, state.selectedDate)
                val available = ClinicSchedule.isSlotAvailable(
                    booked = booked,
                    dentistIds = state.dentistChoices,
                    patientId = state.selectedPatientId,
                    date = state.selectedDate,
                    startTime = state.selectedTime,
                    now = LocalDateTime.now(),
                )
                val dentistId = ClinicSchedule.findFreeDentist(
                    booked, state.dentistChoices, state.selectedDate, state.selectedTime
                )
                if (!available || dentistId == null) return@runCatching null

                appointmentRepository.bookAppointment(
                    Appointment(
                        appointmentID = "", // generated by the repository
                        patientID = state.selectedPatientId,
                        dentistID = dentistId,
                        date = state.selectedDate,
                        startTime = state.selectedTime,
                        endTime = null,
                        reason = state.reason.trim(),
                        status = AppointmentStatus.SCHEDULED,
                    ),
                    serviceId = state.selectedServiceId,
                )
            }.onSuccess { newId ->
                if (newId == null) {
                    slotTaken(state.selectedDate)
                } else {
                    _uiState.update { it.copy(isSaving = false, bookedAppointmentId = newId) }
                }
            }.onFailure { error ->
                // the unique index in supabase also blocks double booking
                if (error.message?.contains("duplicate key") == true) {
                    slotTaken(state.selectedDate)
                } else {
                    _uiState.update {
                        it.copy(isSaving = false, errorMessage = error.message ?: "Could not book this appointment.")
                    }
                }
            }
        }
    }

    // send the user back to the time step with the latest free slots
    private fun slotTaken(date: String) {
        _uiState.update {
            it.copy(
                isSaving = false,
                step = 2,
                selectedTime = "",
                errorMessage = "Sorry, this slot was just taken. Please choose another time.",
            )
        }
        loadBookedSlots(date)
    }

    private fun validatePatient(patientId: String): String? {
        if (patientId.isBlank()) return "Please choose a patient."
        return null
    }

    private fun validateService(serviceId: String): String? {
        if (serviceId.isBlank()) return "Please choose a service."
        return null
    }

    private fun validateReason(reason: String): String? {
        if (reason.trim().length > 200) return "Reason cannot be longer than 200 characters."
        return null
    }

    private fun validateTime(state: BookAppointmentUIState): String? {
        if (state.selectedTime.isBlank()) return "Please select a time."
        if (!state.isTimeAvailable(state.selectedTime)) return "This time is not available. Please pick another one."
        return null
    }
}

// dentists to check for a slot: every dentist for "any", otherwise only the chosen one
val BookAppointmentUIState.dentistChoices: List<String>
    get() = if (selectedDentistId == ANY_DENTIST) dentists.map { it.id } else listOf(selectedDentistId)

fun BookAppointmentUIState.isTimeAvailable(time: String): Boolean {
    if (selectedDate.isBlank()) return false
    return ClinicSchedule.isSlotAvailable(
        booked = bookedSlots,
        dentistIds = dentistChoices,
        patientId = selectedPatientId,
        date = selectedDate,
        startTime = time,
        now = LocalDateTime.now(),
    )
}
