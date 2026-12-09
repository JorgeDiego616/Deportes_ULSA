package com.ulsa.deportes.ui.auth.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ulsa.deportes.ui.auth.domain.AuthRepository
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private const val LOGOUT_TIMEOUT_MS = 3000L

/**
 * ViewModel para cerrar sesión.
 *
 * Antes solo borraba el token del celular y mi sesión seguía viva en el servidor.
 * Ahora uso [AuthRepository.logout], que le avisa al backend y también borra el token.
 */
class LogoutViewModel(
    application: Application,
    private val authRepository: AuthRepository
) : AndroidViewModel(application) {

    private var isLoggingOut = false

    /** Cierra la sesión e invoca [onLoggedOut] (para navegar a "login"). */
    fun logout(onLoggedOut: () -> Unit) {
        if (isLoggingOut) return // así no se repite si toco el botón dos veces
        isLoggingOut = true

        viewModelScope.launch {
            // Espero máximo 3 segundos: si no hay internet, igual me deja salir y borra el token.
            withTimeoutOrNull(LOGOUT_TIMEOUT_MS) { authRepository.logout() }
            onLoggedOut()
        }
    }

    class Factory(
        private val application: Application,
        private val authRepository: AuthRepository
    ) : androidx.lifecycle.ViewModelProvider.Factory {
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(LogoutViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return LogoutViewModel(application, authRepository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
