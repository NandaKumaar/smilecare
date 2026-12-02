package com.class1c.smilecare.features.appointments.rescheduleappointment.presentation

sealed interface RescheduleAppointmentEvent {
    data class Load(val appointmentId: String) : RescheduleAppointmentEvent
    data class SelectDentist(val dentistId: String) : RescheduleAppointmentEvent
    data class SelectDate(val date: String) : RescheduleAppointmentEvent
    data class SelectTime(val time: String) : RescheduleAppointmentEvent
    data object SaveChanges : RescheduleAppointmentEvent
}
