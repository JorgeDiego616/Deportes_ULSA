package com.ulsa.deportes.ui.academics.viewmodel

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.ulsa.deportes.R
import com.ulsa.deportes.ui.academics.model.AssignCareerRequest
import com.ulsa.deportes.ui.academics.model.Period
import com.ulsa.deportes.ui.academics.model.PeriodRequest
import com.ulsa.deportes.ui.academics.model.Plan
import com.ulsa.deportes.ui.academics.model.PlanRequest
import com.ulsa.deportes.ui.academics.model.PlanSubjectRequest
import com.ulsa.deportes.ui.academics.model.Professor
import com.ulsa.deportes.ui.academics.model.Schedule
import com.ulsa.deportes.ui.academics.model.Student
import com.ulsa.deportes.ui.academics.model.Subject
import com.ulsa.deportes.ui.academics.model.SubjectLimit
import com.ulsa.deportes.ui.academics.model.SubjectRequest
import com.ulsa.deportes.ui.academics.network.AcademicApi
import com.ulsa.deportes.ui.teamsSection.enrollment.model.Career
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.ApiErrorResponse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

data class AcademicsUiState(
    val schedule: Schedule? = null,
    val careers: List<Career> = emptyList(),
    val students: List<Student> = emptyList(),
    val plans: List<Plan> = emptyList(),
    val periods: List<Period> = emptyList(),
    val subjects: List<Subject> = emptyList(), // el catálogo de materias
    val limit: Int? = null, // materias por carrera en un periodo; null mientras no llega
    val professors: List<Professor> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null, // el mensaje que me manda el servidor
    @StringRes val errorRes: Int? = null, // uno mío, cuando el servidor no manda nada
    val sessionExpired: Boolean = false
)

/** Estado de la parte académica: horario, alumnos, periodos y planes. */
class AcademicsViewModel(private val api: AcademicApi) : ViewModel() {

    private val _state = MutableStateFlow(AcademicsUiState())
    val state: StateFlow<AcademicsUiState> = _state.asStateFlow()

    // ---- Horario ----

    // El alumno solo ve el de su carrera: no mando carrera y el servidor usa la suya.
    // A él ni le pido la lista de carreras, porque no puede elegir otra.
    // Los demás no tienen carrera, así que les abro la primera y pueden cambiarla.
    fun openSchedule(isStudent: Boolean) = execute {
        val careerId = if (isStudent) {
            null
        } else {
            val careers = api.getCareers().sortedBy { it.name.lowercase() }
            _state.update { it.copy(careers = careers) }
            careers.firstOrNull()?.careerId ?: return@execute
        }
        val schedule = api.getSchedule(careerId)
        _state.update { it.copy(schedule = schedule) }
    }

    fun loadSchedule(careerId: String) = execute {
        val schedule = api.getSchedule(careerId)
        _state.update { it.copy(schedule = schedule) }
    }

    // ---- Alumnos ----

    // Pido las carreras también, para la lista del cuadro donde se elige.
    fun openStudents() = execute {
        val careers = api.getCareers().sortedBy { it.name.lowercase() }
        val students = api.getStudents()
        _state.update { it.copy(careers = careers, students = students) }
    }

    fun assignCareer(userId: String, careerId: String, onSuccess: () -> Unit) = execute(onSuccess) {
        val result = api.assignCareer(userId, AssignCareerRequest(careerId))
        // Solo cambio a ese alumno, sin volver a pedir toda la lista.
        _state.update { state ->
            state.copy(students = state.students.map {
                if (it.userId == userId) it.copy(careerId = result.careerId, career = result.career) else it
            })
        }
    }

    // ---- Planes y periodos ----

    // Las carreras, el catálogo y el límite también, para los formularios.
    fun openPlans() = execute {
        val plans = api.getPlans().sortedBy { it.name.lowercase() }
        val periods = api.getPeriods()
        val careers = api.getCareers().sortedBy { it.name.lowercase() }
        val subjects = api.getSubjects().sortedBy { it.name.lowercase() }
        val limit = api.getLimit().limit
        val professors = api.getProfessors().sortedBy { it.name.lowercase() }
        _state.update {
            it.copy(
                plans = plans, periods = periods, careers = careers,
                subjects = subjects, limit = limit, professors = professors
            )
        }
    }

