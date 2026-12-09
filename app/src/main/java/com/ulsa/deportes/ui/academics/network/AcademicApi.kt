package com.ulsa.deportes.ui.academics.network

import com.ulsa.deportes.ui.academics.model.Schedule
import com.ulsa.deportes.ui.teamsSection.enrollment.model.Career
import retrofit2.http.GET
import retrofit2.http.Query

/** Las llamadas de la parte académica. Por ahora solo el horario; las demás van en sus etapas. */
interface AcademicApi {
    // Si careerId es null, Retrofit no lo manda y el servidor usa la carrera del alumno.
    // Sin periodo, el servidor elige el que está en curso o el siguiente.
    @GET("schedule")
    suspend fun getSchedule(@Query("career_id") careerId: String?): Schedule

    @GET("careers")
    suspend fun getCareers(): List<Career>
}
