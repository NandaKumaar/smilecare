package com.class1c.smilecare.domain.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Opening hours and booking rules of the clinic.
 *
 * Mon - Sat, 9am - 5pm, lunch break 1pm - 2pm, closed on Sunday.
 * Every appointment is one hour long.
 *
 * Kept as plain Kotlin (no Supabase) so the double booking check can be unit tested.
 */
object ClinicSchedule {

    // start time of every one hour slot in a day
    val SLOTS: List<String> = listOf("09:00", "10:00", "11:00", "12:00", "14:00", "15:00", "16:00")

    // patients can book from today until 14 days later
    const val DAYS_AHEAD: Int = 14

    fun bookableDates(today: LocalDate): List<LocalDate> {
        return (0..DAYS_AHEAD)
            .map { today.plusDays(it.toLong()) }
            .filter { it.dayOfWeek != DayOfWeek.SUNDAY }
    }

    // "09:00" -> "10:00"
    fun endTimeOf(startTime: String): String {
        return LocalTime.parse(startTime).plusHours(1).toString()
    }

    fun hasStarted(date: String, startTime: String, now: LocalDateTime): Boolean {
        val slotStart = LocalDateTime.of(LocalDate.parse(date), LocalTime.parse(startTime))
        return !now.isBefore(slotStart)
    }

    // a dentist is busy if he already has a scheduled appointment at the same date and time.
    // ignoreAppointmentId is used when rescheduling, so the appointment does not clash with itself
    fun isDentistBusy(
        booked: List<Appointment>,
        dentistId: String,
        date: String,
        startTime: String,
        ignoreAppointmentId: String = "",
    ): Boolean {
        return booked.any {
            it.appointmentID != ignoreAppointmentId &&
                it.status == AppointmentStatus.SCHEDULED &&
                it.dentistID == dentistId &&
                it.date == date &&
                it.startTime == startTime
        }
    }

    // same idea for the patient, one patient cannot be in two appointments at once
    fun isPatientBusy(
        booked: List<Appointment>,
        patientId: String,
        date: String,
        startTime: String,
        ignoreAppointmentId: String = "",
    ): Boolean {
        return booked.any {
            it.appointmentID != ignoreAppointmentId &&
                it.status == AppointmentStatus.SCHEDULED &&
                it.patientID == patientId &&
                it.date == date &&
                it.startTime == startTime
        }
    }

    // returns the first dentist that is free in that slot, null if all of them are booked
    fun findFreeDentist(
        booked: List<Appointment>,
        dentistIds: List<String>,
        date: String,
        startTime: String,
        ignoreAppointmentId: String = "",
    ): String? {
        return dentistIds.firstOrNull { dentistId ->
            !isDentistBusy(booked, dentistId, date, startTime, ignoreAppointmentId)
        }
    }

    /**
     * Checks everything needed before saving a booking:
     * the slot is inside opening hours, it has not started yet,
     * the patient is free and at least one of the dentists is free.
     */
    fun isSlotAvailable(
        booked: List<Appointment>,
        dentistIds: List<String>,
        patientId: String,
        date: String,
        startTime: String,
        now: LocalDateTime,
        ignoreAppointmentId: String = "",
    ): Boolean {
        if (startTime !in SLOTS) return false
        if (LocalDate.parse(date) !in bookableDates(now.toLocalDate())) return false
        if (hasStarted(date, startTime, now)) return false
        if (patientId.isNotBlank() && isPatientBusy(booked, patientId, date, startTime, ignoreAppointmentId)) {
            return false
        }
        return findFreeDentist(booked, dentistIds, date, startTime, ignoreAppointmentId) != null
    }

    // goes through every day and slot in order and returns the earliest free ones
    fun findOpenSlots(
        booked: List<Appointment>,
        dentistIds: List<String>,
        patientId: String,
        now: LocalDateTime,
        limit: Int,
    ): List<OpenSlot> {
        val result = mutableListOf<OpenSlot>()
        for (date in bookableDates(now.toLocalDate())) {
            for (slot in SLOTS) {
                if (result.size >= limit) return result

                val dateText = date.toString()
                if (isSlotAvailable(booked, dentistIds, patientId, dateText, slot, now)) {
                    val dentistId = findFreeDentist(booked, dentistIds, dateText, slot) ?: continue
                    result.add(OpenSlot(date = dateText, startTime = slot, dentistId = dentistId))
                }
            }
        }
        return result
    }
}

/** A free slot found by [ClinicSchedule.findOpenSlots]. */
data class OpenSlot(
    val date: String,
    val startTime: String,
    val dentistId: String,
)
