package com.ulsa.deportes.ui.teamsSection.enrollment.network

import com.ulsa.deportes.ui.teamsSection.enrollment.model.CapacityRequest
import com.ulsa.deportes.ui.teamsSection.enrollment.model.Career
import com.ulsa.deportes.ui.teamsSection.enrollment.model.EnrollmentRequest
import com.ulsa.deportes.ui.teamsSection.enrollment.model.EnrollmentResponse
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.TeamResponse
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

/** Las llamadas del detalle del equipo. Las separé de TeamsApi, que es para crear y borrar equipos. */
interface EnrollmentApi {
    @GET("teams/{id}")
    suspend fun getTeam(@Path("id") id: String): TeamResponse

    @POST("teams/{id}/enrollments")
    suspend fun enroll(@Path("id") id: String, @Body request: EnrollmentRequest): EnrollmentResponse

    // Me doy de baja a mí mismo; el servidor sabe quién soy por el token.
    @DELETE("teams/{id}/enrollments/me")
    suspend fun dropOut(@Path("id") id: String): TeamResponse

    @GET("teams/{id}/enrollments")
    suspend fun getEnrolled(@Path("id") id: String): List<EnrollmentResponse>

    @PUT("teams/{id}/capacity")
    suspend fun updateCapacity(@Path("id") id: String, @Body request: CapacityRequest): TeamResponse

    @GET("careers")
    suspend fun getCareers(): List<Career>
}
