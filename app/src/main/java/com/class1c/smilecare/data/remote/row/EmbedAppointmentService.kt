package com.class1c.smilecare.data.remote.row

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// appointment_services(service_id, services(*))
@Serializable
data class EmbedAppointmentService(
    @SerialName("service_id") val serviceId: String,
    val services: ServiceRow? = null,
)
