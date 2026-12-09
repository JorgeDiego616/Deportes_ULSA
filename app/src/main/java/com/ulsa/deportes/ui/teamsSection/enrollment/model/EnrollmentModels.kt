package com.ulsa.deportes.ui.teamsSection.enrollment.model

import com.google.gson.annotations.SerializedName
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.TeamResponse

/** Lo que mando cuando un estudiante se inscribe. */
data class EnrollmentRequest(
    @SerializedName("first_name") val firstName: String,
    @SerializedName("last_name") val lastName: String,
    @SerializedName("student_id") val studentId: String,
    val career: String, // va el nombre de la carrera, no su id
    val semester: Int
)

/** Una inscripción como me la regresa el servidor. */
data class EnrollmentResponse(
    @SerializedName("enrollment_id") val enrollmentId: String,
    @SerializedName("first_name") val firstName: String,
    @SerializedName("last_name") val lastName: String,
    @SerializedName("student_id") val studentId: String,
    val career: String,
    val semester: Int,
    @SerializedName("enrolled_at") val enrolledAt: String,
    val team: TeamResponse? = null // solo viene al inscribirse, no en la lista de inscritos
)

data class CapacityRequest(val capacity: Int)

/** Una carrera, para la lista del formulario. */
data class Career(
    @SerializedName("career_id") val careerId: String,
    val name: String
)
