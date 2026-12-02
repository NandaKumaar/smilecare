package com.class1c.smilecare.features.appointments.bookappointment.presentation

import com.class1c.smilecare.domain.model.Appointment
import com.class1c.smilecare.domain.model.Service
import com.class1c.smilecare.domain.model.user.Dentist
import com.class1c.smilecare.domain.model.user.Patient

// used as the dentist id when the patient picks "Any available dentist"
const val ANY_DENTIST: String = "any"

data class BookAppointmentUIState(
    val step: Int = 1, // 1 = service & dentist, 2 = date & time, 3 = review

    // data for the choices
    val services: List<Service> = emptyList(),
    val dentists: List<Dentist> = emptyList(),
    val patients: List<Patient> = emptyList(), // only loaded for the nurse
    val isNurse: Boolean = false,

    // what the user picked
    val selectedPatientId: String = "",
    val selectedServiceId: String = "",
    val selectedDentistId: String = ANY_DENTIST,
    val reason: String = "",
    val selectedDate: String = "", // yyyy-MM-dd
    val selectedTime: String = "", // HH:mm

    // scheduled appointments on the selected date, used to grey out full slots
    val bookedSlots: List<Appointment> = emptyList(),

    val isLoading: Boolean = false,
    val isLoadingSlots: Boolean = false,
    val isSaving: Boolean = false,
    val bookedAppointmentId: String? = null, // set after booking succeeds
    val errorMessage: String? = null,

    // errors:
    val invalidPatient: String? = null,
    val invalidService: String? = null,
    val invalidReason: String? = null,
    val invalidDate: String? = null,
    val invalidTime: String? = null,
)
