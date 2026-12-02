package com.class1c.smilecare.features.profile.editprofile.presentation

import com.class1c.smilecare.domain.model.user.UserRole

data class EditProfileUIState(
    val userId: String = "",

    // input fields
    val fullName: String = "",
    val dateOfBirth: String = "",
    val genderIndex: Int = 0,
    val nric: String = "",
    val email: String = "",
    val phoneNo: String = "",
    // TODO: passwords should be for authorizing changes
    val password: String = "",
    val confirmPassword: String = "",
    val role: UserRole = UserRole.PATIENT,

    // patient-exclusive fields
    val allergies: String = "",
    val medicalNotes: String = "",
    val hasInsurance: Boolean = false,

    // field errors: null = valid
    val invalidName: String? = null,
    val invalidEmail: String? = null,
    val invalidPhoneNo: String? = null,
    val invalidAllergies: String? = null,

    // other states
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    val error: String? = null
)