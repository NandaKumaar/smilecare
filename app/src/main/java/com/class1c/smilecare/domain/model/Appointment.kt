package com.class1c.smilecare.domain.model

/**
 * Core business model. Pure Kotlin: no Android, no network/database types.
 * This is the single source of truth for what an appointment *is*.
 */
data class Appointment(
    val appointmentID: String, // A00001
    val patientID: String, // foreign key, use reference (patients.user_id)
    val dentistID: String, // foreign key, use reference (dentists.user_id)
    val date: String, // yyyy-MM-dd
    val startTime: String, // HH:mm
    val endTime: String?, // nullable. endTime to be filled in after appointment
    val reason: String,
    val status: AppointmentStatus,
    val clinicalNotes: String? = null, // written by the dentist when completing

    // not columns of the appointments table. these come from the joined tables
    // so the screens can show names instead of ids
    val patientName: String = "",
    val dentistName: String = "",
    val services: List<Service> = emptyList(),
)

enum class AppointmentStatus {
    SCHEDULED,
    COMPLETED,
    CANCELLED,
}
