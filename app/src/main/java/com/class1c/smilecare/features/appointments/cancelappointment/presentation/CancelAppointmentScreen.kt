package com.class1c.smilecare.features.appointments.cancelappointment.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.class1c.smilecare.domain.model.AppointmentStatus
import com.class1c.smilecare.domain.model.ClinicSchedule
import com.class1c.smilecare.features.appointments.components.LoadingRow
import com.class1c.smilecare.features.appointments.components.formatDate
import com.class1c.smilecare.features.appointments.components.formatPrice
import com.class1c.smilecare.features.appointments.components.formatTime
import com.class1c.smilecare.features.appointments.components.serviceNames
import com.class1c.smilecare.features.appointments.components.statusLabel
import com.class1c.smilecare.features.appointments.components.statusTone
import com.class1c.smilecare.features.appointments.components.totalPrice
import com.class1c.smilecare.ui.components.DetailRow
import com.class1c.smilecare.features.appointments.components.ClinicHoursNote
import com.class1c.smilecare.ui.components.NoticeCard
import com.class1c.smilecare.ui.components.SectionTitle
import com.class1c.smilecare.ui.components.SmileAlertDialog
import com.class1c.smilecare.ui.components.SmileCard
import com.class1c.smilecare.ui.components.SmileScreen
import com.class1c.smilecare.ui.components.StatusPill
import com.class1c.smilecare.ui.components.StatusTone
import java.time.LocalDateTime

/**
 * Cancellation screen. Shows the appointment with a confirm dialog on top.
 * Nothing is deleted, the appointment is only marked Cancelled. [onCancelled] fires after that.
 */
@Composable
fun CancelAppointmentScreen(
    appointmentId: String,
    state: CancelAppointmentUIState,
    onEvent: (CancelAppointmentEvent) -> Unit,
    onBackClick: () -> Unit = {},
    onKeepClick: () -> Unit = {},
    onCancelled: () -> Unit = {},
) {
    LaunchedEffect(appointmentId) {
        onEvent(CancelAppointmentEvent.Load(appointmentId))
    }
    LaunchedEffect(state.isCancelled) {
        if (state.isCancelled) onCancelled()
    }

    val appointment = state.appointment

    SmileScreen(
        title = "Cancel appointment",
        onBackClick = onBackClick,
    ) {
        if (state.isLoading) {
            LoadingRow(text = "Loading appointment...")
            return@SmileScreen
        }
        if (state.errorMessage != null) {
            NoticeCard(
                text = state.errorMessage,
                title = "Could not cancel",
                tone = StatusTone.DANGER,
            )
        }
        if (appointment == null) return@SmileScreen

        SmileCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = appointment.appointmentID,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                StatusPill(text = statusLabel(appointment.status), tone = statusTone(appointment.status))
            }
            Text(
                text = serviceNames(appointment),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = appointment.patientName,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SectionTitle(title = "Appointment details")
        SmileCard {
            DetailRow(label = "Dentist", value = appointment.dentistName)
            DetailRow(label = "Date", value = formatDate(appointment.date))
            DetailRow(
                label = "Time",
                value = "${formatTime(appointment.startTime)} – ${formatTime(ClinicSchedule.endTimeOf(appointment.startTime))}",
            )
            DetailRow(label = "Price estimate", value = formatPrice(totalPrice(appointment)))
        }

        NoticeCard(
            text = "Cancelling frees this slot for another patient. Your appointment history stays intact.",
        )
        ClinicHoursNote()
    }

    // only ask when it can really be cancelled
    val canCancel = appointment != null &&
        appointment.status == AppointmentStatus.SCHEDULED &&
        !ClinicSchedule.hasStarted(appointment.date, appointment.startTime, LocalDateTime.now())

    if (canCancel && !state.isCancelled) {
        SmileAlertDialog(
            title = "Cancel this appointment?",
            message = "The record will be kept as Cancelled.",
            confirmLabel = if (state.isCancelling) "Cancelling..." else "Cancel appointment",
            dismissLabel = "Keep appointment",
            tone = StatusTone.DANGER,
            onConfirmClick = { onEvent(CancelAppointmentEvent.ConfirmCancel) },
            onDismissClick = onKeepClick,
            extraContent = {
                NoticeCard(
                    text = "No records are deleted. The appointment is simply marked Cancelled.",
                )
            },
        )
    }
}
