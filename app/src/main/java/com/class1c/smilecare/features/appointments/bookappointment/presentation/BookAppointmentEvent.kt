package com.class1c.smilecare.features.appointments.bookappointment.presentation

sealed interface BookAppointmentEvent {
    data class SelectPatient(val patientId: String) : BookAppointmentEvent
    data class SelectService(val serviceId: String) : BookAppointmentEvent
    data class SelectDentist(val dentistId: String) : BookAppointmentEvent
    data class UpdateReason(val reason: String) : BookAppointmentEvent
    data class SelectDate(val date: String) : BookAppointmentEvent
    data class SelectTime(val time: String) : BookAppointmentEvent
    data object NextStep : BookAppointmentEvent
    data object PreviousStep : BookAppointmentEvent
    data object ConfirmBooking : BookAppointmentEvent
}
