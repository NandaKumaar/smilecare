package com.class1c.smilecare.features.appointments.bookappointment.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.class1c.smilecare.domain.model.ClinicSchedule
import com.class1c.smilecare.features.appointments.components.DateChips
import com.class1c.smilecare.features.appointments.components.LoadingRow
import com.class1c.smilecare.features.appointments.components.SimpleDropdown
import com.class1c.smilecare.features.appointments.components.SlotGrid
import com.class1c.smilecare.features.appointments.components.formatDate
import com.class1c.smilecare.features.appointments.components.formatPrice
import com.class1c.smilecare.features.appointments.components.formatTime
import com.class1c.smilecare.ui.components.Avatar
import com.class1c.smilecare.ui.components.ChoiceCard
import com.class1c.smilecare.ui.components.DetailRow
import com.class1c.smilecare.features.appointments.components.ClinicHoursNote
import com.class1c.smilecare.ui.components.NoticeCard
import com.class1c.smilecare.ui.components.OutlineButton
import com.class1c.smilecare.ui.components.PrimaryButton
import com.class1c.smilecare.ui.components.SectionTitle
import com.class1c.smilecare.ui.components.SmileCard
import com.class1c.smilecare.ui.components.SmileScreen
import com.class1c.smilecare.ui.components.SmileTextField
import com.class1c.smilecare.ui.components.StatusPill
import com.class1c.smilecare.ui.components.StatusTone
import com.class1c.smilecare.ui.components.Stepper
import com.class1c.smilecare.ui.components.SuccessBanner
import java.time.LocalDate

/**
 * Three-step booking flow. The step is kept in the ViewModel so the choices
 * from step 1 are still there in step 3.
 */
@Composable
fun BookAppointmentScreen(
    state: BookAppointmentUIState,
    onEvent: (BookAppointmentEvent) -> Unit,
    onBackClick: () -> Unit = {},
    onViewAppointmentClick: (String) -> Unit = {},
    onSetReminderClick: () -> Unit = {},
) {
    val bookedId = state.bookedAppointmentId

    // system back button goes to the previous step instead of leaving the screen
    BackHandler(enabled = state.step > 1 && bookedId == null) {
        onEvent(BookAppointmentEvent.PreviousStep)
    }

    SmileScreen(
        title = "Book appointment",
        onBackClick = {
            if (state.step > 1 && bookedId == null) onEvent(BookAppointmentEvent.PreviousStep) else onBackClick()
        },
    ) {
        Stepper(currentStep = state.step)

        if (bookedId != null) {
            SuccessBanner("Appointment booked successfully")
            Text(
                text = "Your next healthy smile is on the calendar.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            BookingSummaryStrip(state = state)
            PrimaryButton(
                text = "View appointment",
                onClick = { onViewAppointmentClick(bookedId) },
            )
            if (!state.isNurse) {
                OutlineButton(
                    text = "Set reminder",
                    onClick = onSetReminderClick,
                )
            }
            return@SmileScreen
        }

        if (state.isLoading) {
            LoadingRow(text = "Loading services and dentists...")
            return@SmileScreen
        }

        if (state.errorMessage != null) {
            NoticeCard(
                text = state.errorMessage,
                title = "We couldn't book this appointment",
                tone = StatusTone.DANGER,
            )
        }

        when (state.step) {
            1 -> StepOne(state = state, onEvent = onEvent)
            2 -> StepTwo(state = state, onEvent = onEvent)
            else -> StepThree(state = state, onEvent = onEvent)
        }
    }
}

@Composable
private fun BookingSummaryStrip(state: BookAppointmentUIState) {
    val service = state.services.firstOrNull { it.serviceID == state.selectedServiceId }
    SmileCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = service?.serviceName ?: "Appointment",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "${formatDate(state.selectedDate)} · ${formatTime(state.selectedTime)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            StatusPill(text = "Scheduled", tone = StatusTone.INFO)
        }
    }
}

