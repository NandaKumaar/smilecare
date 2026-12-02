package com.class1c.smilecare.features.services.servicesformscreen.presentation

data class ServiceFormUIState(
    val serviceId: String = "",
    val name: String = "",
    val description: String = "",
    val price: String = "",
    val duration: String = "",
    val isActive: Boolean = false,

    // errors:
    val invalidName: String? = null,
    val invalidDescription: String? = null,
    val invalidPrice: String? = null,
    val invalidDuration: String? = null,
    val error: String? = null,

    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val saved: Boolean = false
)