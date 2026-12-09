package com.ulsa.deportes.ui.academics.network

import com.ulsa.deportes.ui.academics.model.AssignCareerRequest
import com.ulsa.deportes.ui.academics.model.AssignCareerResponse
import com.ulsa.deportes.ui.academics.model.Schedule
import com.ulsa.deportes.ui.academics.model.Student
import com.ulsa.deportes.ui.teamsSection.enrollment.model.Career
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Las llamadas de la parte académica. Por ahora horario y alumnos; los planes van en su etapa. */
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
}
