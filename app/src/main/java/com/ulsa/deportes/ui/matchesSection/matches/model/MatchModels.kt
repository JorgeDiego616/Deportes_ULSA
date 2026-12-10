// Qué hace: los datos de los partidos que van y vienen del servidor.
// Por qué lo creé: para tener en un solo lugar el JSON de /matches.
package com.ulsa.deportes.ui.matchesSection.matches.model

import com.google.gson.annotations.SerializedName
import java.time.Instant

data class MatchTeam(
    @SerializedName("team_id") val teamId: String,
    @SerializedName("name") val name: String,
    @SerializedName("photo_url") val photoUrl: String?
)

data class MatchResponse(
    @SerializedName("match_id") val matchId: String,
    @SerializedName("home_team_id") val homeTeamId: String,
    @SerializedName("away_team_id") val awayTeamId: String,
    @SerializedName("home_team") val homeTeam: MatchTeam?,   // null = borraron el equipo
    @SerializedName("away_team") val awayTeam: MatchTeam?,
    @SerializedName("sport") val sport: String,
    @SerializedName("category") val category: String,        // MEN, WOMEN o MIXED
    @SerializedName("starts_at") val startsAt: String,
    @SerializedName("status") val status: String,            // UPCOMING, LIVE o FINISHED
    @SerializedName("finished_at") val finishedAt: String?,
    @SerializedName("home_score") val homeScore: Int?,       // null hasta que termina
    @SerializedName("away_score") val awayScore: Int?
) {
    fun startsAtInstant(): Instant? = runCatching { Instant.parse(startsAt) }.getOrNull()

    /** El estado a esta hora: si ya llegó la hora de inicio y no ha terminado, ya está en vivo. */
    fun statusAt(now: Instant): String {
        if (status == STATUS_FINISHED) return STATUS_FINISHED
        val start = startsAtInstant() ?: return status
        return if (!now.isBefore(start)) STATUS_LIVE else STATUS_UPCOMING
    }
}

data class MatchRequest(
    @SerializedName("home_team_id") val homeTeamId: String,
    @SerializedName("away_team_id") val awayTeamId: String,
    @SerializedName("starts_at") val startsAt: String
)

data class ScoreRequest(
    @SerializedName("home_score") val homeScore: Int,
    @SerializedName("away_score") val awayScore: Int
)

data class DeletedMatch(
    @SerializedName("match_id") val matchId: String,
    @SerializedName("deleted") val deleted: Boolean
)

// Los guardé como constantes para no escribir los textos del servidor a mano en cada lado.
const val STATUS_UPCOMING = "UPCOMING"
const val STATUS_LIVE = "LIVE"
const val STATUS_FINISHED = "FINISHED"
