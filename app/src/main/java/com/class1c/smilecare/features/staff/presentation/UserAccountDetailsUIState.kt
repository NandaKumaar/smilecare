package com.class1c.smilecare.features.staff.presentation

import com.class1c.smilecare.domain.model.user.User

data class UserAccountDetailsUIState(
    val userId: String = "",
    val staffId: String = "",
    val user: User? = null,
    val isLoading: Boolean = true,
    val accountStatus: Boolean = true, // TODO: change logic after adding soft delete
    val error: String? = null
)
