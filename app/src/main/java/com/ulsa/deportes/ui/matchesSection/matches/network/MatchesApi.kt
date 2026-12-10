// Qué hace: las llamadas de los partidos.
// Por qué lo creé: para no revolverlas con las de equipos.
package com.ulsa.deportes.ui.matchesSection.matches.network

import com.ulsa.deportes.ui.matchesSection.matches.model.DeletedMatch
import com.ulsa.deportes.ui.matchesSection.matches.model.MatchRequest
import com.ulsa.deportes.ui.matchesSection.matches.model.MatchResponse
import com.ulsa.deportes.ui.matchesSection.matches.model.ScoreRequest
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface MatchesApi {
    @GET("matches")
    suspend fun getMatches(): List<MatchResponse>

    @POST("matches")
    suspend fun createMatch(@Body request: MatchRequest): MatchResponse

    @PUT("matches/{id}")
    suspend fun updateMatch(@Path("id") id: String, @Body request: MatchRequest): MatchResponse

    @POST("matches/{id}/finish")
    suspend fun finishMatch(@Path("id") id: String, @Body request: ScoreRequest): MatchResponse

    @PUT("matches/{id}/score")
    suspend fun correctScore(@Path("id") id: String, @Body request: ScoreRequest): MatchResponse

    @DELETE("matches/{id}")
    suspend fun deleteMatch(@Path("id") id: String): DeletedMatch
}
