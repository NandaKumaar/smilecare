package com.class1c.smilecare.features.appointments.cancelappointment.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.class1c.smilecare.domain.model.AppointmentStatus
import com.class1c.smilecare.domain.model.ClinicSchedule
import com.class1c.smilecare.domain.repository.AppointmentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import javax.inject.Inject

@HiltViewModel
class CancelAppointmentViewModel @Inject constructor(
    private val appointmentRepository: AppointmentRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CancelAppointmentUIState())

    val uiState: StateFlow<CancelAppointmentUIState> = _uiState.asStateFlow()

    fun onEvent(event: CancelAppointmentEvent) = when (event) {
        is CancelAppointmentEvent.Load -> load(event.appointmentId)
        CancelAppointmentEvent.ConfirmCancel -> cancel()
    }

    private fun load(appointmentId: String) {
        if (appointmentId.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching { appointmentRepository.getAppointmentById(appointmentId) }
                .onSuccess { appointment ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            appointment = appointment,
                            errorMessage = if (appointment == null) "This appointment no longer exists." else null,
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = error.message ?: "Could not load this appointment.")
                    }
                }
        }
    }

    private fun cancel() {
        val appointment = _uiState.value.appointment ?: return
        if (_uiState.value.isCancelling) return

        // can only cancel a scheduled appointment that has not started yet
        if (appointment.status != AppointmentStatus.SCHEDULED) {
            _uiState.update { it.copy(errorMessage = "Only scheduled appointments can be cancelled.") }
            return
        }
        if (ClinicSchedule.hasStarted(appointment.date, appointment.startTime, LocalDateTime.now())) {
            _uiState.update { it.copy(errorMessage = "This appointment has already started and cannot be cancelled.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isCancelling = true, errorMessage = null) }
            runCatching { appointmentRepository.cancelAppointment(appointment.appointmentID) }
                .onSuccess {
                    _uiState.update { it.copy(isCancelling = false, isCancelled = true) }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(isCancelling = false, errorMessage = error.message ?: "Could not cancel this appointment.")
                    }
                }
        }
    }
}
