package com.ulsa.deportes.ui.teamsSection.APIRequest.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ulsa.deportes.ui.teamsSection.APIRequest.model.Team
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.network.TeamsApiClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// Lo cambié a AndroidViewModel porque necesito el contexto para leer mi token.
class APIRequestViewModel(application: Application) : AndroidViewModel(application) {
    private val api = TeamsApiClient.create(application)

    /**
     * MutableStateFlow privado que contiene la lista de estudiantes.
     * Solo el ViewModel puede modificarlo.
     */
    private val _students = MutableStateFlow<List<Team>>(emptyList())

    /**
     * StateFlow público que expone la lista de estudiantes de solo lectura.
     * Los observadores pueden recopilar cambios reactivamente.
     */
    val students: StateFlow<List<Team>> = _students.asStateFlow()

    /**
     * Indica si se está cargando la información de estudiantes.
     * true durante la petición API, false cuando finaliza.
     */
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    /**
     * Contiene el mensaje de error si ocurre una excepción.
     * null si no hay error, o el mensaje de la excepción si hay fallo.
     */
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    /**
     * Realiza la petición HTTP para obtener la lista de estudiantes.
     *
     * Flujo de ejecución:
     * 1. Establece isLoading en true
     * 2. Limpia errores previos
     * 3. Realiza petición GET al endpoint de estudiantes
     * 4. Almacena la lista en _students
     * 5. Captura excepciones y las almacena en _error
     * 6. Finalmente, establece isLoading en false
     *
     * Se ejecuta en viewModelScope para respetar el ciclo de vida del Fragment/Activity.
     */
    // Ya no la llamo en init: la pantalla la pide cada vez que se abre, para ver los equipos nuevos.
    fun fetchStudents() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                // Antes leía un archivo fijo de GitHub; ahora pido los equipos de mi servidor.
                _students.value = api.getTeams().map {
                    Team(
                        teamName = it.name,
                        sport = it.sport,
                        coachName = it.coachName,
                        photoUrl = it.photoUrl,
                        teamId = it.teamId,
                        category = it.category,
                        status = it.status,
                        alreadyEnrolled = it.alreadyEnrolled
                    )
                }
            } catch (e: Exception) {
                // Si el mensaje viniera null la pantalla no enseñaría el error.
                _error.value = e.message ?: "Error"
            } finally {
                _isLoading.value = false
            }
        }
    }
}