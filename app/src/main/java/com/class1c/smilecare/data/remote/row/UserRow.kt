package com.class1c.smilecare.data.remote.row

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Row shape for the users table. Defaults on every field keep partial decodes
// legal and mean inserts don't need to supply the soft-delete columns yet.
@Serializable
data class UserRow(
    // if variable names are different than the attribute names in supabase, use @SerialName
    // e.g. @SerialName(attribute name in supabase) val variableName: dataType
    @SerialName("user_id") val userId: String = "",
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val nric: String = "",
    @SerialName("phone_no") val phoneNo: String = "",
    @SerialName("date_of_birth") val dateOfBirth: String = "",
    val gender: String = "",
    val role: String = "",

    // Soft delete (DB columns added by the backend work):
    @SerialName("is_deleted") val isDeleted: Boolean = false,
    @SerialName("deleted_at") val deletedAt: String? = null
)
