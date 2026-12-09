package com.ulsa.deportes.ui.academics

import com.ulsa.deportes.ui.academics.model.AssignCareerRequest
import com.ulsa.deportes.ui.academics.model.AssignCareerResponse
import com.ulsa.deportes.ui.academics.model.DeletePeriodResponse
import com.ulsa.deportes.ui.academics.model.DeletePlanResponse
import com.ulsa.deportes.ui.academics.model.Period
import com.ulsa.deportes.ui.academics.model.PeriodRequest
import com.ulsa.deportes.ui.academics.model.Plan
import com.ulsa.deportes.ui.academics.model.PlanRequest
import com.ulsa.deportes.ui.academics.model.PlanSubjectRequest
import com.ulsa.deportes.ui.academics.model.Professor
import com.ulsa.deportes.ui.academics.model.Schedule
import com.ulsa.deportes.ui.academics.model.Student
import com.ulsa.deportes.ui.academics.model.Subject
import com.ulsa.deportes.ui.academics.model.SubjectLimit
import com.ulsa.deportes.ui.academics.model.SubjectRequest
import com.ulsa.deportes.ui.academics.network.AcademicApi
import com.ulsa.deportes.ui.teamsSection.enrollment.model.Career

/**
 * Servidor falso base para las pruebas académicas. Cada prueba cambia solo lo que usa.
 * Lo hice porque cada ruta nueva de AcademicApi me obligaba a tocar todos los servidores falsos.
 */
open class FakeAcademicApi : AcademicApi {
    override suspend fun getSchedule(careerId: String?): Schedule = throw UnsupportedOperationException()
    override suspend fun getCareers(): List<Career> = emptyList()
    override suspend fun getStudents(): List<Student> = emptyList()
    override suspend fun assignCareer(userId: String, request: AssignCareerRequest): AssignCareerResponse =
        throw UnsupportedOperationException()
    override suspend fun getPeriods(): List<Period> = emptyList()
    override suspend fun createPeriod(request: PeriodRequest): Period = throw UnsupportedOperationException()
    override suspend fun updatePeriod(id: String, request: PeriodRequest): Period = throw UnsupportedOperationException()
    override suspend fun deletePeriod(id: String): DeletePeriodResponse = throw UnsupportedOperationException()
    override suspend fun getSubjects(): List<Subject> = emptyList()
    override suspend fun createSubject(request: SubjectRequest): Subject = throw UnsupportedOperationException()
    // 6 es el límite con el que empieza el servidor.
    override suspend fun getLimit(): SubjectLimit = SubjectLimit(6)
    override suspend fun updateLimit(request: SubjectLimit): SubjectLimit = throw UnsupportedOperationException()
    override suspend fun getPlans(): List<Plan> = emptyList()
    override suspend fun createPlan(request: PlanRequest): Plan = throw UnsupportedOperationException()
    override suspend fun updatePlan(id: String, request: PlanRequest): Plan = throw UnsupportedOperationException()
    override suspend fun deletePlan(id: String): DeletePlanResponse = throw UnsupportedOperationException()
    override suspend fun getProfessors(): List<Professor> = emptyList()
    override suspend fun addPlanSubject(planId: String, request: PlanSubjectRequest): Plan = throw UnsupportedOperationException()
    override suspend fun updatePlanSubject(id: String, request: PlanSubjectRequest): Plan = throw UnsupportedOperationException()
    override suspend fun removePlanSubject(id: String): Plan = throw UnsupportedOperationException()
}
