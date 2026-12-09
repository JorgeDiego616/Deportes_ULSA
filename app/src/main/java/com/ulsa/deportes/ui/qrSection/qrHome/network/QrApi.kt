package com.ulsa.deportes.ui.qrSection.qrHome.network

import com.ulsa.deportes.ApiConfig
import com.ulsa.deportes.ui.qrSection.qrHome.model.CapacityStatus
import com.ulsa.deportes.ui.qrSection.qrHome.model.CreateQrRequest
import com.ulsa.deportes.ui.qrSection.qrHome.model.CreateQrResponse
import com.ulsa.deportes.ui.qrSection.qrHome.model.EventRequest
import com.ulsa.deportes.ui.qrSection.qrHome.model.EventResponse
import com.ulsa.deportes.ui.qrSection.qrScan.network.CheckInApi
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

/**
 * Contrato de red del módulo de QR.
 *
 * Mi backend ya tiene estas rutas REST en el gateway, así que las uso directo.
 * Si quiero probar sin internet, [QrDependencies.USE_MOCK] me da datos simulados.
 */
interface QrApi {
    @POST("qr")
    suspend fun createQr(@Body request: CreateQrRequest): CreateQrResponse

    // Con esta ruta creo el evento, porque "qr" no me deja mandar la capacidad ni la hora de fin.
    @POST("events")
    suspend fun createEvent(@Body request: EventRequest): EventResponse

    @GET("events/{eventId}")
    suspend fun getEvent(@Path("eventId") eventId: String): EventResponse

    @GET("events/{eventId}/capacity")
    suspend fun getCapacity(@Path("eventId") eventId: String): CapacityStatus
}

/**
 * Cliente Retrofit real, apuntando al MISMO servidor que el login. Adjunta el token de sesión del login como
 * Authorization: Bearer, leyéndolo de [com.ulsa.deportes.ui.auth.data.SessionPreferences].
 */
object QrApiClient {

    fun create(sessionToken: () -> String?): QrApi =
        retrofit(sessionToken).create(QrApi::class.java)

    /** La del escáner; usa la misma dirección y el mismo token. */
    fun createCheckIn(sessionToken: () -> String?): CheckInApi =
        retrofit(sessionToken).create(CheckInApi::class.java)

    // Lo separé para no repetir esta configuración en las dos.
    private fun retrofit(sessionToken: () -> String?): Retrofit {
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val token = sessionToken()
                val request = chain.request().newBuilder().apply {
                    if (!token.isNullOrBlank()) {
                        addHeader("Authorization", "Bearer $token")
                    }
                }.build()
                chain.proceed(request)
            }
            .build()

        return Retrofit.Builder()
            // Uso la misma dirección que el login, así solo la cambio en ApiConfig.
            .baseUrl(ApiConfig.gatewayUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
}
