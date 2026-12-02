package com.class1c.smilecare.data.remote.row

import kotlinx.serialization.Serializable

// patients(users(name)) and dentists(users(name)) both come back in this shape
@Serializable
data class EmbedAppointmentPerson(
    val users: EmbedUserName? = null,
)

@Serializable
data class EmbedUserName(
    val name: String,
)
