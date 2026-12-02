package com.class1c.smilecare.features.appointments.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.class1c.smilecare.di.UserSession
import com.class1c.smilecare.domain.model.user.Dentist
import com.class1c.smilecare.domain.model.user.Nurse
import com.class1c.smilecare.domain.model.user.Patient
import com.class1c.smilecare.domain.repository.AppointmentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppointmentsViewModel @Inject constructor(
    private val appointmentRepository: AppointmentRepository,
    private val userSession: UserSession,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AppointmentsUIState())

    val uiState: StateFlow<AppointmentsUIState> = _uiState.asStateFlow()

    fun onEvent(event: AppointmentsEvent) = when (event) {
        is AppointmentsEvent.SwitchTab -> _uiState.update { it.copy(selectedTab = event.index) }
        AppointmentsEvent.Refresh -> refresh()
    }

    /** Reloads the list from Supabase. Called every time the screen is shown. */
    fun refresh() {
        val user = userSession.currentUser.value
        if (user == null) {
            _uiState.update { it.copy(errorMessage = "Please log in again to see your appointments.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                // each role only gets the appointments it is allowed to see
                when (user) {
                    is Patient -> appointmentRepository.listAppointmentsForPatient(user.id)
                    is Dentist -> appointmentRepository.listAppointmentsForDentist(user.id)
                    is Nurse -> appointmentRepository.listAppointments()
                }
            }.onSuccess { list ->
                _uiState.update { it.copy(appointments = list, isLoading = false) }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "Could not load appointments.",
                    )
                }
            }
        }
    }
}
