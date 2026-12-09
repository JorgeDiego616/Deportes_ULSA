package com.ulsa.deportes.ui.users.viewmodel

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.ulsa.deportes.R
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.ApiErrorResponse
import com.ulsa.deportes.ui.users.model.AppUser
import com.ulsa.deportes.ui.users.model.COORDINATOR_ROLE
import com.ulsa.deportes.ui.users.model.Coordinator
import com.ulsa.deportes.ui.users.model.PermissionsRequest
import com.ulsa.deportes.ui.users.model.RoleRequest
import com.ulsa.deportes.ui.users.network.UsersApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

data class UsersUiState(
    val users: List<AppUser> = emptyList(),
    val roles: List<String> = emptyList(),
    val coordinators: Map<String, Coordinator> = emptyMap(), // por id de usuario
    val isLoading: Boolean = false,
    val error: String? = null, // el mensaje que me manda el servidor
    @StringRes val errorRes: Int? = null, // uno mío, cuando el servidor no manda nada
    val sessionExpired: Boolean = false
)

/** Estado de la pantalla Users, donde el ADMIN cambia roles y permisos. */
class UsersViewModel(private val api: UsersApi) : ViewModel() {

    private val _state = MutableStateFlow(UsersUiState())
    val state: StateFlow<UsersUiState> = _state.asStateFlow()

    fun load() = execute { fetchLists() }

    // Primero el rol y luego los permisos, porque solo un coordinador puede tenerlos.
    fun save(user: AppUser, role: String, sports: Boolean, academics: Boolean, onSuccess: () -> Unit) =
        execute(onSuccess) {
            if (role != user.role) {
                val updated = api.changeRole(user.userId, RoleRequest(role))
                _state.update { state ->
                    state.copy(
                        users = state.users.map { if (it.userId == updated.userId) updated else it },
                        coordinators = state.coordinators - user.userId // al cambiar de rol los pierde
                    )
                }
            }
            if (role == COORDINATOR_ROLE) {
                val updated = api.changePermissions(user.userId, PermissionsRequest(sports, academics))
                _state.update { it.copy(coordinators = it.coordinators + (user.userId to updated)) }
            }
        }

    fun clearError() {
        _state.update { it.copy(error = null, errorRes = null) }
    }

    private suspend fun fetchLists() {
        val users = api.getUsers()
        val roles = api.getRoles()
        val coordinators = api.getCoordinators().associateBy { it.coordinatorId }
        _state.update { it.copy(users = users, roles = roles, coordinators = coordinators) }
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
                // 404: alguien lo borró o ya no es coordinador; vuelvo a pedir la lista para ver lo real.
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
            fetchLists()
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

    class Factory(private val api: UsersApi) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(UsersViewModel::class.java)) {
                return UsersViewModel(api) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
