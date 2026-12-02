package com.class1c.smilecare.features.profile.editprofile.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.class1c.smilecare.domain.model.user.UserRole
import com.class1c.smilecare.ui.components.NoticeCard
import com.class1c.smilecare.ui.components.PrimaryButton
import com.class1c.smilecare.ui.components.SmileScreen
import com.class1c.smilecare.ui.components.SmileTabs
import com.class1c.smilecare.ui.components.SmileTextField
import com.class1c.smilecare.ui.components.StatusTone

/**
 * Edit-profile form for patients and reception. Dentists' details are managed
 * by reception, so the same destinations simply omit the patient fields.
 */
@Composable
fun EditProfileScreen(
    state: EditProfileUIState,
    event: (EditProfileEvent) -> Unit,
    onBackClick: () -> Unit = {},
) {
    SmileScreen(
        title = "Edit profile",
        onBackClick = onBackClick,
    ) {
        Text(
            text = "A little update, a better visit.",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = "Update the details below, then save your changes.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = "Fields marked * are required.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        state.error?.let { error ->
            NoticeCard(text = error, tone = StatusTone.DANGER)
        }

        SmileTextField(
            label = "Full name *",
            value = state.fullName,
            readOnly = true,
            placeholder = "Full name",
            isError = state.invalidName != null,
            errorText = state.invalidName,
        )
        if (state.role == UserRole.PATIENT) {
            Text(
                text = "Gender *",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SmileTabs(
                options = listOf("Male", "Female"),
                selectedIndex = state.genderIndex,
                onSelect = { event(EditProfileEvent.UpdateGender(it)) },
            )
            SmileTextField(
                label = "NRIC *",
                value = state.nric,
                readOnly = true,
                placeholder = "000000-00-0000",
            )
        }
        SmileTextField(
            label = "Email *",
            value = state.email,
            onValueChange = { event(EditProfileEvent.UpdateEmail(it)) },
            onBlur = { event(EditProfileEvent.ValidateInput(EditProfileField.EMAIL)) },
            placeholder = "email@example.com",
            isError = state.invalidEmail != null,
            errorText = state.invalidEmail,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        )
        SmileTextField(
            label = "Phone *",
            value = state.phoneNo,
            onValueChange = { event(EditProfileEvent.UpdatePhoneNo(it)) },
            onBlur = { event(EditProfileEvent.ValidateInput(EditProfileField.PHONENO)) },
            placeholder = "000-000 0000",
            isError = state.invalidPhoneNo != null,
            errorText = state.invalidPhoneNo,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        )
        if (state.role == UserRole.PATIENT) {
            SmileTextField(
                label = "Allergies (optional)",
                value = state.allergies,
                onValueChange = { event(EditProfileEvent.UpdateAllergies(it)) },
                onBlur = { event(EditProfileEvent.ValidateInput(EditProfileField.ALLERGIES)) },
                placeholder = "Leave empty if no allergies",
                isError = state.invalidAllergies != null,
                errorText = state.invalidAllergies,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f).padding(end = 16.dp),
                ) {
                    Text(
                        text = "Dental insurance",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = "Optional cover details",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = state.hasInsurance,
                    onCheckedChange = { event(EditProfileEvent.ToggleHasInsurance) },
                )
            }
        }

        PrimaryButton(
            text = "Save changes",
            onClick = { event(EditProfileEvent.SaveProfile) },
            leadingIcon = Icons.Filled.Check,
            enabled = !state.isSaving,
        )
        Text(
            text = "Your personal information stays private and secure.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private val PasswordTransformation = PasswordVisualTransformation()