    // El back solo deja crear materias, no editarlas ni borrarlas.
    fun createSubject(request: SubjectRequest, onSuccess: () -> Unit) = execute(onSuccess) {
        val subject = api.createSubject(request)
        _state.update { state -> state.copy(subjects = (state.subjects + subject).sortedBy { it.name.lowercase() }) }
    }

    // El servidor no deja bajarlo si una carrera ya lleva más materias que el nuevo límite.
    fun saveLimit(limit: Int, onSuccess: () -> Unit) = execute(onSuccess) {
        val saved = api.updateLimit(SubjectLimit(limit)).limit
        _state.update { it.copy(limit = saved) }
    }

    // Sin id crea; con id edita. El servidor regresa el plan completo y lo pongo en la lista.
    fun savePlan(id: String?, request: PlanRequest, onSuccess: () -> Unit) = execute(onSuccess) {
        putPlan(if (id == null) api.createPlan(request) else api.updatePlan(id, request))
    }

    // Sin planSubjectId la agrega al plan; con él la edita. El servidor revisa cruces y límite.
    fun savePlanSubject(
        planId: String,
        planSubjectId: String?,
        request: PlanSubjectRequest,
        onSuccess: () -> Unit
    ) = execute(onSuccess) {
        putPlan(
            if (planSubjectId == null) api.addPlanSubject(planId, request)
            else api.updatePlanSubject(planSubjectId, request)
        )
    }

    fun removePlanSubject(planSubjectId: String) = execute {
        putPlan(api.removePlanSubject(planSubjectId))
    }

    fun deletePlan(id: String) = execute {
        api.deletePlan(id)
        _state.update { state -> state.copy(plans = state.plans.filter { it.planId != id }) }
    }

    // Sin id crea; con id edita.
    fun savePeriod(id: String?, request: PeriodRequest, onSuccess: () -> Unit) = execute(onSuccess) {
        if (id == null) {
            val period = api.createPeriod(request)
            _state.update { it.copy(periods = listOf(period) + it.periods) }
        } else {
            val period = api.updatePeriod(id, request)
            // Los planes traen su propia copia del periodo, así que también la cambio ahí.
            _state.update { state ->
                state.copy(
                    periods = state.periods.map { if (it.periodId == id) period else it },
                    plans = state.plans.map { if (it.period.periodId == id) it.copy(period = period) else it }
                )
            }
        }
    }

    // Si el periodo está en uso, el servidor no lo borra y su mensaje sale en la pantalla.
    fun deletePeriod(id: String) = execute {
        api.deletePeriod(id)
        _state.update { state -> state.copy(periods = state.periods.filter { it.periodId != id }) }
    }

    // Cambia el plan por el que regresó el servidor, o lo agrega si es nuevo.
    private fun putPlan(plan: Plan) {
        _state.update { state ->
            val others = state.plans.filter { it.planId != plan.planId }
            state.copy(plans = (others + plan).sortedBy { it.name.lowercase() })
        }
    }

    fun clearError() {
        _state.update { it.copy(error = null, errorRes = null) }
    }

    private fun execute(onSuccess: () -> Unit = {}, action: suspend () -> Unit) {
        if (_state.value.isLoading) return // así no se pide dos veces si toco rápido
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
                        // Por ejemplo 404: "You don't have a career assigned yet."
                        val message = serverMessage(e)
                        _state.update {
                            if (message != null) it.copy(error = message)
                            else it.copy(errorRes = R.string.teams_admin_server_error)
                        }
                    }
                }
            } catch (e: IOException) {
                _state.update { it.copy(errorRes = R.string.error_no_connection) }
            } catch (e: Exception) {
                _state.update { it.copy(errorRes = R.string.teams_admin_server_error) }
            } finally {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }

    // El servidor ya manda el mensaje listo para mostrarse.
    private fun serverMessage(e: HttpException): String? = try {
        Gson().fromJson(e.response()?.errorBody()?.string(), ApiErrorResponse::class.java)?.error?.message
    } catch (_: Exception) {
        null
    }

    class Factory(private val api: AcademicApi) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(AcademicsViewModel::class.java)) {
                return AcademicsViewModel(api) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
