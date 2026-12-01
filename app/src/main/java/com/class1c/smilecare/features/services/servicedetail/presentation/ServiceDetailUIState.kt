package com.class1c.smilecare.features.services.servicedetail.presentation

import com.class1c.smilecare.domain.model.Service

data class ServiceDetailUIState(
    val serviceId: String = "",
    val service: Service? = null,
    val isLoading: Boolean = false,
    val error: String = "",
    val showDeleteDialog: Boolean = false,
    val isDeleting: Boolean = false,
    val deleted: Boolean = false
)
