// Qué hace: los datos de las tarjetas de noticias que van y vienen del servidor, y sus colores.
// Por qué lo creé: para tener en un solo lugar el JSON de /news-cards.
package com.ulsa.deportes.ui.newsSection.newsCards.model

import androidx.compose.ui.graphics.Color
import com.google.gson.annotations.SerializedName
import java.time.Instant

data class NewsCardResponse(
    @SerializedName("card_id") val cardId: String,
    @SerializedName("title") val title: String,
    @SerializedName("description") val description: String,
    @SerializedName("color") val color: String,
    @SerializedName("duration_hours") val durationHours: Int,
    @SerializedName("image_url") val imageUrl: String?,
    @SerializedName("author_id") val authorId: String,
    @SerializedName("created_at") val createdAt: String,
    @SerializedName("expires_at") val expiresAt: String,
    @SerializedName("can_edit") val canEdit: Boolean
) {
    // Si la fecha viene mal la tomo como vigente; el servidor ya no la va a mandar al recargar.
    fun expiresAtInstant(): Instant? = runCatching { Instant.parse(expiresAt) }.getOrNull()

    /** Sigue vigente a esta hora; lo uso en NEWS y en Home para quitar las que expiran. */
    fun isActiveAt(now: Instant): Boolean = expiresAtInstant()?.isAfter(now) ?: true
}

data class NewsCardRequest(
    @SerializedName("title") val title: String,
    @SerializedName("description") val description: String,
    @SerializedName("color") val color: String,
    @SerializedName("duration_hours") val durationHours: Int,
    @SerializedName("image_url") val imageUrl: String?
)

data class DeletedNewsCard(
    @SerializedName("card_id") val cardId: String,
    @SerializedName("deleted") val deleted: Boolean
)

/** Los 6 colores. apiName es lo que entiende el servidor. */
enum class NewsCardColor(val apiName: String, val color: Color) {
    RED("RED", Color(0xFFC62828)),
    BLUE("BLUE", Color(0xFF1565C0)),
    GREEN("GREEN", Color(0xFF2E7D32)),
    PINK("PINK", Color(0xFFD81B60)),
    PURPLE("PURPLE", Color(0xFF6A1B9A)),
    BROWN("BROWN", Color(0xFF6D4C41));

    companion object {
        fun from(apiName: String): NewsCardColor = entries.firstOrNull { it.apiName == apiName } ?: BLUE
    }
}

val NEWS_CARD_DURATIONS = listOf(24, 48, 72)
const val MAX_NEWS_CARDS = 10
