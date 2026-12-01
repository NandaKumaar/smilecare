package com.class1c.smilecare.domain.repository

import com.class1c.smilecare.domain.model.Appointment

/**
 * The domain owns this contract. The data layer implements it, features depend on it.
 * Depending on the interface (not the implementation) is what keeps a single source of truth.
 */
interface AppointmentRepository {
    // nurse sees every appointment
    suspend fun listAppointments(): List<Appointment>

    suspend fun listAppointmentsForPatient(patientId: String): List<Appointment>

    suspend fun listAppointmentsForDentist(dentistId: String): List<Appointment>

    suspend fun getAppointmentById(appointmentId: String): Appointment?

    // only scheduled appointments between the two dates (yyyy-MM-dd), used for the double booking check
    suspend fun listBookedSlots(fromDate: String, toDate: String): List<Appointment>

    suspend fun bookAppointment(appointment: Appointment, serviceId: String): String // returns the new appointmentID

    suspend fun rescheduleAppointment(appointmentId: String, dentistId: String, date: String, startTime: String)

    suspend fun cancelAppointment(appointmentId: String)

    suspend fun completeAppointment(
        appointmentId: String,
        serviceIds: List<String>,
        clinicalNotes: String,
        endTime: String,
    )
}
