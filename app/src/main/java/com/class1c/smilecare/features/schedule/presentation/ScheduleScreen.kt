package com.class1c.smilecare.features.schedule.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.class1c.smilecare.domain.model.Appointment
import com.class1c.smilecare.domain.model.AppointmentStatus
import com.class1c.smilecare.domain.model.user.UserRole
import com.class1c.smilecare.features.appointments.components.DateChips
import com.class1c.smilecare.features.appointments.components.LoadingRow
import com.class1c.smilecare.features.appointments.components.serviceNames
import com.class1c.smilecare.features.appointments.components.statusLabel
import com.class1c.smilecare.features.appointments.components.statusTone
import com.class1c.smilecare.navigation.Route
import com.class1c.smilecare.ui.components.EmptyState
import com.class1c.smilecare.features.appointments.components.ClinicHoursNote
import com.class1c.smilecare.ui.components.InfoLine
import com.class1c.smilecare.ui.components.NoticeCard
import com.class1c.smilecare.ui.components.SectionTitle
import com.class1c.smilecare.ui.components.SmileCard
import com.class1c.smilecare.ui.components.SmileScreen
import com.class1c.smilecare.ui.components.StatusPill
import com.class1c.smilecare.ui.components.StatusTone
import com.class1c.smilecare.ui.components.TextAction
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Dentist day view. Shows the next 7 days, tapping a day shows that day's appointments.
 */
@Composable
fun ScheduleScreen(
    role: UserRole = UserRole.DENTIST,
    state: ScheduleUIState,
    onEvent: (ScheduleEvent) -> Unit,
    onAppointmentClick: (String) -> Unit = {},
    onNavigate: (Route) -> Unit = {},
) {
    val today = LocalDate.now()
    val selected = LocalDate.parse(state.selectedDate)
    // cancelled ones are hidden, they are not part of the dentist's day anymore
    val dayAppointments = state.appointments
        .filter { it.date == state.selectedDate && it.status != AppointmentStatus.CANCELLED }
        .sortedBy { it.startTime }

    SmileScreen(
        role = role,
        currentRoute = Route.Schedule,
        title = "My schedule",
        onNavigate = onNavigate,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = selected.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            if (selected == today) {
                StatusPill(text = "Today", tone = StatusTone.INFO)
            } else {
                TextAction(text = "Today", onClick = { onEvent(ScheduleEvent.SelectDate(today.toString())) })
            }
        }

        DateChips(
            dates = (0..6).map { today.plusDays(it.toLong()) },
            selectedDate = state.selectedDate,
            onSelect = { onEvent(ScheduleEvent.SelectDate(it)) },
        )

        SectionTitle(title = if (selected == today) "Today's appointments" else "Appointments")
        ClinicHoursNote()

        if (state.isLoading) {
            LoadingRow(text = "Loading schedule...")
        } else if (state.errorMessage != null) {
            NoticeCard(
                text = state.errorMessage,
                title = "Could not load your schedule",
                tone = StatusTone.DANGER,
            )
            TextAction(text = "Try again", onClick = { onEvent(ScheduleEvent.Refresh) })
        } else if (dayAppointments.isEmpty()) {
            EmptyState(
                title = "No appointments",
                message = "Nothing booked for this day.",
                icon = Icons.Filled.CalendarMonth,
            )
        } else {
            Text(
                text = "${dayAppointments.size} appointments",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            dayAppointments.forEach { appointment ->
                TimelineRow(
                    appointment = appointment,
                    onClick = { onAppointmentClick(appointment.appointmentID) },
                )
            }
        }

        NoticeCard(
            text = "Completed visits are sent to reception for invoicing.",
        )
    }
}

@Composable
private fun TimelineRow(
    appointment: Appointment,
    onClick: () -> Unit,
) {
    val time = LocalTime.parse(appointment.startTime)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            modifier = Modifier.width(52.dp).padding(top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = time.format(DateTimeFormatter.ofPattern("h:mm", Locale.ENGLISH)),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = time.format(DateTimeFormatter.ofPattern("a", Locale.ENGLISH)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        SmileCard(modifier = Modifier.weight(1f), onClick = onClick) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = appointment.patientName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                StatusPill(text = statusLabel(appointment.status), tone = statusTone(appointment.status))
            }
            Text(
                text = serviceNames(appointment),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                InfoLine(
                    icon = Icons.Filled.CalendarMonth,
                    text = "1 hour · ${appointment.appointmentID}",
                )
                TextAction(text = "View", onClick = onClick)
            }
        }
    }
}
