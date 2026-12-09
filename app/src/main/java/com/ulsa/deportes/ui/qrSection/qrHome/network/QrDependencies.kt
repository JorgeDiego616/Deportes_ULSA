package com.ulsa.deportes.ui.qrSection.qrHome.network

import android.content.Context
import com.ulsa.deportes.ui.auth.data.SessionPreferences
import com.ulsa.deportes.ui.qrSection.qrScan.network.CheckInApi

/**
 * Punto único para construir la implementación de [QrApi].
 *
 * El cliente real usa la URL de ApiConfig y el token de sesión del login.
 */
object QrDependencies {

    /** Lo puse en false para usar los QR reales de Azure. Con true vuelven los simulados. */
    const val USE_MOCK = false

    /** El escáner siempre usa el servidor, porque es el que sabe si un pase es válido. */
    fun createCheckInApi(context: Context): CheckInApi {
        val appContext = context.applicationContext
        return QrApiClient.createCheckIn { SessionPreferences(appContext).accessToken() }
    }

    fun createApi(context: Context): QrApi =
        if (USE_MOCK) {
            MockQrApi()
        } else {
            val appContext = context.applicationContext
            QrApiClient.create { SessionPreferences(appContext).accessToken() }
        }
}
