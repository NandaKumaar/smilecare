package com.class1c.smilecare.data.remote.row

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// row of `appointment_services`, the join table between appointments and services
@Serializable
data class AppointmentServiceRow(
    @SerialName("appointment_id") val appointmentId: String,
    @SerialName("service_id") val serviceId: String,
)
