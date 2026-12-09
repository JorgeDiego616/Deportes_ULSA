package com.ulsa.deportes.ui.academics.network

import com.ulsa.deportes.ui.academics.model.AssignCareerRequest
import com.ulsa.deportes.ui.academics.model.AssignCareerResponse
import com.ulsa.deportes.ui.academics.model.DeletePeriodResponse
import com.ulsa.deportes.ui.academics.model.DeletePlanResponse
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
import com.ulsa.deportes.ui.teamsSection.enrollment.model.Career
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Las llamadas de la parte académica: horario, alumnos, periodos y planes. */
interface AcademicApi {
    // Si careerId es null, Retrofit no lo manda y el servidor usa la carrera del alumno.
    // Sin periodo, el servidor elige el que está en curso o el siguiente.
    @GET("schedule")
    suspend fun getSchedule(@Query("career_id") careerId: String?): Schedule

    @GET("careers")
    suspend fun getCareers(): List<Career>

    // Alumnos: solo ADMIN y COORDINADOR con permiso académico.
    @GET("students")
    suspend fun getStudents(): List<Student>

    @PUT("students/{id}/career")
    suspend fun assignCareer(@Path("id") userId: String, @Body request: AssignCareerRequest): AssignCareerResponse

    // Periodos: ver lo puede cualquiera con sesión; crear, editar y borrar, ADMIN y COORDINADOR académico.
    @GET("periods")
    suspend fun getPeriods(): List<Period>

    @POST("periods")
    suspend fun createPeriod(@Body request: PeriodRequest): Period

    @PUT("periods/{id}")
    suspend fun updatePeriod(@Path("id") id: String, @Body request: PeriodRequest): Period

    // Solo se borra si nada lo usa; si no, el servidor manda 409 con el motivo.
    @DELETE("periods/{id}")
    suspend fun deletePeriod(@Path("id") id: String): DeletePeriodResponse

    // El catálogo de materias, del que se eligen las de cada plan.
    @GET("subjects")
    suspend fun getSubjects(): List<Subject>

    @POST("subjects")
    suspend fun createSubject(@Body request: SubjectRequest): Subject

    @GET("professors")
    suspend fun getProfessors(): List<Professor>

    @GET("subject-limit")
    suspend fun getLimit(): SubjectLimit

    @PUT("subject-limit")
    suspend fun updateLimit(@Body request: SubjectLimit): SubjectLimit

    // Planes, cada uno con sus materias y clases.
    @GET("plans")
    suspend fun getPlans(): List<Plan>

    @POST("plans")
    suspend fun createPlan(@Body request: PlanRequest): Plan

    @PUT("plans/{id}")
    suspend fun updatePlan(@Path("id") id: String, @Body request: PlanRequest): Plan

    // Borra también sus materias y clases.
    @DELETE("plans/{id}")
    suspend fun deletePlan(@Path("id") id: String): DeletePlanResponse

    // Las tres regresan el plan completo, ya con el cambio.
    @POST("plans/{id}/subjects")
    suspend fun addPlanSubject(@Path("id") planId: String, @Body request: PlanSubjectRequest): Plan

    @PUT("plan-subjects/{id}")
    suspend fun updatePlanSubject(@Path("id") id: String, @Body request: PlanSubjectRequest): Plan

    @DELETE("plan-subjects/{id}")
    suspend fun removePlanSubject(@Path("id") id: String): Plan
}
