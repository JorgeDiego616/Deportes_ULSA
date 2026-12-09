package com.ulsa.deportes.ui.qrSection.qrHome.viewmodel

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ulsa.deportes.R
import com.ulsa.deportes.ui.qrSection.qrHome.model.CapacityStatus
import com.ulsa.deportes.ui.qrSection.qrHome.model.CreateQrRequest
import com.ulsa.deportes.ui.qrSection.qrHome.model.CreateQrResponse
import com.ulsa.deportes.ui.qrSection.qrHome.model.EventRequest
import com.ulsa.deportes.ui.qrSection.qrHome.model.toQrResponse
import com.ulsa.deportes.ui.qrSection.qrHome.network.QrApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

sealed interface QrUiState {
    data object Idle : QrUiState
    data object Loading : QrUiState
    data class Success(val data: CreateQrResponse) : QrUiState
    data class Error(
        @StringRes val messageRes: Int,
        val formatArgs: List<Any> = emptyList()
    ) : QrUiState
}

/**
 * Estado y lógica de la pantalla de QR. Recibe la [QrApi] por constructor
 * (mock o real, según [com.ulsa.deportes.ui.qrSection.qrHome.network.QrDependencies]).
 */
class QrViewModel(private val api: QrApi) : ViewModel() {

    private val _state = MutableStateFlow<QrUiState>(QrUiState.Idle)
    val state: StateFlow<QrUiState> = _state.asStateFlow()

    private val _capacity = MutableStateFlow<CapacityStatus?>(null)
    val capacity: StateFlow<CapacityStatus?> = _capacity.asStateFlow()

    private var refreshJob: Job? = null

    fun createQr(request: CreateQrRequest) {
        viewModelScope.launch {
            _state.value = QrUiState.Loading
            try {
                val response = api.createQr(request)
                _state.value = QrUiState.Success(response)
                scheduleRefresh(request, response)
            } catch (e: IOException) {
                _state.value = QrUiState.Error(R.string.error_no_connection)
            } catch (e: HttpException) {
                _state.value = errorForCode(e.code())
            } catch (e: Exception) {
                _state.value = QrUiState.Error(R.string.error_creating_qr)
            }
        }
    }

    /** Crea el evento con su capacidad y su horario completos. */
    fun createEvent(request: EventRequest) {
        viewModelScope.launch {
            _state.value = QrUiState.Loading
            try {
                val event = try {
                    api.createEvent(request)
                } catch (e: HttpException) {
                    // 409 es que ya existe: sí se creó, pero se me fue el internet antes de la respuesta.
                    if (e.code() != 409) throw e
                    api.getEvent(request.eventId)
                }
                _state.value = QrUiState.Success(event.toQrResponse())
            } catch (e: IOException) {
                _state.value = QrUiState.Error(R.string.error_no_connection)
            } catch (e: HttpException) {
                _state.value = errorForCode(e.code())
            } catch (e: Exception) {
                _state.value = QrUiState.Error(R.string.error_creating_qr)
            }
        }
    }

    /** Edita un evento que ya existe. */
    fun updateEvent(request: CreateQrRequest) {
        viewModelScope.launch {
            _state.value = QrUiState.Loading
            try {
                // El servidor solo le da el código del QR al dueño. Lo reviso antes, porque si otra
                // persona manda la edición, el servidor la registra como asistente.
                if (api.getEvent(request.eventId).qrToken.isBlank()) {
                    _state.value = QrUiState.Error(R.string.error_event_not_owner)
                    return@launch
                }
                _state.value = QrUiState.Success(api.createQr(request))
            } catch (e: IOException) {
                _state.value = QrUiState.Error(R.string.error_no_connection)
            } catch (e: HttpException) {
                _state.value = errorForCode(e.code())
            } catch (e: Exception) {
                _state.value = QrUiState.Error(R.string.qr_toast_update_error)
            }
        }
    }

    // Cambio los códigos del servidor por mensajes que sí se entienden.
    private fun errorForCode(code: Int): QrUiState.Error = when (code) {
        400 -> QrUiState.Error(R.string.error_qr_invalid_data)
        401 -> QrUiState.Error(R.string.error_session_expired)
        403 -> QrUiState.Error(R.string.error_qr_no_permission)
        409 -> QrUiState.Error(R.string.error_qr_sold_out)
        else -> QrUiState.Error(R.string.error_server_code, listOf(code))
    }

    /**
     * Auto-renovación solo para pases dinámicos: si el backend manda refresh_at,
     * espera hasta ese instante y vuelve a pedir el QR. En modo estático
     * (refresh_at = null) no hace nada.
     */
    private fun scheduleRefresh(request: CreateQrRequest, response: CreateQrResponse) {
        refreshJob?.cancel()
        val refreshAt = response.qr.refreshAt ?: return
        refreshJob = viewModelScope.launch {
            val waitMs = refreshAt * 1000 - System.currentTimeMillis()
            if (waitMs > 0) delay(waitMs)
            createQr(request)
        }
    }

    fun loadCapacity(eventId: String) {
        viewModelScope.launch {
            runCatching { api.getCapacity(eventId) }
                .onSuccess { _capacity.value = it }
        }
    }

    override fun onCleared() {
        refreshJob?.cancel()
    }

    class Factory(private val api: QrApi) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(QrViewModel::class.java)) {
                return QrViewModel(api) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
