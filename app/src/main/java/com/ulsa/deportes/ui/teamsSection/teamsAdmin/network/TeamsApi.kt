package com.ulsa.deportes.ui.teamsSection.teamsAdmin.network

import android.content.Context
import com.ulsa.deportes.ApiConfig
import com.ulsa.deportes.ui.academics.network.AcademicApi
import com.ulsa.deportes.ui.matchesSection.matches.network.MatchesApi
import com.ulsa.deportes.ui.newsSection.newsCards.network.NewsCardsApi
import com.ulsa.deportes.ui.auth.data.SessionPreferences
import com.ulsa.deportes.ui.teamsSection.enrollment.network.EnrollmentApi
import com.ulsa.deportes.ui.users.network.UsersApi
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.AssignCoachRequest
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.Coach
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.DeleteTeamResponse
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.MyPermissions
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.TeamRequest
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.TeamResponse
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

/** Las llamadas de equipos que ya tiene mi servidor en Azure. */
interface TeamsApi {
    @GET("teams")
    suspend fun getTeams(): List<TeamResponse>

    @POST("teams")
    suspend fun createTeam(@Body request: TeamRequest): TeamResponse

    @PUT("teams/{id}")
    suspend fun updateTeam(@Path("id") id: String, @Body request: TeamRequest): TeamResponse

    @DELETE("teams/{id}")
    suspend fun deleteTeam(@Path("id") id: String): DeleteTeamResponse

    // Los entrenadores registrados. Al asignar uno, el servidor guarda su nombre en el equipo.
    @GET("coaches")
    suspend fun getCoaches(): List<Coach>

    @PUT("teams/{id}/coach")
    suspend fun assignCoach(@Path("id") id: String, @Body request: AssignCoachRequest): TeamResponse

    @DELETE("teams/{id}/coach")
    suspend fun removeCoach(@Path("id") id: String): TeamResponse

    // No viene en mi token porque el ADMIN lo puede cambiar en cualquier momento.
    @GET("my-permissions")
    suspend fun getMyPermissions(): MyPermissions
}

/** Igual que QrApiClient: usa la dirección de ApiConfig y le pone mi token a cada llamada. */
object TeamsApiClient {

    fun create(context: Context): TeamsApi = retrofit(context).create(TeamsApi::class.java)

    /** La del detalle del equipo; usa la misma dirección y el mismo token. */
    fun createEnrollment(context: Context): EnrollmentApi = retrofit(context).create(EnrollmentApi::class.java)

    /** La de usuarios y permisos (solo ADMIN); también lleva mi token. */
    fun createUsers(context: Context): UsersApi = retrofit(context).create(UsersApi::class.java)

    /** La de horario, alumnos y planes; también lleva mi token. */
    fun createAcademic(context: Context): AcademicApi = retrofit(context).create(AcademicApi::class.java)

    /** La de los partidos de la app; también lleva mi token. */
    fun createMatches(context: Context): MatchesApi = retrofit(context).create(MatchesApi::class.java)

    /** La de las tarjetas de NEWS; también lleva mi token. */
    fun createNewsCards(context: Context): NewsCardsApi = retrofit(context).create(NewsCardsApi::class.java)

    // Lo separé para no repetir esta configuración en las dos.
    private fun retrofit(context: Context): Retrofit {
        val session = SessionPreferences(context.applicationContext)

        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                // Lo leo en cada llamada por si cambié de cuenta.
                session.accessToken()?.let { request.addHeader("Authorization", "Bearer $it") }
                chain.proceed(request.build())
            }
            .build()

        return Retrofit.Builder()
            .baseUrl(ApiConfig.gatewayUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
}
