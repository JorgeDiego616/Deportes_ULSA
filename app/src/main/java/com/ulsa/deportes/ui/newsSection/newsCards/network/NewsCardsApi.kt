// Qué hace: las llamadas de las tarjetas de noticias.
// Por qué lo creé: para no revolverlas con las de equipos.
package com.ulsa.deportes.ui.newsSection.newsCards.network

import com.ulsa.deportes.ui.newsSection.newsCards.model.DeletedNewsCard
import com.ulsa.deportes.ui.newsSection.newsCards.model.NewsCardRequest
import com.ulsa.deportes.ui.newsSection.newsCards.model.NewsCardResponse
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface NewsCardsApi {
    @GET("news-cards")
    suspend fun getCards(): List<NewsCardResponse>

    @POST("news-cards")
    suspend fun createCard(@Body request: NewsCardRequest): NewsCardResponse

    @PUT("news-cards/{id}")
    suspend fun updateCard(@Path("id") id: String, @Body request: NewsCardRequest): NewsCardResponse

    @DELETE("news-cards/{id}")
    suspend fun deleteCard(@Path("id") id: String): DeletedNewsCard
}
