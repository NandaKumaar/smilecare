package com.class1c.smilecare.data.remote.row

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// one row of the Supabase `appointments` table. used for inserting and for the slot check
@Serializable
data class AppointmentRow(
    @SerialName("appointment_id") val appointmentId: String,
    @SerialName("patient_id") val patientId: String,
    @SerialName("dentist_id") val dentistId: String,
    val date: String, // yyyy-MM-dd
    @SerialName("start_time") val startTime: String, // supabase gives back HH:mm:ss
    @SerialName("end_time") val endTime: String? = null,
    val reason: String = "",
    @SerialName("clinical_notes") val clinicalNotes: String? = null,
    val status: String = "scheduled", // scheduled / completed / cancelled
)
