package com.class1c.smilecare.features.appointments.reminders.presentation

import android.content.Context
import androidx.core.content.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.class1c.smilecare.di.UserSession
import com.class1c.smilecare.domain.model.AppointmentStatus
import com.class1c.smilecare.domain.model.user.Patient
import com.class1c.smilecare.domain.repository.AppointmentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Reminder settings. For now the choices are only saved on the phone (SharedPreferences),
 * no real notification is sent yet.
 */
@HiltViewModel
class RemindersViewModel @Inject constructor(
    @ApplicationContext context: Context,
    private val appointmentRepository: AppointmentRepository,
    private val userSession: UserSession,
) : ViewModel() {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(
        RemindersUIState(
            remindersEnabled = prefs.getBoolean(KEY_ENABLED, true),
            leadTime = prefs.getString(KEY_LEAD_TIME, null) ?: LEAD_TIME_OPTIONS.first(),
        )
    )

    val uiState: StateFlow<RemindersUIState> = _uiState.asStateFlow()

    init {
        loadNextAppointment()
    }

    fun onEvent(event: RemindersEvent) = when (event) {
        is RemindersEvent.ToggleReminders -> {
            prefs.edit { putBoolean(KEY_ENABLED, event.enabled) }
            _uiState.update { it.copy(remindersEnabled = event.enabled) }
        }

        is RemindersEvent.SelectLeadTime -> {
            prefs.edit { putString(KEY_LEAD_TIME, event.leadTime) }
            _uiState.update { it.copy(leadTime = event.leadTime) }
        }
    }

    private fun loadNextAppointment() {
        val patient = userSession.currentUser.value as? Patient ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            // the list is already sorted by date and time, so the first scheduled one is the next visit
            val next = runCatching { appointmentRepository.listAppointmentsForPatient(patient.id) }
                .getOrDefault(emptyList())
                .firstOrNull { it.status == AppointmentStatus.SCHEDULED }
            _uiState.update { it.copy(isLoading = false, nextAppointment = next) }
        }
    }

    private companion object {
        const val PREFS_NAME = "reminder_settings"
        const val KEY_ENABLED = "reminders_enabled"
        const val KEY_LEAD_TIME = "lead_time"
    }
}
