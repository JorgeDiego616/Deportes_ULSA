// Qué hace: carga las tarjetas, las crea, edita y borra, y quita de la pantalla las que expiran.
// Por qué lo creé: para que la vista solo dibuje y no sepa de Retrofit.
package com.ulsa.deportes.ui.newsSection.newsCards.viewmodel

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.ulsa.deportes.R
import com.ulsa.deportes.ui.newsSection.newsCards.model.NewsCardRequest
import com.ulsa.deportes.ui.newsSection.newsCards.model.NewsCardResponse
import com.ulsa.deportes.ui.newsSection.newsCards.network.NewsCardsApi
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.ApiErrorResponse
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.time.Instant

data class NewsCardsUiState(
    val cards: List<NewsCardResponse> = emptyList(),
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    // error es el mensaje que manda el servidor; errorRes es el mío cuando el servidor no manda nada.
    val error: String? = null,
    @StringRes val errorRes: Int? = null,
    val sessionExpired: Boolean = false
)

class NewsCardsViewModel(private val api: NewsCardsApi) : ViewModel() {

    private val _state = MutableStateFlow(NewsCardsUiState())
    val state: StateFlow<NewsCardsUiState> = _state.asStateFlow()

    init {
        load()
        // Cada 30 segundos quito las que ya expiraron, sin volver a pedir la lista.
        viewModelScope.launch {
            while (isActive) {
                delay(30_000)
                removeExpired()
            }
        }
    }

    fun load() = viewModelScope.launch {
        _state.update { it.copy(isLoading = true, error = null, errorRes = null) }
        try {
            val cards = api.getCards()
            _state.update { it.copy(cards = cards, isLoading = false) }
            removeExpired()
        } catch (e: Exception) {
            _state.update { it.copy(isLoading = false) }
            showError(e)
        }
    }

    /** cardId null = crear; si trae id = editar. onDone cierra el formulario si salió bien. */
    fun save(cardId: String?, request: NewsCardRequest, onDone: () -> Unit) = viewModelScope.launch {
        _state.update { it.copy(isSaving = true, error = null, errorRes = null) }
        try {
            val saved = if (cardId == null) api.createCard(request) else api.updateCard(cardId, request)
            _state.update { state ->
                val others = state.cards.filterNot { it.cardId == saved.cardId }
                // La más nueva arriba, igual que las manda el servidor.
                state.copy(cards = (others + saved).sortedByDescending { it.createdAt }, isSaving = false)
            }
            onDone()
        } catch (e: Exception) {
            _state.update { it.copy(isSaving = false) }
            showError(e)
            // 404 o 409: la lista que tengo ya no es la real.
            if (e is HttpException && (e.code() == 404 || e.code() == 409)) load()
        }
    }

    fun delete(cardId: String) = viewModelScope.launch {
        try {
            api.deleteCard(cardId)
            _state.update { state -> state.copy(cards = state.cards.filterNot { it.cardId == cardId }) }
        } catch (e: Exception) {
            showError(e)
            if (e is HttpException && e.code() == 404) load()
        }
    }

    fun clearError() = _state.update { it.copy(error = null, errorRes = null) }

    private fun removeExpired() {
        val now = Instant.now()
        _state.update { state -> state.copy(cards = state.cards.filter { it.isActiveAt(now) }) }
    }

    // Igual que en TeamsAdminViewModel: 401 me saca al login y si no hay mensaje uso uno mío.
    private fun showError(e: Exception) {
        if (e is HttpException) {
            if (e.code() == 401) {
                _state.update { it.copy(sessionExpired = true) }
                return
            }
            val message = if (e.code() in 500..599) null else serverMessage(e)
            _state.update {
                if (message != null) it.copy(error = message) else it.copy(errorRes = R.string.teams_admin_server_error)
            }
        } else {
            _state.update { it.copy(errorRes = R.string.error_no_connection) }
        }
    }

    private fun serverMessage(e: HttpException): String? = try {
        Gson().fromJson(e.response()?.errorBody()?.string(), ApiErrorResponse::class.java)?.error?.message
    } catch (_: Exception) {
        null
    }

    class Factory(private val api: NewsCardsApi) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = NewsCardsViewModel(api) as T
    }
}
