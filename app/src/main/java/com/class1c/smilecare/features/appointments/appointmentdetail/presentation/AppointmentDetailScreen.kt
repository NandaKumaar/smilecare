package com.class1c.smilecare.features.appointments.appointmentdetail.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.class1c.smilecare.domain.model.AppointmentStatus
import com.class1c.smilecare.domain.model.ClinicSchedule
import com.class1c.smilecare.domain.model.user.UserRole
import com.class1c.smilecare.features.appointments.components.LoadingRow
import com.class1c.smilecare.features.appointments.components.formatDate
import com.class1c.smilecare.features.appointments.components.formatPrice
import com.class1c.smilecare.features.appointments.components.formatTime
import com.class1c.smilecare.features.appointments.components.serviceNames
import com.class1c.smilecare.features.appointments.components.statusLabel
import com.class1c.smilecare.features.appointments.components.statusTone
import com.class1c.smilecare.features.appointments.components.totalPrice
import com.class1c.smilecare.ui.components.Avatar
import com.class1c.smilecare.ui.components.DetailRow
import com.class1c.smilecare.features.appointments.components.ClinicHoursNote
import com.class1c.smilecare.ui.components.NoticeCard
import com.class1c.smilecare.ui.components.OutlineButton
import com.class1c.smilecare.ui.components.PrimaryButton
import com.class1c.smilecare.ui.components.SectionTitle
import com.class1c.smilecare.ui.components.SmileCard
import com.class1c.smilecare.ui.components.SmileDivider
import com.class1c.smilecare.ui.components.SmileScreen
import com.class1c.smilecare.ui.components.StatusPill
import com.class1c.smilecare.ui.components.StatusTone
import com.class1c.smilecare.ui.components.TextAction
import java.time.LocalDateTime

/**
 * Appointment detail. Actions are chosen from the role:
 * patient can reschedule or cancel, dentist can complete, nurse can edit,
 * complete, cancel or issue an invoice.
 */
@Composable
fun AppointmentDetailScreen(
    role: UserRole,
    appointmentId: String,
    state: AppointmentDetailUIState,
    onEvent: (AppointmentDetailEvent) -> Unit,
    onBackClick: () -> Unit = {},
    onRescheduleClick: () -> Unit = {},
    onCancelClick: () -> Unit = {},
    onCompleteClick: () -> Unit = {},
    onIssueInvoiceClick: () -> Unit = {},
) {
    // runs again when coming back from reschedule / cancel / complete, so the data is fresh
    LaunchedEffect(Unit) {
        onEvent(AppointmentDetailEvent.Load(appointmentId))
    }

    SmileScreen(
        title = "Appointment details",
        onBackClick = onBackClick,
    ) {
        val appointment = state.appointment

        if (appointment == null) {
            if (state.errorMessage != null) {
                NoticeCard(
                    text = state.errorMessage,
                    title = "Could not load this appointment",
                    tone = StatusTone.DANGER,
                )
                TextAction(
                    text = "Try again",
                    onClick = { onEvent(AppointmentDetailEvent.Load(appointmentId)) },
                )
            } else {
                LoadingRow(text = "Loading appointment...")
            }
            return@SmileScreen
        }

        val isScheduled = appointment.status == AppointmentStatus.SCHEDULED
        val hasStarted = ClinicSchedule.hasStarted(appointment.date, appointment.startTime, LocalDateTime.now())

        SmileCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = appointment.appointmentID,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = serviceNames(appointment),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    StatusPill(text = statusLabel(appointment.status), tone = statusTone(appointment.status))
                }
            }
        }

        // patient info for the dentist / nurse
        if (role != UserRole.PATIENT) {
            val patient = state.patient
            SmileCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Avatar(initials = initialsOf(appointment.patientName), size = 48.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = appointment.patientName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (patient != null) {
                            Text(
                                text = "Phone · ${patient.phoneNo}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "NRIC · ${patient.nric}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            if (patient != null && !patient.allergies.isNullOrBlank()) {
                NoticeCard(
                    text = patient.allergies,
                    title = "Allergies",
                    tone = StatusTone.WARNING,
                    icon = Icons.Filled.Warning,
                )
            }
            if (patient != null && !patient.medicalNotes.isNullOrBlank()) {
                NoticeCard(
                    text = patient.medicalNotes,
                    title = "Medical notes",
                )
            }
        }

        SectionTitle(title = "Appointment details")
        SmileCard {
            DetailRow(label = "Service", value = serviceNames(appointment))
            SmileDivider()
            DetailRow(label = "Dentist", value = appointment.dentistName)
            SmileDivider()
            DetailRow(label = "Date", value = formatDate(appointment.date))
            SmileDivider()
            DetailRow(
                label = "Time",
                value = "${formatTime(appointment.startTime)} – " +
                    formatTime(appointment.endTime ?: ClinicSchedule.endTimeOf(appointment.startTime)),
            )
            SmileDivider()
            DetailRow(label = "Duration", value = "${appointment.services.sumOf { it.duration }} min")
            SmileDivider()
            DetailRow(
                label = if (appointment.status == AppointmentStatus.COMPLETED) "Catalog total" else "Price estimate",
                value = formatPrice(totalPrice(appointment)),
            )
        }

        SectionTitle(title = "Reason / notes")
        SmileCard {
            Text(
                text = appointment.reason.ifBlank { "No reason given." },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (!appointment.clinicalNotes.isNullOrBlank() && role != UserRole.PATIENT) {
            SectionTitle(title = "Clinical notes")
            SmileCard {
                Text(
                    text = appointment.clinicalNotes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        when (appointment.status) {
            AppointmentStatus.CANCELLED -> NoticeCard(
                text = "This appointment is Cancelled. The record and its history have been kept.",
            )

            AppointmentStatus.COMPLETED -> {
                NoticeCard(
                    text = when (role) {
                        UserRole.PATIENT -> "Treatment completed. Your visit is in your history."
                        else -> "Treatment completed. Reception will prepare the invoice."
                    },
                    tone = StatusTone.SUCCESS,
                )
                if (role == UserRole.NURSE) {
                    PrimaryButton(
                        text = "Issue invoice",
                        onClick = onIssueInvoiceClick,
                        leadingIcon = Icons.AutoMirrored.Filled.ReceiptLong,
                    )
                }
            }

            AppointmentStatus.SCHEDULED -> {
                if (role == UserRole.PATIENT && !hasStarted) {
                    NoticeCard(text = "Please arrive 10 minutes early and bring your NRIC.")
                }
                // dentist and nurse can only complete once the appointment time has started
                if (role != UserRole.PATIENT) {
                    if (hasStarted) {
                        PrimaryButton(
                            text = "Complete appointment",
                            onClick = onCompleteClick,
                        )
                    } else {
                        NoticeCard(
                            text = "This appointment can be completed from " +
                                "${formatTime(appointment.startTime)} on ${formatDate(appointment.date)}.",
                        )
                    }
                }
                // changing or cancelling is only allowed before the appointment starts
                if (role != UserRole.DENTIST && !hasStarted) {
                    OutlineButton(
                        text = if (role == UserRole.NURSE) "Edit appointment" else "Reschedule",
                        onClick = onRescheduleClick,
                    )
                    TextAction(
                        text = "Cancel appointment",
                        onClick = onCancelClick,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (role != UserRole.DENTIST && hasStarted && isScheduled) {
                    NoticeCard(text = "This appointment has already started, so it can no longer be changed or cancelled.")
                }
            }
        }

        ClinicHoursNote()
    }
}

// "Arnold Jones" -> "AJ"
private fun initialsOf(name: String): String {
    return name.split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "?" }
}
