package com.class1c.smilecare.features.appointments.findnextavailable.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Search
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
import com.class1c.smilecare.features.appointments.components.LoadingRow
import com.class1c.smilecare.features.appointments.components.SimpleDropdown
import com.class1c.smilecare.features.appointments.components.formatDate
import com.class1c.smilecare.features.appointments.components.formatPrice
import com.class1c.smilecare.features.appointments.components.formatTime
import com.class1c.smilecare.features.appointments.components.ClinicHoursNote
import com.class1c.smilecare.ui.components.NoticeCard
import com.class1c.smilecare.ui.components.PrimaryButton
import com.class1c.smilecare.ui.components.SectionTitle
import com.class1c.smilecare.ui.components.SmileCard
import com.class1c.smilecare.ui.components.SmileScreen
import com.class1c.smilecare.ui.components.StatusPill
import com.class1c.smilecare.ui.components.StatusTone
import com.class1c.smilecare.ui.components.TextAction

/**
 * Earliest-slot finder. Uses the same rules as booking (ClinicSchedule) to find
 * the first free slots in the next 14 days, then books one straight away.
 */
@Composable
fun FindNextAvailableScreen(
    state: FindNextAvailableUIState,
    onEvent: (FindNextAvailableEvent) -> Unit,
    onBackClick: () -> Unit = {},
    onBooked: (String) -> Unit = {},
    onServicesClick: () -> Unit = {},
) {
    LaunchedEffect(state.bookedAppointmentId) {
        state.bookedAppointmentId?.let { onBooked(it) }
    }

    val service = state.services.firstOrNull { it.serviceID == state.selectedServiceId }

    SmileScreen(
        title = "Find next available",
        onBackClick = onBackClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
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
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "The sooner, the smilier.",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "We'll find the first opening for the care you need.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (state.isLoading) {
            LoadingRow(text = "Loading services and dentists...")
            return@SmileScreen
        }

        SimpleDropdown(
            label = "Service *",
            placeholder = "Select a service",
            options = state.services.map { it.serviceID to "${it.serviceName} · ${formatPrice(it.price)}" },
            selectedId = state.selectedServiceId,
            onSelect = { onEvent(FindNextAvailableEvent.SelectService(it)) },
            isError = state.invalidService != null,
            errorText = state.invalidService,
        )
        SimpleDropdown(
            label = "Dentist",
            placeholder = "Any available dentist",
            options = listOf("" to "Any available dentist") + state.dentists.map { it.id to it.name },
            selectedId = state.selectedDentistId,
            onSelect = { onEvent(FindNextAvailableEvent.SelectDentist(it)) },
        )
        PrimaryButton(
            text = if (state.isSearching) "Searching..." else "Find earliest slot",
            enabled = !state.isSearching,
            onClick = { onEvent(FindNextAvailableEvent.FindSlots) },
            leadingIcon = Icons.Filled.Search,
        )
        ClinicHoursNote()

        if (state.errorMessage != null) {
            NoticeCard(
                text = state.errorMessage,
                title = "Something went wrong",
                tone = StatusTone.DANGER,
            )
        }

        if (!state.hasSearched) {
            NoticeCard(
                text = "Choose a service and dentist, then search for the earliest opening.",
            )
            return@SmileScreen
        }

        if (state.results.isEmpty()) {
            NoticeCard(
                text = "No free slots in the next 14 days. Please try another dentist.",
                tone = StatusTone.WARNING,
            )
            return@SmileScreen
        }

        val earliest = state.results.first()
        SectionTitle(title = "Earliest available")
        SmileCard {
            StatusPill(text = "Earliest available", tone = StatusTone.SUCCESS)
            Text(
                text = "${formatDate(earliest.date)} · ${formatTime(earliest.startTime)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "${service?.serviceName ?: "-"} · ${formatPrice(service?.price ?: 0f)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "${dentistName(state, earliest.dentistId)} · 1-hour appointment",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            PrimaryButton(
                text = if (state.isBooking) "Booking..." else "Book this slot",
                enabled = !state.isBooking,
                onClick = { onEvent(FindNextAvailableEvent.BookSlot(earliest)) },
            )
        }

        if (state.results.size > 1) {
            SectionTitle(title = "A few more options")
            state.results.drop(1).forEach { slot ->
                SmileCard(onClick = { if (!state.isBooking) onEvent(FindNextAvailableEvent.BookSlot(slot)) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${formatDate(slot.date)} · ${formatTime(slot.startTime)}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = "${dentistName(state, slot.dentistId)} · Available",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        TextAction(
            text = "Not sure what you need?",
            onClick = onServicesClick,
        )
    }
}

private fun dentistName(state: FindNextAvailableUIState, dentistId: String): String {
    return state.dentists.firstOrNull { it.id == dentistId }?.name ?: "Dentist"
}
