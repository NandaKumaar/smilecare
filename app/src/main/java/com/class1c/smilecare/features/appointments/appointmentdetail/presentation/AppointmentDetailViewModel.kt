package com.class1c.smilecare.features.appointments.appointmentdetail.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.class1c.smilecare.di.UserSession
import com.class1c.smilecare.domain.model.user.Patient
import com.class1c.smilecare.domain.repository.AppointmentRepository
import com.class1c.smilecare.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppointmentDetailViewModel @Inject constructor(
    private val appointmentRepository: AppointmentRepository,
    private val userRepository: UserRepository,
    private val userSession: UserSession,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AppointmentDetailUIState())

    val uiState: StateFlow<AppointmentDetailUIState> = _uiState.asStateFlow()

    fun onEvent(event: AppointmentDetailEvent) = when (event) {
        is AppointmentDetailEvent.Load -> load(event.appointmentId)
    }

    private fun load(appointmentId: String) {
        if (appointmentId.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching { appointmentRepository.getAppointmentById(appointmentId) }
                .onSuccess { appointment ->
                    if (appointment == null) {
                        _uiState.update {
                            it.copy(isLoading = false, errorMessage = "This appointment no longer exists.")
                        }
                        return@onSuccess
                    }
                    _uiState.update { it.copy(isLoading = false, appointment = appointment) }

                    // staff need to see the patient's allergies and medical notes before treatment
                    if (userSession.currentUser.value !is Patient) {
                        val patient = runCatching { userRepository.getUserById(appointment.patientID) }
                            .getOrNull() as? Patient
                        _uiState.update { it.copy(patient = patient) }
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Could not load this appointment.",
                        )
                    }
                }
        }
    }
}
