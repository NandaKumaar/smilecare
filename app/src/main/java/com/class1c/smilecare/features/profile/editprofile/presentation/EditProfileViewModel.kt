package com.class1c.smilecare.features.profile.editprofile.presentation

import android.util.Patterns
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.class1c.smilecare.di.UserSession
import com.class1c.smilecare.domain.model.user.Dentist
import com.class1c.smilecare.domain.model.user.Nurse
import com.class1c.smilecare.domain.model.user.Patient
import com.class1c.smilecare.domain.model.user.UserRole
import com.class1c.smilecare.domain.repository.UserRepository
import com.class1c.smilecare.navigation.Route
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class EditProfileViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val userSession: UserSession,
    savedStateHandle: SavedStateHandle
): ViewModel() {
    private val _uiState = MutableStateFlow<EditProfileUIState>(EditProfileUIState())
    val uiState: StateFlow<EditProfileUIState> = _uiState.asStateFlow()

    fun onEvent(event: EditProfileEvent) = when (event) {
        is EditProfileEvent.UpdateFullName -> _uiState.update { it.copy(fullName = event.fullName, error = null) }
        is EditProfileEvent.UpdateDateOfBirth -> _uiState.update { it.copy(dateOfBirth = event.dateOfBirth, error = null) }
        is EditProfileEvent.UpdateGender -> _uiState.update { it.copy(genderIndex = event.genderIndex, error = null) }
        is EditProfileEvent.UpdateNRIC -> _uiState.update { it.copy(nric = event.nric, error = null) }
        is EditProfileEvent.UpdateEmail -> _uiState.update { it.copy(email = event.email, error = null) }
        is EditProfileEvent.UpdatePhoneNo -> _uiState.update { it.copy(phoneNo = event.phoneNo, error = null) }
        is EditProfileEvent.UpdatePassword -> _uiState.update { it.copy(password = event.password, error = null) }
        is EditProfileEvent.UpdateConfirmPassword -> _uiState.update { it.copy(confirmPassword = event.confirmPassword, error = null) }
        is EditProfileEvent.UpdateAllergies -> _uiState.update { it.copy(allergies = event.allergies, error = null) }
        is EditProfileEvent.UpdateMedicalNotes -> _uiState.update { it.copy(medicalNotes = event.medicalNotes, error = null) }
        EditProfileEvent.ToggleHasInsurance -> _uiState.update { it.copy(hasInsurance = !it.hasInsurance) }
        is EditProfileEvent.ValidateInput -> _uiState.update {
            when (event.field) {
                EditProfileField.NAME -> it.copy(invalidName = validateName(it.fullName))
                EditProfileField.EMAIL -> it.copy(invalidEmail = validateEmail(it.email))
                EditProfileField.PHONENO -> it.copy(invalidPhoneNo = validatePhoneNo(it.phoneNo))
                EditProfileField.ALLERGIES -> it.copy(invalidAllergies = validateAllergies(it.allergies))
            }
        }
        EditProfileEvent.SaveProfile -> {
            val state = _uiState.value
            val nameErr = validateName(state.fullName)
            val emailErr = validateEmail(state.email)
            val phoneErr = validatePhoneNo(state.phoneNo)
            val allergiesErr = validateAllergies(state.allergies)

            if (nameErr != null || emailErr != null || phoneErr != null || allergiesErr != null) {
                _uiState.update {
                    it.copy(
                        invalidName = nameErr,
                        invalidEmail = emailErr,
                        invalidPhoneNo = phoneErr,
                        invalidAllergies = allergiesErr
                    )
                }
            } else if (state.userId.isBlank()) {
                _uiState.update { it.copy(error = "No account selected") }
            } else {
                val updated = when (state.role) {
                    UserRole.PATIENT -> Patient(
                        id = state.userId,
                        name = state.fullName,
                        email = state.email,
                        password = "",   // blank = keep existing; repo skips the column
                        nric = state.nric,
                        phoneNo = state.phoneNo,
                        dateOfBirth = state.dateOfBirth,
                        gender = if (state.genderIndex == 0) 'M' else 'F',
                        hasInsurance = state.hasInsurance,
                        allergies = state.allergies,
                        medicalNotes = state.medicalNotes,
                    )
                    UserRole.DENTIST -> Dentist(
                        id = state.userId,
                        name = state.fullName,
                        email = state.email,
                        password = "",
                        nric = state.nric,
                        phoneNo = state.phoneNo,
                        dateOfBirth = state.dateOfBirth,
                        gender = if (state.genderIndex == 0) 'M' else 'F',
                        dentistId = "",
                        specialty = "",
                    )
                    UserRole.NURSE -> Nurse(
                        id = state.userId,
                        name = state.fullName,
                        email = state.email,
                        password = "",
                        nric = state.nric,
                        phoneNo = state.phoneNo,
                        dateOfBirth = state.dateOfBirth,
                        gender = if (state.genderIndex == 0) 'M' else 'F',
                        nurseId = "",
                    )
                }

                viewModelScope.launch {
                    _uiState.update { it.copy(isSaving = true, error = null) }
                    runCatching { userRepository.updateUser(updated) }
                        .onSuccess {
                            _uiState.update { it.copy(isSaving = false, saved = true) }
                            userSession.setCurrentUser(updated)
                        }
                        .onFailure {
                            _uiState.update {
                                it.copy(isSaving = false, error = "Failed to save changes. Check your connection and try again.")
                            }
                        }
                }
            }
        }
    }

    private fun validateName(name: String): String? = when {
        name.isBlank() -> "Name cannot be empty."
        name.length > 50 -> "Name cannot be longer than 50 characters."
        else -> null
    }

    private fun validateEmail(email: String): String? = when {
        email.isBlank() -> "Email cannot be empty."
        !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> "Invalid email."
        else -> null
    }

    private fun validatePhoneNo(phoneNo: String): String? = when {
        phoneNo.isBlank() -> "Phone number cannot be empty."
        !Regex("""^01\d-\d{7,8}$""").matches(phoneNo) -> "Invalid phone number."
        else -> null
    }

    private fun validateAllergies(allergies: String): String? =
        if (allergies.length > 50) "Cannot be longer than 50 characters." else null

    init {
        val userId = savedStateHandle.get<String>(Route.EditProfile.ID_ARG).orEmpty()
        _uiState.update { it.copy(userId = userId) }

        if (userId.isBlank()) {
            _uiState.update { it.copy(isLoading = false, error = "No account selected") }
        } else {
            _uiState.update { it.copy(isLoading = true, error = null) }
            viewModelScope.launch {
                runCatching { userRepository.getUserById(userId) }
                    .onSuccess { user ->
                        if (user == null) {
                            _uiState.update { it.copy(isLoading = false, error = "Failed to fetch user") }
                        } else {
                            _uiState.update {
                                it.copy(
                                    fullName = user.name,
                                    dateOfBirth = user.dateOfBirth,
                                    genderIndex = if (user.gender == 'M') 0 else 1,
                                    nric = user.nric,
                                    email = user.email,
                                    phoneNo = user.phoneNo,
                                    role = user.role,
                                    allergies = (user as? Patient)?.allergies ?: "",
                                    medicalNotes = (user as? Patient)?.medicalNotes ?: "",
                                    hasInsurance = (user as? Patient)?.hasInsurance ?: false,
                                    isLoading = false
                                )
                            }
                        }
                    }
                    .onFailure {
                        _uiState.update {
                            it.copy(isLoading = false, error = "Failed to fetch user. Check your connection and try again.")
                        }
                    }
            }
        }
    }
}
