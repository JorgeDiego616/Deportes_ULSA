package com.ulsa.deportes.ui.teamsSection.teamsAdmin.viewmodel

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.ulsa.deportes.R
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.ApiErrorResponse
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.AssignCoachRequest
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.Coach
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.TeamRequest
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.TeamResponse
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.network.TeamsApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

data class TeamsAdminUiState(
    val teams: List<TeamResponse> = emptyList(),
    val coaches: List<Coach> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null, // el mensaje que me manda el servidor
    @StringRes val errorRes: Int? = null, // uno mío, cuando el servidor no manda nada
    val sessionExpired: Boolean = false
)

/** Estado de la pantalla para manejar equipos: cargar, guardar y borrar. */
class TeamsAdminViewModel(private val api: TeamsApi) : ViewModel() {

    private val _state = MutableStateFlow(TeamsAdminUiState())
    val state: StateFlow<TeamsAdminUiState> = _state.asStateFlow()

    init {
        loadTeams()
    }

    fun loadTeams() = execute { }

    /** Pido los entrenadores para la lista del formulario. Si falla, la lista sale vacía. */
    fun loadCoaches() {
        viewModelScope.launch {
            try {
                val coaches = api.getCoaches().sortedBy { it.name.lowercase() }
                _state.update { it.copy(coaches = coaches) }
            } catch (_: Exception) {
                _state.update { it.copy(coaches = emptyList()) }
            }
        }
    }

    /**
     * Sin id crea y con id edita. onSuccess lo uso para cerrar el formulario.
     * coachId es el entrenador que elegí (null = ninguno) y oldCoachId el que ya tenía.
     */
    fun saveTeam(
        id: String?,
        request: TeamRequest,
        coachId: String? = null,
        oldCoachId: String? = null,
        onSuccess: () -> Unit
    ) = execute {
        val saved = if (id == null) api.createTeam(request) else api.updateTeam(id, request)
        // Cierro el formulario ya, porque el equipo ya quedó guardado. Si falla el entrenador,
        // el error sale en la lista y no se crea el equipo dos veces al volver a guardar.
        onSuccess()

        // El entrenador va en otra ruta, y solo la llamo si cambió.
        if (coachId != oldCoachId) {
            if (coachId != null) {
                api.assignCoach(saved.teamId, AssignCoachRequest(coachId))
            } else {
                api.removeCoach(saved.teamId)
            }
        }
    }

    fun deleteTeam(id: String, onSuccess: () -> Unit = {}) = execute(onSuccess) {
        api.deleteTeam(id)
    }

    fun clearError() {
        _state.update { it.copy(error = null, errorRes = null) }
    }

    // Hago la acción y después vuelvo a pedir la lista, para ver lo que de verdad quedó en el servidor.
    private fun execute(onSuccess: () -> Unit = {}, action: suspend () -> Unit) {
        if (_state.value.isLoading) return // así no se guarda dos veces si toco rápido
        _state.update { it.copy(isLoading = true, error = null, errorRes = null) }

        viewModelScope.launch {
            try {
                action()
                onSuccess()
                _state.update { it.copy(teams = api.getTeams()) }
            } catch (e: HttpException) {
                when (e.code()) {
                    401 -> _state.update { it.copy(sessionExpired = true) }
                    403 -> _state.update { it.copy(errorRes = R.string.teams_admin_no_permission) }
                    // Los 500 no traen un mensaje que sirva.
                    in 500..599 -> _state.update { it.copy(errorRes = R.string.teams_admin_server_error) }
                    else -> {
                        val message = serverMessage(e)
                        _state.update {
                            if (message != null) it.copy(error = message)
                            else it.copy(errorRes = R.string.teams_admin_server_error)
                        }
                    }
                }
                // Si otra persona ya lo había borrado, recargo para que desaparezca de mi lista.
                if (e.code() == 404) refreshQuietly()
            } catch (e: IOException) {
                _state.update { it.copy(errorRes = R.string.error_no_connection) }
            } catch (e: Exception) {
                _state.update { it.copy(errorRes = R.string.teams_admin_server_error) }
            } finally {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }

    private suspend fun refreshQuietly() {
        try {
            val teams = api.getTeams()
            _state.update { it.copy(teams = teams) }
        } catch (_: Exception) {
            // Si tampoco se pudo, me quedo con el error que ya enseñé.
        }
    }

    // El servidor ya manda el mensaje listo para mostrarse.
    private fun serverMessage(e: HttpException): String? = try {
        Gson().fromJson(e.response()?.errorBody()?.string(), ApiErrorResponse::class.java)?.error?.message
    } catch (_: Exception) {
        null
    }

    class Factory(private val api: TeamsApi) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(TeamsAdminViewModel::class.java)) {
                return TeamsAdminViewModel(api) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
