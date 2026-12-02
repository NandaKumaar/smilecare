package com.class1c.smilecare.features.appointments.completeappointment.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.class1c.smilecare.domain.model.Appointment
import com.class1c.smilecare.domain.model.AppointmentStatus
import com.class1c.smilecare.domain.model.ClinicSchedule
import com.class1c.smilecare.domain.model.Service
import com.class1c.smilecare.features.appointments.components.LoadingRow
import com.class1c.smilecare.features.appointments.components.formatDate
import com.class1c.smilecare.features.appointments.components.formatPrice
import com.class1c.smilecare.features.appointments.components.formatTime
import com.class1c.smilecare.ui.components.Avatar
import com.class1c.smilecare.ui.components.NoticeCard
import com.class1c.smilecare.ui.components.PrimaryButton
import com.class1c.smilecare.ui.components.SectionTitle
import com.class1c.smilecare.ui.components.SmileCard
import com.class1c.smilecare.ui.components.SmileScreen
import com.class1c.smilecare.ui.components.SmileTextField
import com.class1c.smilecare.ui.components.StatusPill
import com.class1c.smilecare.ui.components.StatusTone
import com.class1c.smilecare.ui.components.SuccessBanner
import java.time.LocalDateTime

/**
 * Completion form used by the dentist (and nurse). The services ticked here replace
 * the booked service and are what reception uses for the invoice.
 */
@Composable
fun CompleteAppointmentScreen(
    appointmentId: String,
    state: CompleteAppointmentUIState,
    onEvent: (CompleteAppointmentEvent) -> Unit,
    onBackClick: () -> Unit = {},
) {
    LaunchedEffect(appointmentId) {
        onEvent(CompleteAppointmentEvent.Load(appointmentId))
    }

    val selectedServices = state.services.filter { it.serviceID in state.selectedServiceIds }
    val total = selectedServices.sumOf { it.price.toDouble() }.toFloat()

    SmileScreen(
        title = "Complete appointment",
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

        if (state.isComplete) {
            SuccessBanner("Appointment completed. Sent to reception for invoicing.")
            PatientHeader(appointment = appointment, statusText = "Completed", tone = StatusTone.SUCCESS)
            SectionTitle(title = "Services rendered")
            SmileCard {
                Text(
                    text = selectedServices.joinToString(" · ") { it.serviceName },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            SectionTitle(title = "Clinical notes")
            SmileCard {
                Text(
                    text = state.clinicalNotes.ifBlank { "No notes." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            NoticeCard(
                text = "Reception will prepare the invoice from this visit.",
                tone = StatusTone.SUCCESS,
                icon = Icons.Filled.Check,
            )
            PrimaryButton(text = "Back to schedule", onClick = onBackClick)
            return@SmileScreen
        }

        PatientHeader(appointment = appointment, statusText = "Scheduled", tone = StatusTone.INFO)

        if (state.errorMessage != null) {
            NoticeCard(
                text = state.errorMessage,
                title = "We couldn't complete this appointment",
                tone = StatusTone.DANGER,
            )
        }
        if (appointment.status != AppointmentStatus.SCHEDULED) return@SmileScreen
        // too early to complete, the error card above explains why
        if (!ClinicSchedule.hasStarted(appointment.date, appointment.startTime, LocalDateTime.now())) {
            return@SmileScreen
        }

        Text(
            text = "Every detail helps us care.",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = "Select all services rendered during this visit.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        SectionTitle(title = "Services rendered *")
        state.services.forEach { service ->
            SelectableServiceRow(
                service = service,
                selected = service.serviceID in state.selectedServiceIds,
                onClick = { onEvent(CompleteAppointmentEvent.ToggleService(service.serviceID)) },
            )
        }
        if (state.invalidServices != null) {
            Text(
                text = state.invalidServices,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        SmileTextField(
            label = "Clinical notes",
            value = state.clinicalNotes,
            onValueChange = { onEvent(CompleteAppointmentEvent.UpdateNotes(it)) },
            placeholder = "Treatment, findings, and follow-up advice",
            singleLine = false,
            minLines = 3,
            isError = state.invalidNotes != null,
            errorText = state.invalidNotes,
        )

        SmileCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Catalog total",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = formatPrice(total),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            PrimaryButton(
                text = if (state.isSaving) "Saving..." else "Mark as completed",
                enabled = !state.isSaving,
                onClick = { onEvent(CompleteAppointmentEvent.ConfirmComplete) },
            )
            Text(
                text = "Reception will receive this visit for invoicing.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PatientHeader(appointment: Appointment, statusText: String, tone: StatusTone) {
    SmileCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(initials = appointment.patientName.take(2).uppercase(), size = 48.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = appointment.patientName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "${formatDate(appointment.date)} · ${formatTime(appointment.startTime)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            StatusPill(text = statusText, tone = tone)
        }
    }
}

@Composable
private fun SelectableServiceRow(
    service: Service,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.MedicalServices,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = service.serviceName,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = "${formatPrice(service.price)} · ${service.duration} min",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Checkbox(checked = selected, onCheckedChange = { onClick() })
        }
    }
}
