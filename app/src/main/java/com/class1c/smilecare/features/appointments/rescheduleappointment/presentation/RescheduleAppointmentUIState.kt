package com.class1c.smilecare.features.appointments.rescheduleappointment.presentation

import com.class1c.smilecare.domain.model.Appointment
import com.class1c.smilecare.domain.model.ClinicSchedule
import com.class1c.smilecare.domain.model.user.Dentist
import java.time.LocalDateTime

data class RescheduleAppointmentUIState(
    val appointment: Appointment? = null,
    val canChangeDentist: Boolean = false, // only the nurse can move the appointment to another dentist
    val dentists: List<Dentist> = emptyList(),

    val selectedDentistId: String = "",
    val selectedDate: String = "",
    val selectedTime: String = "",
    val bookedSlots: List<Appointment> = emptyList(),

    val isLoading: Boolean = false,
    val isLoadingSlots: Boolean = false,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val errorMessage: String? = null,

    // errors:
    val invalidTime: String? = null,
)

// the appointment is ignored in the check so it does not clash with its own current slot
fun RescheduleAppointmentUIState.isTimeAvailable(time: String): Boolean {
    val current = appointment ?: return false
    if (selectedDate.isBlank()) return false
    return ClinicSchedule.isSlotAvailable(
        booked = bookedSlots,
        dentistIds = listOf(selectedDentistId),
        patientId = current.patientID,
        date = selectedDate,
        startTime = time,
        now = LocalDateTime.now(),
        ignoreAppointmentId = current.appointmentID,
    )
}
