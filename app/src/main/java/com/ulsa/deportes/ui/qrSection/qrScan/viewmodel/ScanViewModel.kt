package com.ulsa.deportes.ui.qrSection.qrScan.viewmodel

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.ulsa.deportes.R
import com.ulsa.deportes.ui.qrSection.qrHome.model.EventResponse
import com.ulsa.deportes.ui.qrSection.qrScan.model.CheckInErrorResponse
import com.ulsa.deportes.ui.qrSection.qrScan.model.CheckInRequest
import com.ulsa.deportes.ui.qrSection.qrScan.model.CheckInResponse
import com.ulsa.deportes.ui.qrSection.qrScan.network.CheckInApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

/** Lo que puede pasar al escanear un pase. */
sealed interface ScanResult {
    /** Verde: sí puede pasar. */
    data class Accepted(val data: CheckInResponse) : ScanResult

    /** Rojo: no puede pasar. Si el servidor no explicó por qué, message es null. */
    data class Rejected(val message: String?) : ScanResult

    /** Naranja: no lo pude revisar, pero eso no significa que el pase esté mal. */
    data class Failed(@StringRes val messageRes: Int) : ScanResult
}

data class ScanUiState(
    val events: List<EventResponse> = emptyList(),
    val isLoadingEvents: Boolean = false,
    val eventsLoaded: Boolean = false, // para no decir "no hay eventos" antes de que lleguen
    @StringRes val eventsError: Int? = null,
    val isChecking: Boolean = false,
    val result: ScanResult? = null,
    val sessionExpired: Boolean = false
)

/** Estado y lógica del escáner: pide los eventos y revisa los pases con el servidor. */
class ScanViewModel(private val api: CheckInApi) : ViewModel() {

    private val _state = MutableStateFlow(ScanUiState())
    val state: StateFlow<ScanUiState> = _state.asStateFlow()

    fun loadEvents() {
        if (_state.value.isLoadingEvents) return
        _state.update { it.copy(isLoadingEvents = true, eventsError = null) }
        viewModelScope.launch {
            try {
                // El servidor solo me da el qr_token de los eventos que sí puedo escanear.
                val events = api.getEvents().filter { it.qrToken.isNotBlank() }
                _state.update { it.copy(events = events, eventsLoaded = true) }
            } catch (e: IOException) {
                _state.update { it.copy(eventsError = R.string.error_no_connection) }
            } catch (e: HttpException) {
                if (e.code() == 401) {
                    _state.update { it.copy(sessionExpired = true) }
                } else {
                    _state.update { it.copy(eventsError = R.string.error_server) }
                }
            } catch (e: Exception) {
                _state.update { it.copy(eventsError = R.string.error_server) }
            } finally {
                _state.update { it.copy(isLoadingEvents = false) }
            }
        }
    }

    fun checkIn(eventId: String, qrToken: String) {
        // Así no mando dos veces el mismo pase, porque la segunda saldría como ya usado.
        if (_state.value.isChecking) return
        _state.update { it.copy(isChecking = true, result = null) }
        viewModelScope.launch {
            try {
                val data = api.checkIn(eventId, CheckInRequest(qrToken))
                _state.update { it.copy(result = ScanResult.Accepted(data)) }
            } catch (e: IOException) {
                _state.update { it.copy(result = ScanResult.Failed(R.string.error_no_connection)) }
            } catch (e: HttpException) {
                when (e.code()) {
                    401 -> _state.update { it.copy(sessionExpired = true) }
                    403 -> _state.update { it.copy(result = ScanResult.Failed(R.string.scan_error_not_owner)) }
                    // Con estos códigos el servidor sí revisó el pase y no lo aceptó.
                    400, 404, 409 -> _state.update { it.copy(result = ScanResult.Rejected(serverMessage(e))) }
                    else -> _state.update { it.copy(result = ScanResult.Failed(R.string.error_server)) }
                }
            } catch (e: Exception) {
                _state.update { it.copy(result = ScanResult.Failed(R.string.error_server)) }
            } finally {
                _state.update { it.copy(isChecking = false) }
            }
        }
    }

    fun clearResult() {
        _state.update { it.copy(result = null) }
    }

    // El servidor ya me manda la razón lista, así que solo la muestro.
    private fun serverMessage(e: HttpException): String? = try {
        Gson().fromJson(e.response()?.errorBody()?.string(), CheckInErrorResponse::class.java)?.error?.message
    } catch (_: Exception) {
        null
    }

    class Factory(private val api: CheckInApi) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ScanViewModel::class.java)) {
                return ScanViewModel(api) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
