package com.class1c.smilecare.features.appointments.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.class1c.smilecare.domain.model.AppointmentStatus
import com.class1c.smilecare.domain.model.user.UserRole
import com.class1c.smilecare.features.appointments.components.LoadingRow
import com.class1c.smilecare.features.appointments.components.formatDate
import com.class1c.smilecare.features.appointments.components.formatTime
import com.class1c.smilecare.features.appointments.components.serviceNames
import com.class1c.smilecare.features.appointments.components.statusLabel
import com.class1c.smilecare.features.appointments.components.statusTone
import com.class1c.smilecare.navigation.Route
import com.class1c.smilecare.ui.components.AppointmentSummaryCard
import com.class1c.smilecare.ui.components.EmptyState
import com.class1c.smilecare.features.appointments.components.ClinicHoursNote
import com.class1c.smilecare.ui.components.NoticeCard
import com.class1c.smilecare.ui.components.SectionTitle
import com.class1c.smilecare.ui.components.SmileCard
import com.class1c.smilecare.ui.components.SmileScreen
import com.class1c.smilecare.ui.components.SmileTabs
import com.class1c.smilecare.ui.components.StatusTone
import com.class1c.smilecare.ui.components.TextAction

/**
 * Appointment list. The same destination renders the patient, dentist or nurse view,
 * the ViewModel already filters the list by who is logged in.
 */
@Composable
fun AppointmentsScreen(
    role: UserRole,
    state: AppointmentsUIState,
    onEvent: (AppointmentsEvent) -> Unit,
    onAppointmentClick: (String) -> Unit = {},
    onBookClick: () -> Unit = {},
    onRemindersClick: () -> Unit = {},
    onFindNextClick: () -> Unit = {},
    onNavigate: (Route) -> Unit = {},
) {
    val title = when (role) {
        UserRole.PATIENT -> "My appointments"
        UserRole.DENTIST -> "My schedule"
        else -> "All appointments"
    }
    // dentists do not book appointments, only patients and the nurse
    val canBook = role != UserRole.DENTIST

    // upcoming = still scheduled, past = completed, cancelled = cancelled
    val visible = state.appointments.filter { appointment ->
        when (state.selectedTab) {
            1 -> appointment.status == AppointmentStatus.COMPLETED
            2 -> appointment.status == AppointmentStatus.CANCELLED
            else -> appointment.status == AppointmentStatus.SCHEDULED
        }
    }.let { list ->
        // newest first for the history tabs
        if (state.selectedTab == 0) list else list.reversed()
    }

    SmileScreen(
        role = role,
        currentRoute = Route.Appointments,
        title = title,
        onNavigate = onNavigate,
        floatingActionButton = {
            if (canBook) {
                ExtendedFloatingActionButton(
                    onClick = onBookClick,
                    icon = {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                        )
                    },
                    text = { Text("Book") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
    ) {
        Text(
            text = when (role) {
                UserRole.PATIENT -> "A little planning. A healthier smile."
                UserRole.DENTIST -> "Your clinic day, in one place."
                else -> "Every visit, every patient."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (role == UserRole.PATIENT) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Appointment reminders",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                )
                TextAction(
                    text = "Manage",
                    onClick = onRemindersClick,
                    icon = Icons.Filled.Notifications,
                )
            }
        }

        SmileTabs(
            options = listOf("Upcoming", "Past", "Cancelled"),
            selectedIndex = state.selectedTab,
            onSelect = { onEvent(AppointmentsEvent.SwitchTab(it)) },
        )

        SectionTitle(
            title = when (state.selectedTab) {
                1 -> if (role == UserRole.PATIENT) "Your past visits" else "Completed visits"
                2 -> "Cancelled appointments"
                else -> if (role == UserRole.PATIENT) "Your next visits" else "Upcoming visits"
            },
        )

        if (state.isLoading) {
            LoadingRow(text = "Loading appointments...")
        } else if (state.errorMessage != null) {
            NoticeCard(
                text = state.errorMessage,
                title = "Could not load appointments",
                tone = StatusTone.DANGER,
            )
            TextAction(
                text = "Try again",
                onClick = { onEvent(AppointmentsEvent.Refresh) },
            )
        } else if (visible.isEmpty()) {
            EmptyState(
                title = "No appointments here",
                message = if (state.selectedTab == 0 && canBook) {
                    "No appointments to show. Your next healthy smile can start here."
                } else {
                    "Nothing to show in this tab yet."
                },
                icon = Icons.Filled.CalendarMonth,
                actionLabel = if (state.selectedTab == 0 && canBook) "Book now" else null,
                onActionClick = onBookClick,
            )
        } else {
            Text(
                text = "${visible.size} appointments",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            visible.forEach { appointment ->
                AppointmentSummaryCard(
                    appointmentId = appointment.appointmentID,
                    status = statusLabel(appointment.status),
                    statusTone = statusTone(appointment.status),
                    title = if (role == UserRole.PATIENT) {
                        serviceNames(appointment)
                    } else {
                        appointment.patientName
                    },
                    subtitle = if (role == UserRole.PATIENT) null else serviceNames(appointment),
                    dentistName = appointment.dentistName,
                    date = formatDate(appointment.date),
                    time = formatTime(appointment.startTime),
                    onClick = { onAppointmentClick(appointment.appointmentID) },
                )
            }
        }

        if (state.selectedTab == 2) {
            NoticeCard(
                text = "Cancelled appointments stay in your history. No records are deleted.",
            )
        }

        if (role == UserRole.PATIENT) {
            SmileCard(onClick = onFindNextClick) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Spa,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Need a sooner visit?",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Let us find your earliest available slot.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        ClinicHoursNote()
        Spacer(Modifier.height(72.dp))
    }
}