@Composable
private fun StepOne(state: BookAppointmentUIState, onEvent: (BookAppointmentEvent) -> Unit) {
    Text(
        text = "The right care for your smile.",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.SemiBold,
    )
    Text(
        text = "Choose a service and who you'd like to see.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    // the nurse books on behalf of a patient
    if (state.isNurse) {
        SimpleDropdown(
            label = "Patient *",
            placeholder = "Select a patient",
            options = state.patients.map { it.id to "${it.name} · ${it.nric}" },
            selectedId = state.selectedPatientId,
            onSelect = { onEvent(BookAppointmentEvent.SelectPatient(it)) },
            isError = state.invalidPatient != null,
            errorText = state.invalidPatient,
        )
    }

    SectionTitle(title = "Choose a service *")
    if (state.services.isEmpty()) {
        NoticeCard(text = "No services are available right now.")
    }
    state.services.forEach { service ->
        ChoiceCard(
            selected = service.serviceID == state.selectedServiceId,
            onClick = { onEvent(BookAppointmentEvent.SelectService(service.serviceID)) },
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.MedicalServices,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Column {
                Text(
                    text = service.serviceName,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = "Estimated fee · ${formatPrice(service.price)} · ${service.duration} min",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    if (state.invalidService != null) {
        Text(
            text = state.invalidService,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.error,
        )
    }

    SectionTitle(title = "Choose a dentist *")
    DentistChoice(
        title = "Any available dentist",
        subtitle = "The earliest care, with any of our dentists",
        selected = state.selectedDentistId == ANY_DENTIST,
        isAny = true,
        onClick = { onEvent(BookAppointmentEvent.SelectDentist(ANY_DENTIST)) },
    )
    state.dentists.forEach { dentist ->
        DentistChoice(
            title = dentist.name,
            subtitle = dentist.specialty.ifBlank { "General Dentist" },
            selected = state.selectedDentistId == dentist.id,
            onClick = { onEvent(BookAppointmentEvent.SelectDentist(dentist.id)) },
        )
    }

    SmileTextField(
        label = "Reason / notes",
        value = state.reason,
        onValueChange = { onEvent(BookAppointmentEvent.UpdateReason(it)) },
        placeholder = "e.g. Toothache on the lower left side",
        singleLine = false,
        minLines = 3,
        isError = state.invalidReason != null,
        errorText = state.invalidReason,
    )

    BookingFooter(
        state = state,
        label = "Next",
        onClick = { onEvent(BookAppointmentEvent.NextStep) },
    )
}

@Composable
private fun DentistChoice(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    isAny: Boolean = false,
) {
    ChoiceCard(selected = selected, onClick = onClick) {
        if (isAny) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Group,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            Avatar(initials = title.take(2).uppercase(), size = 40.dp)
        }
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StepTwo(state: BookAppointmentUIState, onEvent: (BookAppointmentEvent) -> Unit) {
    Text(
        text = "Make a little time for you.",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.SemiBold,
    )
    Text(
        text = "Choose a day and a one-hour appointment slot.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    ClinicHoursNote()

    SectionTitle(title = "Select a date *")
    DateChips(
        dates = ClinicSchedule.bookableDates(LocalDate.now()),
        selectedDate = state.selectedDate,
        onSelect = { onEvent(BookAppointmentEvent.SelectDate(it)) },
    )
    if (state.invalidDate != null) {
        Text(
            text = state.invalidDate,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.error,
        )
    }

    SectionTitle(title = "Available times *")
    if (state.isLoadingSlots) {
        LoadingRow(text = "Checking available times...")
    } else if (state.selectedDate.isNotBlank()) {
        SlotGrid(
            slots = ClinicSchedule.SLOTS,
            selectedTime = state.selectedTime,
            isAvailable = { state.isTimeAvailable(it) },
            onSelect = { onEvent(BookAppointmentEvent.SelectTime(it)) },
        )
        if (ClinicSchedule.SLOTS.none { state.isTimeAvailable(it) }) {
            NoticeCard(text = "This day is fully booked. Please try another date or dentist.")
        }
    }

    if (state.invalidTime != null) {
        Text(
            text = state.invalidTime,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.error,
        )
    }

    BookingFooter(
        state = state,
        label = "Next",
        onClick = { onEvent(BookAppointmentEvent.NextStep) },
    )
}

@Composable
private fun StepThree(state: BookAppointmentUIState, onEvent: (BookAppointmentEvent) -> Unit) {
    val service = state.services.firstOrNull { it.serviceID == state.selectedServiceId }
    val dentistName = if (state.selectedDentistId == ANY_DENTIST) {
        "Any available dentist"
    } else {
        state.dentists.firstOrNull { it.id == state.selectedDentistId }?.name ?: "-"
    }

    Text(
        text = "One last look. One step closer to a smile.",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.SemiBold,
    )
    Text(
        text = "Make sure everything looks right before booking.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    SectionTitle(title = "Your appointment")
    SmileCard {
        if (state.isNurse) {
            DetailRow(
                label = "Patient",
                value = state.patients.firstOrNull { it.id == state.selectedPatientId }?.name ?: "-",
            )
        }
        DetailRow(label = "Service", value = service?.serviceName ?: "-")
        DetailRow(label = "Dentist", value = dentistName)
        DetailRow(label = "Date", value = formatDate(state.selectedDate))
        DetailRow(
            label = "Time",
            value = "${formatTime(state.selectedTime)} – ${formatTime(ClinicSchedule.endTimeOf(state.selectedTime))}",
        )
        DetailRow(label = "Price estimate", value = formatPrice(service?.price ?: 0f))
    }

    SectionTitle(title = "Reason / notes")
    SmileCard {
        Text(
            text = state.reason.ifBlank { "No reason given." },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    NoticeCard(
        text = "Please arrive 10 minutes early and bring your NRIC.",
    )

    BookingFooter(
        state = state,
        label = if (state.isSaving) "Booking..." else "Confirm booking",
        enabled = !state.isSaving,
        onClick = { onEvent(BookAppointmentEvent.ConfirmBooking) },
    )
}

@Composable
private fun BookingFooter(
    state: BookAppointmentUIState,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val price = state.services.firstOrNull { it.serviceID == state.selectedServiceId }?.price ?: 0f
    SmileCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Price estimate",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = formatPrice(price),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        PrimaryButton(text = label, onClick = onClick, enabled = enabled)
        Text(
            text = "Final fees depend on the treatment provided.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
