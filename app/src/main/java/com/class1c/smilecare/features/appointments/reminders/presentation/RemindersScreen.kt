package com.class1c.smilecare.features.appointments.reminders.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.class1c.smilecare.ui.components.NoticeCard
import com.class1c.smilecare.ui.components.ReminderNotificationCard
import com.class1c.smilecare.ui.components.SectionTitle
import com.class1c.smilecare.ui.components.SmileScreen
import com.class1c.smilecare.ui.components.SmileTabs
import com.class1c.smilecare.ui.components.TextAction
import com.class1c.smilecare.ui.components.ToggleRow

/**
 * Reminder settings. The choices are saved by RemindersViewModel,
 * the preview uses the patient's next appointment.
 */
@Composable
fun RemindersScreen(
    state: RemindersUIState,
    onEvent: (RemindersEvent) -> Unit,
    onBackClick: () -> Unit = {},
    onPreviewClick: () -> Unit = {},
) {
    SmileScreen(
        title = "Reminders",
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
                    imageVector = Icons.Filled.Notifications,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "A gentle nudge.",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "One less thing to remember.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        ToggleRow(
            label = "Appointment reminders",
            description = "Receive a notification before your visit.",
            checked = state.remindersEnabled,
            onCheckedChange = { onEvent(RemindersEvent.ToggleReminders(it)) },
        )

        SectionTitle(title = "Remind me")
        SmileTabs(
            options = LEAD_TIME_OPTIONS,
            selectedIndex = LEAD_TIME_OPTIONS.indexOf(state.leadTime).coerceAtLeast(0),
            onSelect = { index -> onEvent(RemindersEvent.SelectLeadTime(LEAD_TIME_OPTIONS[index])) },
        )
        Text(
            text = "Choose when you want to be reminded.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        SectionTitle(title = "Your notification preview")
        if (state.remindersEnabled) {
            ReminderNotificationCard(
                message = state.previewMessage(),
            )
        } else {
            NoticeCard(
                text = "Reminders are paused. Turn them on and choose a lead time to preview your notification.",
            )
        }

        NoticeCard(
            text = "Only appointment details appear in reminders. You can change these settings anytime.",
        )
        TextAction(
            text = "Preview notification shade",
            onClick = onPreviewClick,
        )
    }
}
