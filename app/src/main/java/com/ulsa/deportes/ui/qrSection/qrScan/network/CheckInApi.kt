package com.ulsa.deportes.ui.qrSection.qrScan.network

import com.ulsa.deportes.ui.qrSection.qrHome.model.EventResponse
import com.ulsa.deportes.ui.qrSection.qrScan.model.CheckInRequest
import com.ulsa.deportes.ui.qrSection.qrScan.model.CheckInResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

/** Las llamadas del escáner. Las puse aparte para no revolverlas con las de crear QR. */
interface CheckInApi {
    @GET("events")
    suspend fun getEvents(): List<EventResponse>

    @POST("events/{eventId}/check-in")
    suspend fun checkIn(@Path("eventId") eventId: String, @Body request: CheckInRequest): CheckInResponse
}
