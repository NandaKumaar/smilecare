package com.class1c.smilecare.features.appointments.rescheduleappointment.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.class1c.smilecare.di.UserSession
import com.class1c.smilecare.domain.model.AppointmentStatus
import com.class1c.smilecare.domain.model.ClinicSchedule
import com.class1c.smilecare.domain.model.user.Dentist
import com.class1c.smilecare.domain.model.user.Nurse
import com.class1c.smilecare.domain.repository.AppointmentRepository
import com.class1c.smilecare.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import javax.inject.Inject

@HiltViewModel
class RescheduleAppointmentViewModel @Inject constructor(
    private val appointmentRepository: AppointmentRepository,
    private val userRepository: UserRepository,
    private val userSession: UserSession,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RescheduleAppointmentUIState())

    val uiState: StateFlow<RescheduleAppointmentUIState> = _uiState.asStateFlow()

    fun onEvent(event: RescheduleAppointmentEvent) = when (event) {
        is RescheduleAppointmentEvent.Load -> load(event.appointmentId)

        is RescheduleAppointmentEvent.SelectDentist -> _uiState.update {
            it.copy(selectedDentistId = event.dentistId, selectedTime = "", invalidTime = null, errorMessage = null)
        }

        is RescheduleAppointmentEvent.SelectDate -> selectDate(event.date)

        is RescheduleAppointmentEvent.SelectTime -> _uiState.update {
            it.copy(selectedTime = event.time, invalidTime = null, errorMessage = null)
        }

        RescheduleAppointmentEvent.SaveChanges -> saveChanges()
    }

    private fun load(appointmentId: String) {
        // only load once, otherwise coming back to the screen would reset what the user picked
        if (appointmentId.isBlank() || _uiState.value.appointment != null) return
        val isNurse = userSession.currentUser.value is Nurse

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, canChangeDentist = isNurse) }
            runCatching {
                val appointment = appointmentRepository.getAppointmentById(appointmentId)
                val dentists = if (isNurse) userRepository.listUsers(1).filterIsInstance<Dentist>() else emptyList()
                appointment to dentists
            }.onSuccess { (appointment, dentists) ->
                when {
                    appointment == null -> _uiState.update {
                        it.copy(isLoading = false, errorMessage = "This appointment no longer exists.")
                    }

                    appointment.status != AppointmentStatus.SCHEDULED ||
                        ClinicSchedule.hasStarted(appointment.date, appointment.startTime, LocalDateTime.now()) -> {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                appointment = appointment,
                                errorMessage = "Only upcoming appointments can be changed.",
                            )
                        }
                    }

                    else -> {
                        // start with the current booking selected
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                appointment = appointment,
                                dentists = dentists,
                                selectedDentistId = appointment.dentistID,
                                selectedDate = appointment.date,
                                selectedTime = appointment.startTime,
                            )
                        }
                        loadBookedSlots(appointment.date)
                    }
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = error.message ?: "Could not load this appointment.")
                }
            }
        }
    }

    private fun selectDate(date: String) {
        _uiState.update {
            it.copy(selectedDate = date, selectedTime = "", invalidTime = null, errorMessage = null)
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
                        it.copy(isLoadingSlots = false, errorMessage = error.message ?: "Could not check the available times.")
                    }
                }
        }
    }

    private fun saveChanges() {
        val state = _uiState.value
        val appointment = state.appointment ?: return
        if (state.isSaving) return

        val timeError = when {
            state.selectedTime.isBlank() -> "Please select a time."
            state.selectedDentistId == appointment.dentistID &&
                state.selectedDate == appointment.date &&
                state.selectedTime == appointment.startTime -> "Pick a different date, time or dentist."
            !state.isTimeAvailable(state.selectedTime) -> "This time is not available. Please pick another one."
            else -> null
        }
        if (timeError != null) {
            _uiState.update { it.copy(invalidTime = timeError) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            runCatching {
                // check again with fresh data before saving
                val booked = appointmentRepository.listBookedSlots(state.selectedDate, state.selectedDate)
                val stillFree = state.copy(bookedSlots = booked).isTimeAvailable(state.selectedTime)
                if (stillFree) {
                    appointmentRepository.rescheduleAppointment(
                        appointmentId = appointment.appointmentID,
                        dentistId = state.selectedDentistId,
                        date = state.selectedDate,
                        startTime = state.selectedTime,
                    )
                }
                stillFree
            }.onSuccess { saved ->
                if (saved) {
                    _uiState.update { it.copy(isSaving = false, isSaved = true) }
                } else {
                    _uiState.update {
                        it.copy(isSaving = false, selectedTime = "", errorMessage = "Sorry, this slot was just taken. Please choose another time.")
                    }
                    loadBookedSlots(state.selectedDate)
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(isSaving = false, errorMessage = error.message ?: "Could not save the new time.")
                }
            }
        }
    }
}
