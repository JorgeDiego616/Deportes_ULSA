package com.ulsa.deportes.ui.academics.model

import com.google.gson.annotations.SerializedName
import com.ulsa.deportes.ui.teamsSection.enrollment.model.Career
import java.time.DayOfWeek

// Por ahora el horario y los alumnos. Los planes los agrego en su etapa.

// ---- Alumnos ----

/** Un alumno. user_id es el id de la cuenta y student_id la matrícula. Sin carrera, los dos últimos son null. */
data class Student(
    @SerializedName("user_id") val userId: String,
    @SerializedName("student_id") val studentId: String,
    val name: String,
    @SerializedName("career_id") val careerId: String?,
    val career: String?
)

data class AssignCareerRequest(@SerializedName("career_id") val careerId: String)

data class AssignCareerResponse(
    @SerializedName("user_id") val userId: String,
    @SerializedName("career_id") val careerId: String,
    val career: String
)

// ---- Horario ----

/** Un periodo escolar, por ejemplo "2027-1". Las fechas vienen como "2027-01-15". */
data class Period(
    @SerializedName("period_id") val periodId: String,
    val name: String,
    @SerializedName("start_date") val startDate: String,
    @SerializedName("end_date") val endDate: String
)

/** El horario de una carrera en un periodo, ya ordenado por día y hora. */
data class Schedule(val career: Career, val period: Period, val days: List<ScheduleDay>)

// El servidor manda el día como "MONDAY"; Gson lo convierte solo a DayOfWeek.
data class ScheduleDay(val day: DayOfWeek, val classes: List<ScheduleClass>)

data class ScheduleClass(
    @SerializedName("plan_subject_id") val planSubjectId: String,
    val subject: String,
    val professor: String,
    @SerializedName("start_time") val startTime: String, // "08:00"
    @SerializedName("end_time") val endTime: String,
    val classroom: String? // el salón es opcional
)
