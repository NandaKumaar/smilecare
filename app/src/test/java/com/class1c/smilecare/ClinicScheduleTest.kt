package com.class1c.smilecare

import com.class1c.smilecare.domain.model.Appointment
import com.class1c.smilecare.domain.model.AppointmentStatus
import com.class1c.smilecare.domain.model.ClinicSchedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Test cases for the appointment conflict check (report objective 1:
 * the system must reject 100% of bookings for an occupied slot).
 */
class ClinicScheduleTest {

    // Monday 7 Dec 2026, 8am. used as "now" so the tests do not depend on the real date
    private val now = LocalDateTime.of(2026, 12, 7, 8, 0)
    private val today = "2026-12-07"

    private fun appointment(
        id: String,
        patient: String,
        dentist: String,
        date: String = today,
        time: String = "10:00",
        status: AppointmentStatus = AppointmentStatus.SCHEDULED,
    ) = Appointment(
        appointmentID = id,
        patientID = patient,
        dentistID = dentist,
        date = date,
        startTime = time,
        endTime = null,
        reason = "",
        status = status,
    )

    @Test
    fun freeSlot_isAvailable() {
        val available = ClinicSchedule.isSlotAvailable(emptyList(), listOf("D1"), "P1", today, "10:00", now)
        assertTrue(available)
    }

    @Test
    fun sameDentistSameSlot_isRejected() {
        val booked = listOf(appointment("A00001", patient = "P1", dentist = "D1"))
        val available = ClinicSchedule.isSlotAvailable(booked, listOf("D1"), "P2", today, "10:00", now)
        assertFalse(available)
    }

    @Test
    fun samePatientSameSlot_isRejectedEvenWithAnotherDentist() {
        val booked = listOf(appointment("A00001", patient = "P1", dentist = "D1"))
        val available = ClinicSchedule.isSlotAvailable(booked, listOf("D2"), "P1", today, "10:00", now)
        assertFalse(available)
    }

    @Test
    fun cancelledAppointment_freesTheSlot() {
        val booked = listOf(appointment("A00001", "P1", "D1", status = AppointmentStatus.CANCELLED))
        val available = ClinicSchedule.isSlotAvailable(booked, listOf("D1"), "P2", today, "10:00", now)
        assertTrue(available)
    }

    @Test
    fun anyDentist_picksTheDentistThatIsFree() {
        val booked = listOf(appointment("A00001", "P1", "D1"))
        val dentist = ClinicSchedule.findFreeDentist(booked, listOf("D1", "D2"), today, "10:00")
        assertEquals("D2", dentist)
    }

    @Test
    fun allDentistsBooked_noDentistReturned() {
        val booked = listOf(
            appointment("A00001", "P1", "D1"),
            appointment("A00002", "P2", "D2"),
        )
        assertNull(ClinicSchedule.findFreeDentist(booked, listOf("D1", "D2"), today, "10:00"))
        assertFalse(ClinicSchedule.isSlotAvailable(booked, listOf("D1", "D2"), "P3", today, "10:00", now))
    }

    @Test
    fun slotThatAlreadyStarted_isRejected() {
        val lateMorning = LocalDateTime.of(2026, 12, 7, 10, 30)
        assertFalse(ClinicSchedule.isSlotAvailable(emptyList(), listOf("D1"), "P1", today, "10:00", lateMorning))
        assertTrue(ClinicSchedule.isSlotAvailable(emptyList(), listOf("D1"), "P1", today, "11:00", lateMorning))
    }

    @Test
    fun lunchBreakAndAfterHours_areRejected() {
        assertFalse(ClinicSchedule.isSlotAvailable(emptyList(), listOf("D1"), "P1", today, "13:00", now))
        assertFalse(ClinicSchedule.isSlotAvailable(emptyList(), listOf("D1"), "P1", today, "17:00", now))
    }

    @Test
    fun sunday_andMoreThan14DaysAhead_areRejected() {
        val sunday = "2026-12-13"
        val tooFar = "2026-12-22"
        assertFalse(ClinicSchedule.isSlotAvailable(emptyList(), listOf("D1"), "P1", sunday, "10:00", now))
        assertFalse(ClinicSchedule.isSlotAvailable(emptyList(), listOf("D1"), "P1", tooFar, "10:00", now))
    }

    @Test
    fun bookableDates_skipSundays() {
        val dates = ClinicSchedule.bookableDates(LocalDate.of(2026, 12, 7))
        assertTrue(dates.none { it.dayOfWeek == DayOfWeek.SUNDAY })
        assertEquals(LocalDate.of(2026, 12, 7), dates.first())
        assertEquals(LocalDate.of(2026, 12, 21), dates.last())
    }

    @Test
    fun reschedule_doesNotClashWithItself() {
        val booked = listOf(appointment("A00001", "P1", "D1"))
        val available = ClinicSchedule.isSlotAvailable(
            booked, listOf("D1"), "P1", today, "10:00", now, ignoreAppointmentId = "A00001"
        )
        assertTrue(available)
    }

    @Test
    fun findOpenSlots_returnsEarliestFreeSlots() {
        val booked = listOf(appointment("A00001", "P2", "D1", time = "09:00"))
        val slots = ClinicSchedule.findOpenSlots(booked, listOf("D1"), "P1", now, limit = 2)
        assertEquals(2, slots.size)
        assertEquals("10:00", slots[0].startTime) // 9am is taken
        assertEquals("11:00", slots[1].startTime)
    }

    @Test
    fun endTime_isOneHourLater() {
        assertEquals("10:00", ClinicSchedule.endTimeOf("09:00"))
        assertEquals("17:00", ClinicSchedule.endTimeOf("16:00"))
    }
}
