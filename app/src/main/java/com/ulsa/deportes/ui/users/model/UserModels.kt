package com.ulsa.deportes.ui.users.model

import com.google.gson.annotations.SerializedName

// Los roles que reviso en la app. Van como los manda el servidor.
const val ADMIN_ROLE = "ADMIN"
const val COORDINATOR_ROLE = "COORDINADOR"

/** Un usuario de la lista. user_id es el id de la cuenta y student_id la matrícula. */
data class AppUser(
    @SerializedName("user_id") val userId: String,
    @SerializedName("student_id") val studentId: String,
    val name: String,
    val role: String
)

data class RoleRequest(val role: String)

/** Un coordinador con lo que puede manejar. coordinator_id es el mismo id que user_id. */
data class Coordinator(
    @SerializedName("coordinator_id") val coordinatorId: String,
    val name: String,
    val sports: Boolean,
    val academics: Boolean
)

// Siempre mando los dos; el servidor no adivina el que falte.
data class PermissionsRequest(val sports: Boolean, val academics: Boolean)
