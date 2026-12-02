package com.class1c.smilecare.data.repository

import com.class1c.smilecare.data.mapper.toDomain
import com.class1c.smilecare.data.remote.row.AppointmentRow
import com.class1c.smilecare.data.remote.row.AppointmentServiceRow
import com.class1c.smilecare.data.remote.row.JoinedAppointmentRow
import com.class1c.smilecare.domain.model.Appointment
import com.class1c.smilecare.domain.repository.AppointmentRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Supabase implementation backed by the `appointments` and `appointment_services` tables.
 */
@Singleton
class AppointmentRepositoryImpl @Inject constructor(
    private val supabase: SupabaseClient
) : AppointmentRepository {

    override suspend fun listAppointments(): List<Appointment> {
        return supabase.from(TABLE)
            .select(Columns.raw(JOINED_COLUMNS))
            .decodeList<JoinedAppointmentRow>()
            .map { it.toDomain() }
            .sortedWith(compareBy({ it.date }, { it.startTime }))
    }

    override suspend fun listAppointmentsForPatient(patientId: String): List<Appointment> {
        return supabase.from(TABLE).select(Columns.raw(JOINED_COLUMNS)) {
            filter { eq("patient_id", patientId) }
        }.decodeList<JoinedAppointmentRow>()
            .map { it.toDomain() }
            .sortedWith(compareBy({ it.date }, { it.startTime }))
    }

    override suspend fun listAppointmentsForDentist(dentistId: String): List<Appointment> {
        return supabase.from(TABLE).select(Columns.raw(JOINED_COLUMNS)) {
            filter { eq("dentist_id", dentistId) }
        }.decodeList<JoinedAppointmentRow>()
            .map { it.toDomain() }
            .sortedWith(compareBy({ it.date }, { it.startTime }))
    }

    override suspend fun getAppointmentById(appointmentId: String): Appointment? {
        return supabase.from(TABLE).select(Columns.raw(JOINED_COLUMNS)) {
            filter { eq("appointment_id", appointmentId) }
        }.decodeSingleOrNull<JoinedAppointmentRow>()?.toDomain()
    }

    override suspend fun listBookedSlots(fromDate: String, toDate: String): List<Appointment> {
        return supabase.from(TABLE).select {
            filter {
                gte("date", fromDate)
                lte("date", toDate)
                eq("status", "scheduled")
            }
        }.decodeList<AppointmentRow>()
            .map { it.toDomain() }
    }

    override suspend fun bookAppointment(appointment: Appointment, serviceId: String): String {
        val newId = generateAppointmentId()

        supabase.from(TABLE).insert(
            AppointmentRow(
                appointmentId = newId,
                patientId = appointment.patientID,
                dentistId = appointment.dentistID,
                date = appointment.date,
                startTime = appointment.startTime,
                reason = appointment.reason,
                status = "scheduled",
            )
        )
        // the service picked when booking. it gets replaced when the dentist completes the visit
        supabase.from(SERVICES_TABLE).insert(
            AppointmentServiceRow(appointmentId = newId, serviceId = serviceId)
        )
        return newId
    }

    override suspend fun rescheduleAppointment(
        appointmentId: String,
        dentistId: String,
        date: String,
        startTime: String
    ) {
        supabase.from(TABLE).update(
            {
                set("dentist_id", dentistId)
                set("date", date)
                set("start_time", startTime)
            }
        ) {
            filter { eq("appointment_id", appointmentId) }
        }
    }

    override suspend fun cancelAppointment(appointmentId: String) {
        // no rows are deleted, the appointment is only marked as cancelled
        supabase.from(TABLE).update(
            {
                set("status", "cancelled")
            }
        ) {
            filter { eq("appointment_id", appointmentId) }
        }
    }

    override suspend fun completeAppointment(
        appointmentId: String,
        serviceIds: List<String>,
        clinicalNotes: String,
        endTime: String
    ) {
        // replace the booked service with the services that were actually done
        supabase.from(SERVICES_TABLE).delete {
            filter { eq("appointment_id", appointmentId) }
        }
        supabase.from(SERVICES_TABLE).insert(
            serviceIds.map { AppointmentServiceRow(appointmentId = appointmentId, serviceId = it) }
        )

        supabase.from(TABLE).update(
            {
                set("status", "completed")
                set("end_time", endTime)
                set("clinical_notes", clinicalNotes)
            }
        ) {
            filter { eq("appointment_id", appointmentId) }
        }
    }

    // A00001, A00002, ... same idea as generateServiceId() in ServiceRepositoryImpl
    private suspend fun generateAppointmentId(): String {
        val lastId = supabase.from(TABLE).select {
            order("appointment_id", Order.DESCENDING)
            limit(1)
        }.decodeSingleOrNull<AppointmentRow>()?.appointmentId

        val next = lastId?.removePrefix("A")?.toIntOrNull()?.plus(1) ?: 1
        return "A%05d".format(next)
    }

    private companion object {
        const val TABLE = "appointments"
        const val SERVICES_TABLE = "appointment_services"

        // patients(users(name)) goes appointments -> patients -> users to get the patient name
        const val JOINED_COLUMNS = "appointment_id, patient_id, dentist_id, date, start_time, end_time, " +
            "reason, clinical_notes, status, " +
            "patients(users(name)), dentists(users(name)), " +
            "appointment_services(service_id, services(*))"
    }
}
