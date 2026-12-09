package com.ulsa.deportes.ui.qrSection.qrScan.model

import com.google.gson.annotations.SerializedName

/** Lo que mando: el código que leyó la cámara. */
data class CheckInRequest(@SerializedName("qr_token") val qrToken: String)

/** Lo que me regresa el servidor cuando la persona sí puede pasar. */
data class CheckInResponse(
    @SerializedName("registration_id") val registrationId: String,
    @SerializedName("attendee_name") val attendeeName: String,
    @SerializedName("checked_in_at") val checkedInAt: String, // viene en hora UTC
    val gate: String
)

/** Los errores del servidor llegan así: { "error": { "code", "message" } } */
data class CheckInErrorResponse(val error: CheckInError?)

data class CheckInError(val code: String?, val message: String?)
