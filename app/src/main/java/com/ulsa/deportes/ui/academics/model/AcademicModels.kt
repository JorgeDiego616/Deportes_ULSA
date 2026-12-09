package com.ulsa.deportes.ui.academics.model

import com.google.gson.annotations.SerializedName
import com.ulsa.deportes.ui.teamsSection.enrollment.model.Career
import java.time.DayOfWeek

// Horario, alumnos, periodos y planes.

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

data class PeriodRequest(
    val name: String,
    @SerializedName("start_date") val startDate: String,
    @SerializedName("end_date") val endDate: String
)

data class DeletePeriodResponse(@SerializedName("period_id") val periodId: String, val deleted: Boolean)

// ---- Planes ----

/** Una materia del catálogo. subject_id es la materia; plan_subject_id es esa materia dentro de un plan. */
data class Subject(@SerializedName("subject_id") val subjectId: String, val name: String, val credits: Double)

// Lo que mando al crear una materia del catálogo. El back no deja editarlas ni borrarlas.
data class SubjectRequest(val name: String, val credits: Double)

// Cuántas materias puede llevar cada carrera en un periodo. Sirve para leerlo y para cambiarlo.
data class SubjectLimit(val limit: Int)

// Una clase de una materia del plan. DayOfWeek trae MONDAY, TUESDAY... igual que el servidor.
// Los profesores salen de las cuentas con rol PROFESOR.
data class Professor(@SerializedName("professor_id") val professorId: String, val name: String)

// Lo que mando al agregar o editar una materia del plan. Al editar, el servidor ignora subject_id.
data class PlanSubjectRequest(
    @SerializedName("subject_id") val subjectId: String,
    @SerializedName("professor_id") val professorId: String,
    @SerializedName("career_ids") val careerIds: List<String>,
    val classes: List<ClassTime>
)

data class ClassTime(
    val day: DayOfWeek,
    @SerializedName("start_time") val startTime: String,
    @SerializedName("end_time") val endTime: String,
    val classroom: String?
)

data class PlanSubject(
    @SerializedName("plan_subject_id") val planSubjectId: String,
    val subject: Subject,
    @SerializedName("professor_id") val professorId: String,
    val professor: String,
    val careers: List<Career>,
    val classes: List<ClassTime>
)

// Lo que mando al crear o editar un plan. Al editar, el servidor ignora el periodo.
data class PlanRequest(
    val name: String,
    @SerializedName("period_id") val periodId: String,
    @SerializedName("career_ids") val careerIds: List<String>
)

data class DeletePlanResponse(@SerializedName("plan_id") val planId: String, val deleted: Boolean)

data class Plan(
    @SerializedName("plan_id") val planId: String,
    val name: String,
    val period: Period,
    val careers: List<Career>,
    val subjects: List<PlanSubject>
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
