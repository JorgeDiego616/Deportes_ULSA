package com.ulsa.deportes.ui.auth.domain

import android.app.Application
import com.ulsa.deportes.R
import com.ulsa.deportes.ui.auth.data.SessionPreferences
import com.ulsa.deportes.ui.auth.model.GraphQLRequest
import com.ulsa.deportes.ui.auth.model.UserDto
import com.ulsa.deportes.ui.auth.network.AuthRetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class AuthRepositoryImpl(private val application: Application) : AuthRepository {

    private val session = SessionPreferences(application)
    private val authService = AuthRetrofitClient.authService

    init {
        AuthRetrofitClient.tokenProvider = { session.accessToken() }
    }

    private val _isLoggedIn = MutableStateFlow(session.isLoggedIn())
    override val isLoggedIn = _isLoggedIn.asStateFlow()

    private val loginMutation = "mutation Login(\$email: String!, \$password: String!) {\n" +
            "    login(email: \$email, password: \$password) {\n" +
            "        token\n" +
            "        usuario {\n" +
            "            id\n" +
            "            matricula\n" +
            "            nombre\n" +
            "            apellido\n" +
            "            email\n" +
            "            rol\n" +
            "            activo\n" +
            "        }\n" +
            "    }\n" +
            "}"

    // Agregué el apellido: si no lo mando, el backend rechaza el registro.
    private val registerMutation = "mutation RegistrarUsuario(\$matricula: String!, \$nombre: String!, \$apellido: String!, \$email: String!, \$password: String!, \$rol: String!) {\n" +
            "    registrarUsuario(matricula: \$matricula, nombre: \$nombre, apellido: \$apellido, email: \$email, password: \$password, rol: \$rol) {\n" +
            "        id\n" +
            "        matricula\n" +
            "        nombre\n" +
            "        apellido\n" +
            "        email\n" +
            "        rol\n" +
            "        activo\n" +
            "    }\n" +
            "}"

    private val logoutMutation = "mutation Logout {\n" +
            "    logout\n" +
            "}"

    private val defaultRole = "ESTUDIANTE"

    override suspend fun login(email: String, password: String): Result<AuthRepository.LoginResult> {
        val request = GraphQLRequest(
            query = loginMutation,
            variables = mapOf("email" to email.trim(), "password" to password)
        )

        return try {
            val response = authService.graphql(request)

            val serverError = response.errors?.firstOrNull()?.message
            if (serverError != null) {
                Result.failure(mapServerError(serverError))
            } else {
                val payload = response.data?.login
                if (payload == null) {
                    Result.failure(AuthRepository.AuthError.UnknownError(application.getString(R.string.auth_error_unexpected_response)))
                } else {
                    session.saveSession(payload.token, payload.usuario)
                    _isLoggedIn.value = true
                    Result.success(AuthRepository.LoginResult(payload.token, payload.usuario))
                }
            }
        } catch (e: java.net.SocketTimeoutException) {
            Result.failure(AuthRepository.AuthError.NetworkError(application.getString(R.string.auth_error_server_not_running)))
        } catch (e: retrofit2.HttpException) {
            // Aquí el servidor sí contestó, pero con error; no es que me falte internet.
            Result.failure(AuthRepository.AuthError.UnknownError(application.getString(R.string.auth_error_unexpected_response)))
        } catch (e: Exception) {
            Result.failure(AuthRepository.AuthError.NetworkError(application.getString(R.string.auth_error_no_connection)))
        }
    }

    override suspend fun register(
        matricula: String,
        nombre: String,
        apellido: String,
        email: String,
        password: String
    ): Result<AuthRepository.RegisterResult> {
        val request = GraphQLRequest(
            query = registerMutation,
            variables = mapOf(
                "matricula" to matricula.trim(),
                "nombre" to nombre.trim(),
                "apellido" to apellido.trim(),
                "email" to email.trim(),
                "password" to password,
                "rol" to defaultRole
            )
        )

        return try {
            val response = authService.graphqlRegister(request)

            val errors = response.errors
            if (errors != null && errors.isNotEmpty()) {
                // El backend ya me manda el mensaje listo, así que lo muestro tal cual.
                Result.failure(AuthRepository.AuthError.ServerError(
                    message = errors.first().message,
                    fieldErrors = parseFieldErrors(errors)
                ))
            } else {
                val usuario = response.data?.registrarUsuario
                if (usuario == null) {
                    Result.failure(AuthRepository.AuthError.UnknownError(application.getString(R.string.auth_error_unexpected_response)))
                } else {
                    // Tras registro exitoso, ejecutamos login automático como pide el flujo del usuario
                    login(email, password).fold(
                        onSuccess = {
                            Result.success(AuthRepository.RegisterResult(it.token, it.user))
                        },
                        onFailure = {
                            Result.failure(it)
                        }
                    )
                }
            }
        } catch (e: java.net.SocketTimeoutException) {
            Result.failure(AuthRepository.AuthError.NetworkError(application.getString(R.string.auth_error_server_not_running)))
        } catch (e: retrofit2.HttpException) {
            // Aquí el servidor sí contestó, pero con error; no es que me falte internet.
            Result.failure(AuthRepository.AuthError.UnknownError(application.getString(R.string.auth_error_unexpected_response)))
        } catch (e: Exception) {
            Result.failure(AuthRepository.AuthError.NetworkError(application.getString(R.string.auth_error_no_connection)))
        }
    }

    // Busco los textos en inglés porque así los manda ahora el backend. Solo lo uso en el login.
    private fun mapServerError(message: String): AuthRepository.AuthError {
        return when {
            message.contains("Invalid email or password", ignoreCase = true) ->
                AuthRepository.AuthError.InvalidCredentials(
                    application.getString(R.string.auth_error_invalid_credentials)
                )
            message.contains("account is disabled", ignoreCase = true) ->
                AuthRepository.AuthError.AccountDisabled(
                    application.getString(R.string.auth_error_disabled_account)
                )
            else -> AuthRepository.AuthError.UnknownError(message)
        }
    }

    // Cambio el nombre que usa el backend por el de mi casilla. Si el error no es de una casilla
    // no lo meto al mapa, y así el ViewModel lo muestra como mensaje general.
    private fun parseFieldErrors(errors: List<com.ulsa.deportes.ui.auth.model.GraphQLError>): Map<String, String> {
        val fieldErrors = mutableMapOf<String, String>()
        for (error in errors) {
            when (error.extensions?.field) {
                "student_id" -> fieldErrors["matricula"] = error.message
                "first_name" -> fieldErrors["nombre"] = error.message
                "last_name" -> fieldErrors["apellido"] = error.message
                "email" -> fieldErrors["email"] = error.message
                "password" -> fieldErrors["password"] = error.message
            }
        }
        return fieldErrors
    }

    override fun getAccessToken(): String? = session.accessToken()

    override fun getRefreshToken(): String? = null // Sin refresh token en el backend actual

    override suspend fun logout() {
        try {
            val request = GraphQLRequest(
                query = logoutMutation,
                variables = emptyMap()
            )
            authService.logout(request)
        } catch (_: Exception) {
            // Best-effort remote logout; limpiamos la sesión local siempre
        } finally {
            session.clearSession()
            _isLoggedIn.value = false
        }
    }
}
