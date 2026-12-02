package com.class1c.smilecare.features.schedule.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.class1c.smilecare.di.UserSession
import com.class1c.smilecare.domain.model.user.Dentist
import com.class1c.smilecare.domain.repository.AppointmentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ScheduleViewModel @Inject constructor(
    private val appointmentRepository: AppointmentRepository,
    private val userSession: UserSession,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScheduleUIState())

    val uiState: StateFlow<ScheduleUIState> = _uiState.asStateFlow()

    fun onEvent(event: ScheduleEvent) = when (event) {
        is ScheduleEvent.SelectDate -> _uiState.update { it.copy(selectedDate = event.date) }
        ScheduleEvent.Refresh -> refresh()
    }

    /** Loads the logged in dentist's appointments. Called every time the screen is shown. */
    fun refresh() {
        val user = userSession.currentUser.value
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                // dentist sees his own schedule, anyone else (nurse) sees the whole clinic
                if (user is Dentist) {
                    appointmentRepository.listAppointmentsForDentist(user.id)
                } else {
                    appointmentRepository.listAppointments()
                }
            }.onSuccess { list ->
                _uiState.update { it.copy(appointments = list, isLoading = false) }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = error.message ?: "Could not load your schedule.")
                }
            }
        }
    }
}
