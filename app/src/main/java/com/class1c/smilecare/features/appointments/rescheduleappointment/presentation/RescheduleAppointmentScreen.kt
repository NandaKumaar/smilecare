package com.class1c.smilecare.features.appointments.rescheduleappointment.presentation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.font.FontWeight
import com.class1c.smilecare.domain.model.AppointmentStatus
import com.class1c.smilecare.domain.model.ClinicSchedule
import com.class1c.smilecare.features.appointments.components.DateChips
import com.class1c.smilecare.features.appointments.components.LoadingRow
import com.class1c.smilecare.features.appointments.components.SimpleDropdown
import com.class1c.smilecare.features.appointments.components.SlotGrid
import com.class1c.smilecare.features.appointments.components.formatDate
import com.class1c.smilecare.features.appointments.components.formatTime
import com.class1c.smilecare.features.appointments.components.ClinicHoursNote
import com.class1c.smilecare.ui.components.NoticeCard
import com.class1c.smilecare.ui.components.PrimaryButton
import com.class1c.smilecare.ui.components.SectionTitle
import com.class1c.smilecare.ui.components.SmileScreen
import com.class1c.smilecare.ui.components.StatusTone
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Reschedule (patient) and edit (nurse) form. The current booking is shown first, then
 * the same one-hour slot grid used by booking. [onSaved] fires after the new time is saved.
 */
@Composable
fun RescheduleAppointmentScreen(
    appointmentId: String,
    state: RescheduleAppointmentUIState,
    onEvent: (RescheduleAppointmentEvent) -> Unit,
    onBackClick: () -> Unit = {},
    onSaved: () -> Unit = {},
) {
    LaunchedEffect(appointmentId) {
        onEvent(RescheduleAppointmentEvent.Load(appointmentId))
    }
    LaunchedEffect(state.isSaved) {
        if (state.isSaved) onSaved()
    }

    SmileScreen(
        title = if (state.canChangeDentist) "Edit appointment" else "Reschedule",
        onBackClick = onBackClick,
    ) {
        val appointment = state.appointment

        if (state.isLoading) {
            LoadingRow(text = "Loading appointment...")
            return@SmileScreen
        }
        if (appointment == null) {
            NoticeCard(
                text = state.errorMessage ?: "This appointment could not be found.",
                title = "Could not load this appointment",
                tone = StatusTone.DANGER,
            )
            return@SmileScreen
        }

        Text(
            text = "A new time. The same care.",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
        )
        NoticeCard(
            text = "${formatDate(appointment.date)} · ${formatTime(appointment.startTime)} · ${appointment.dentistName}",
            title = "Current appointment",
            icon = Icons.Filled.CalendarMonth,
        )

        val locked = appointment.status != AppointmentStatus.SCHEDULED ||
            ClinicSchedule.hasStarted(appointment.date, appointment.startTime, LocalDateTime.now())
        if (locked) {
            NoticeCard(
                text = "Only upcoming appointments can be changed.",
                tone = StatusTone.WARNING,
            )
            return@SmileScreen
        }

        ClinicHoursNote()

        if (state.errorMessage != null) {
            NoticeCard(
                text = state.errorMessage,
                title = "We couldn't save the new time",
                tone = StatusTone.DANGER,
            )
        }

        if (state.canChangeDentist) {
            SectionTitle(title = "Dentist")
            SimpleDropdown(
                label = "Dentist *",
                placeholder = "Select a dentist",
                options = state.dentists.map { it.id to it.name },
                selectedId = state.selectedDentistId,
                onSelect = { onEvent(RescheduleAppointmentEvent.SelectDentist(it)) },
            )
        }

        SectionTitle(title = "Select a new date *")
        DateChips(
            dates = ClinicSchedule.bookableDates(LocalDate.now()),
            selectedDate = state.selectedDate,
            onSelect = { onEvent(RescheduleAppointmentEvent.SelectDate(it)) },
        )

        SectionTitle(title = "Available times *")
        if (state.isLoadingSlots) {
            LoadingRow(text = "Checking available times...")
        } else {
            SlotGrid(
                slots = ClinicSchedule.SLOTS,
                selectedTime = state.selectedTime,
                isAvailable = { state.isTimeAvailable(it) },
                onSelect = { onEvent(RescheduleAppointmentEvent.SelectTime(it)) },
            )
        }
        if (state.invalidTime != null) {
            Text(
                text = state.invalidTime,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        PrimaryButton(
            text = when {
                state.isSaving -> "Saving..."
                state.canChangeDentist -> "Save changes"
                else -> "Confirm new time"
            },
            enabled = !state.isSaving,
            onClick = { onEvent(RescheduleAppointmentEvent.SaveChanges) },
        )
    }
}
