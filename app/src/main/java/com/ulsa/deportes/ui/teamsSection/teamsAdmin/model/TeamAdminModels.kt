package com.ulsa.deportes.ui.teamsSection.teamsAdmin.model

import com.google.gson.annotations.SerializedName

// Los nombres van igual que en el servidor para que Gson los convierta solo.
enum class TeamCategory { MEN, WOMEN, MIXED }

enum class TeamStatus { AVAILABLE, FULL }

/** Lo que mando al crear o editar un equipo. */
data class TeamRequest(
    val name: String,
    val sport: String,
    val category: TeamCategory,
    @SerializedName("coach_name") val coachName: String = "",
    @SerializedName("photo_url") val photoUrl: String = ""
)

/** Un equipo como me lo regresa el servidor. */
data class TeamResponse(
    @SerializedName("team_id") val teamId: String,
    val name: String,
    val sport: String,
    val category: TeamCategory,
    @SerializedName("coach_name") val coachName: String,
    @SerializedName("coach_id") val coachId: String?, // null = no tiene entrenador asignado
    @SerializedName("photo_url") val photoUrl: String,
    val capacity: Int,
    val enrolled: Int,
    @SerializedName("spots_left") val spotsLeft: Int,
    val status: TeamStatus,
    @SerializedName("already_enrolled") val alreadyEnrolled: Boolean
)

data class DeleteTeamResponse(
    @SerializedName("team_id") val teamId: String,
    val deleted: Boolean
)

/** Un usuario con rol ENTRENADOR, para elegirlo de la lista. */
data class Coach(
    @SerializedName("coach_id") val coachId: String,
    val name: String
)

/** Lo que mando para asignarle un entrenador a un equipo. */
data class AssignCoachRequest(@SerializedName("coach_id") val coachId: String)

/** Qué puedo manejar. Un ADMIN los tiene los dos en true. */
data class MyPermissions(val sports: Boolean = false, val academics: Boolean = false)

/** Los errores del servidor llegan así: { "error": { "code", "message" } } */
data class ApiErrorResponse(val error: ApiError?)

data class ApiError(val code: String?, val message: String?)
