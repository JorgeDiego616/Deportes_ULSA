// Qué hace: carga los partidos y los equipos, y crea, edita, finaliza, corrige y borra partidos.
// Por qué lo creé: para que la vista solo dibuje y no sepa de Retrofit.
package com.ulsa.deportes.ui.matchesSection.matches.viewmodel

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.ulsa.deportes.R
import com.ulsa.deportes.ui.matchesSection.matches.model.MatchRequest
import com.ulsa.deportes.ui.matchesSection.matches.model.MatchResponse
import com.ulsa.deportes.ui.matchesSection.matches.model.ScoreRequest
import com.ulsa.deportes.ui.matchesSection.matches.network.MatchesApi
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.ApiErrorResponse
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.TeamResponse
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.network.TeamsApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException

data class MatchesListUiState(
    val matches: List<MatchResponse> = emptyList(),
    val teams: List<TeamResponse> = emptyList(),
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    // error es el mensaje que manda el servidor; errorRes es el mío cuando el servidor no manda nada.
    val error: String? = null,
    @StringRes val errorRes: Int? = null,
    val sessionExpired: Boolean = false
)

class MatchesListViewModel(
    private val api: MatchesApi,
    private val teamsApi: TeamsApi
) : ViewModel() {

    private val _state = MutableStateFlow(MatchesListUiState())
    val state: StateFlow<MatchesListUiState> = _state.asStateFlow()

    init { load() }

    fun load() = viewModelScope.launch {
        _state.update { it.copy(isLoading = true, error = null, errorRes = null) }
        try {
            _state.update { it.copy(matches = api.getMatches(), isLoading = false) }
        } catch (e: Exception) {
            _state.update { it.copy(isLoading = false) }
            showError(e)
        }
    }

    /** Los equipos solo los pido cuando un gestor abre el formulario. */
    fun loadTeams() = viewModelScope.launch {
        if (_state.value.teams.isNotEmpty()) return@launch
        try {
            _state.update { it.copy(teams = teamsApi.getTeams()) }
        } catch (e: Exception) {
            showError(e)
        }
    }

    /** matchId null = crear; si trae id = editar. */
    fun save(matchId: String?, request: MatchRequest, onDone: () -> Unit) =
        run(onDone) { if (matchId == null) api.createMatch(request) else api.updateMatch(matchId, request) }

    fun finish(matchId: String, score: ScoreRequest, onDone: () -> Unit) =
        run(onDone) { api.finishMatch(matchId, score) }

    fun correctScore(matchId: String, score: ScoreRequest, onDone: () -> Unit) =
        run(onDone) { api.correctScore(matchId, score) }

    fun delete(matchId: String) = viewModelScope.launch {
        try {
            api.deleteMatch(matchId)
            _state.update { s -> s.copy(matches = s.matches.filterNot { it.matchId == matchId }) }
        } catch (e: Exception) {
            showError(e)
            if (e is HttpException && e.code() == 404) load()
        }
    }

    fun clearError() = _state.update { it.copy(error = null, errorRes = null) }

    // Lo mismo para guardar, finalizar y corregir: pongo el partido que regresa en la lista.
    private fun run(onDone: () -> Unit, call: suspend () -> MatchResponse) = viewModelScope.launch {
        _state.update { it.copy(isSaving = true, error = null, errorRes = null) }
        try {
            val saved = call()
            _state.update { s ->
                val others = s.matches.filterNot { it.matchId == saved.matchId }
                s.copy(matches = (others + saved).sortedBy { it.startsAt }, isSaving = false)
            }
            onDone()
        } catch (e: Exception) {
            _state.update { it.copy(isSaving = false) }
            showError(e)
            // 404 o 409: lo que tengo en pantalla ya no es lo real.
            if (e is HttpException && (e.code() == 404 || e.code() == 409)) load()
        }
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

    class Factory(private val api: MatchesApi, private val teamsApi: TeamsApi) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = MatchesListViewModel(api, teamsApi) as T
    }
}
