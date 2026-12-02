package com.class1c.smilecare.data.remote.row

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// appointments row together with the patient name, dentist name and the services (joined in one select)
@Serializable
data class JoinedAppointmentRow(
    @SerialName("appointment_id") val appointmentId: String,
    @SerialName("patient_id") val patientId: String,
    @SerialName("dentist_id") val dentistId: String,
    val date: String,
    @SerialName("start_time") val startTime: String,
    @SerialName("end_time") val endTime: String? = null,
    val reason: String = "",
    @SerialName("clinical_notes") val clinicalNotes: String? = null,
    val status: String = "scheduled",

    val patients: EmbedAppointmentPerson? = null,
    val dentists: EmbedAppointmentPerson? = null,
    @SerialName("appointment_services") val appointmentServices: List<EmbedAppointmentService> = emptyList(),
)
