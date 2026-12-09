package com.ulsa.deportes.ui.teamsSection.enrollment.viewmodel

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.ulsa.deportes.R
import com.ulsa.deportes.ui.teamsSection.enrollment.model.CapacityRequest
import com.ulsa.deportes.ui.teamsSection.enrollment.model.Career
import com.ulsa.deportes.ui.teamsSection.enrollment.model.EnrollmentRequest
import com.ulsa.deportes.ui.teamsSection.enrollment.model.EnrollmentResponse
import com.ulsa.deportes.ui.teamsSection.enrollment.network.EnrollmentApi
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.ApiErrorResponse
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.TeamResponse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

data class TeamDetailUiState(
    val team: TeamResponse? = null,
    val careers: List<Career> = emptyList(),
    val enrolled: List<EnrollmentResponse>? = null, // null = todavía no los pido
    val isLoading: Boolean = false,
    val error: String? = null, // el mensaje que me manda el servidor
    @StringRes val errorRes: Int? = null, // uno mío, cuando el servidor no manda nada
    val sessionExpired: Boolean = false
)

/** Estado del detalle de un equipo. Lo comparten el detalle y el formulario de inscripción. */
class TeamDetailViewModel(
    private val api: EnrollmentApi,
    private val teamId: String
) : ViewModel() {

    private val _state = MutableStateFlow(TeamDetailUiState())
    val state: StateFlow<TeamDetailUiState> = _state.asStateFlow()

    init {
        loadTeam()
    }

    fun loadTeam() = execute { setTeam(api.getTeam(teamId)) }

    // ---- Estudiante ----

    /** Las carreras para la lista del formulario. Si falla, la lista se queda vacía. */
    fun loadCareers() {
        viewModelScope.launch {
            try {
                val careers = api.getCareers().sortedBy { it.name.lowercase() }
                _state.update { it.copy(careers = careers) }
            } catch (_: Exception) {
                _state.update { it.copy(careers = emptyList()) }
            }
        }
    }

    fun enroll(request: EnrollmentRequest, onSuccess: () -> Unit) = execute(onSuccess) {
        // El servidor me regresa el equipo ya con el lugar ocupado, así no lo vuelvo a pedir.
        val team = api.enroll(teamId, request).team
        if (team != null) setTeam(team) else setTeam(api.getTeam(teamId))
    }

    fun dropOut() = execute { setTeam(api.dropOut(teamId)) }

    // ---- Encargados ----

    /** La lista tiene datos personales, por eso solo la pido cuando tocan el botón. */
    fun loadEnrolled() = execute {
        val enrolled = api.getEnrolled(teamId)
        _state.update { it.copy(enrolled = enrolled) }
    }

    fun hideEnrolled() {
        _state.update { it.copy(enrolled = null) }
    }

    fun updateCapacity(capacity: Int, onSuccess: () -> Unit) = execute(onSuccess) {
        setTeam(api.updateCapacity(teamId, CapacityRequest(capacity)))
    }

    fun clearError() {
        _state.update { it.copy(error = null, errorRes = null) }
    }

    private fun setTeam(team: TeamResponse) {
        _state.update { it.copy(team = team) }
    }

    private fun execute(onSuccess: () -> Unit = {}, action: suspend () -> Unit) {
        if (_state.value.isLoading) return // así no se manda dos veces si toco rápido
        _state.update { it.copy(isLoading = true, error = null, errorRes = null) }

        viewModelScope.launch {
            try {
                action()
                onSuccess()
            } catch (e: HttpException) {
                when (e.code()) {
                    401 -> _state.update { it.copy(sessionExpired = true) }
                    in 500..599 -> _state.update { it.copy(errorRes = R.string.teams_admin_server_error) }
                    else -> {
                        val message = serverMessage(e)
                        _state.update {
                            if (message != null) it.copy(error = message)
                            else it.copy(errorRes = R.string.teams_admin_server_error)
                        }
                    }
                }
                // 409: el equipo cambió mientras tanto (se llenó o ya estaba inscrito), así que lo vuelvo a pedir.
                if (e.code() == 409) refreshQuietly()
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
            setTeam(api.getTeam(teamId))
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

    class Factory(private val api: EnrollmentApi, private val teamId: String) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(TeamDetailViewModel::class.java)) {
                return TeamDetailViewModel(api, teamId) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
