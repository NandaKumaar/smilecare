package com.class1c.smilecare.data.mapper

import com.class1c.smilecare.data.remote.row.AppointmentRow
import com.class1c.smilecare.data.remote.row.JoinedAppointmentRow
import com.class1c.smilecare.data.remote.row.ServiceRow
import com.class1c.smilecare.domain.model.Appointment
import com.class1c.smilecare.domain.model.AppointmentStatus
import com.class1c.smilecare.domain.model.Service

/**
 * Data -> domain mapping for appointments.
 * Supabase returns time as "09:00:00" so only the first 5 characters (HH:mm) are kept.
 */
fun AppointmentRow.toDomain(): Appointment = Appointment(
    appointmentID = appointmentId,
    patientID = patientId,
    dentistID = dentistId,
    date = date,
    startTime = startTime.take(5),
    endTime = endTime?.take(5),
    reason = reason,
    status = statusFromText(status),
    clinicalNotes = clinicalNotes,
)

fun JoinedAppointmentRow.toDomain(): Appointment = Appointment(
    appointmentID = appointmentId,
    patientID = patientId,
    dentistID = dentistId,
    date = date,
    startTime = startTime.take(5),
    endTime = endTime?.take(5),
    reason = reason,
    status = statusFromText(status),
    clinicalNotes = clinicalNotes,
    patientName = patients?.users?.name ?: "",
    dentistName = dentists?.users?.name ?: "",
    services = appointmentServices.mapNotNull { it.services?.toDomain() },
)

fun ServiceRow.toDomain(): Service = Service(
    serviceID = serviceID,
    serviceName = serviceName,
    description = description,
    price = price,
    modifiedDate = modifiedDate,
    isActive = isActive,
    duration = duration,
)

// "scheduled" in supabase -> AppointmentStatus.SCHEDULED
private fun statusFromText(status: String): AppointmentStatus {
    return AppointmentStatus.entries.firstOrNull { it.name.equals(status, ignoreCase = true) }
        ?: AppointmentStatus.SCHEDULED
}
