package com.ulsa.deportes.ui.academics

import com.ulsa.deportes.ui.academics.model.DeletePeriodResponse
import com.ulsa.deportes.ui.academics.model.DeletePlanResponse
import com.ulsa.deportes.ui.academics.model.Period
import com.ulsa.deportes.ui.academics.model.PeriodRequest
import com.ulsa.deportes.ui.academics.model.Plan
import com.ulsa.deportes.ui.academics.model.ClassTime
import com.ulsa.deportes.ui.academics.model.PlanRequest
import com.ulsa.deportes.ui.academics.model.PlanSubject
import com.ulsa.deportes.ui.academics.model.PlanSubjectRequest
import com.ulsa.deportes.ui.academics.model.Professor
import com.ulsa.deportes.ui.academics.model.Subject
import com.ulsa.deportes.ui.academics.model.SubjectLimit
import com.ulsa.deportes.ui.academics.model.SubjectRequest
import com.ulsa.deportes.ui.academics.viewmodel.AcademicsViewModel
import com.ulsa.deportes.ui.teamsSection.enrollment.model.Career
import java.time.DayOfWeek
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

/** Pruebo la lista de planes y los periodos con un servidor falso que los guarda en memoria. */
@OptIn(ExperimentalCoroutinesApi::class)
class PlansViewModelTest {

    private class FakeApi : FakeAcademicApi() {
        val periods = mutableListOf(Period("p1", "2027-1", "2027-01-15", "2027-05-30"))
        val careers = listOf(Career("c1", "Software Engineering"), Career("c2", "Architecture"))
        val plans = mutableListOf(
            Plan("b", "Software Engineering 2027-1", periods[0], listOf(Career("c1", "Software Engineering")), emptyList()),
            Plan("a", "architecture 2027-1", periods[0], emptyList(), emptyList())
        )
        var error: HttpException? = null

        override suspend fun getPlans() = plans.toList()

        override suspend fun getCareers() = careers

        val subjects = mutableListOf(Subject("s1", "Physics", 8.0), Subject("s2", "Algebra", 6.0))
        var limit = 6

        override suspend fun getSubjects() = subjects.toList()

        override suspend fun createSubject(request: SubjectRequest): Subject {
            error?.let { throw it }
            return Subject("s${subjects.size + 1}", request.name, request.credits).also { subjects += it }
        }

        override suspend fun getLimit() = SubjectLimit(limit)

        val professors = listOf(Professor("t2", "Luis García"), Professor("t1", "Ana López"))

        override suspend fun getProfessors() = professors

        // Arma la materia del plan como la regresaría el servidor.
        private fun planSubject(id: String, request: PlanSubjectRequest) = PlanSubject(
            id, subjects.first { it.subjectId == request.subjectId }, request.professorId,
            professors.first { it.professorId == request.professorId }.name,
            careers.filter { it.careerId in request.careerIds }, request.classes
        )

        // Cambia las materias de un plan y regresa el plan completo, como el servidor.
        private fun changePlan(planId: String, change: (List<PlanSubject>) -> List<PlanSubject>): Plan {
            val plan = plans.first { it.planId == planId }
            val updated = plan.copy(subjects = change(plan.subjects))
            plans.replaceAll { if (it.planId == planId) updated else it }
            return updated
        }

        private fun planOf(planSubjectId: String) =
            plans.first { plan -> plan.subjects.any { it.planSubjectId == planSubjectId } }.planId

        override suspend fun addPlanSubject(planId: String, request: PlanSubjectRequest): Plan {
            error?.let { throw it }
            return changePlan(planId) { it + planSubject("ps${it.size + 1}", request) }
        }

        override suspend fun updatePlanSubject(id: String, request: PlanSubjectRequest): Plan {
            error?.let { throw it }
            return changePlan(planOf(id)) { list -> list.map { if (it.planSubjectId == id) planSubject(id, request) else it } }
        }

        override suspend fun removePlanSubject(id: String): Plan {
            error?.let { throw it }
            return changePlan(planOf(id)) { list -> list.filter { it.planSubjectId != id } }
        }

        override suspend fun updateLimit(request: SubjectLimit): SubjectLimit {
            error?.let { throw it }
            limit = request.limit
            return SubjectLimit(limit)
        }

        // Arma el plan como lo regresaría el servidor, con el periodo y las carreras completos.
        private fun build(id: String, request: PlanRequest, periodId: String) = Plan(
            id, request.name, periods.first { it.periodId == periodId },
            careers.filter { it.careerId in request.careerIds }, emptyList()
        )

        override suspend fun createPlan(request: PlanRequest): Plan {
            error?.let { throw it }
            return build("p${plans.size + 1}", request, request.periodId).also { plans += it }
        }

        override suspend fun updatePlan(id: String, request: PlanRequest): Plan {
            error?.let { throw it }
            // Igual que el servidor: al editar, el periodo no cambia.
            val updated = build(id, request, plans.first { it.planId == id }.period.periodId)
            plans.replaceAll { if (it.planId == id) updated else it }
            return updated
        }

        override suspend fun deletePlan(id: String): DeletePlanResponse {
            error?.let { throw it }
            plans.removeAll { it.planId == id }
            return DeletePlanResponse(id, true)
        }

        override suspend fun getPeriods() = periods.toList()

        override suspend fun createPeriod(request: PeriodRequest): Period {
            error?.let { throw it }
            return Period("p${periods.size + 1}", request.name, request.startDate, request.endDate).also { periods += it }
        }

        override suspend fun updatePeriod(id: String, request: PeriodRequest): Period {
            error?.let { throw it }
            val updated = Period(id, request.name, request.startDate, request.endDate)
            periods.replaceAll { if (it.periodId == id) updated else it }
            return updated
        }

        override suspend fun deletePeriod(id: String): DeletePeriodResponse {
            error?.let { throw it }
            periods.removeAll { it.periodId == id }
            return DeletePeriodResponse(id, true)
        }
    }

    private companion object {
        fun httpError(code: Int, body: String = "") =
            HttpException(Response.error<Any>(code, body.toResponseBody(null)))
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `al abrir trae los planes en orden y los periodos`() {
        val viewModel = AcademicsViewModel(FakeApi())

        viewModel.openPlans()

        assertEquals(listOf("a", "b"), viewModel.state.value.plans.map { it.planId })
        assertEquals(1, viewModel.state.value.periods.size)
    }

    @Test
    fun `crear un periodo lo agrega y regresa a la lista`() {
        val viewModel = AcademicsViewModel(FakeApi())
        viewModel.openPlans()
        var closed = false

        viewModel.savePeriod(null, PeriodRequest("2027-2", "2027-08-01", "2027-12-15")) { closed = true }

        assertTrue(closed)
        assertEquals("2027-2", viewModel.state.value.periods.first().name)
    }

    @Test
    fun `editar un periodo también cambia la copia que traen los planes`() {
        val viewModel = AcademicsViewModel(FakeApi())
        viewModel.openPlans()

        viewModel.savePeriod("p1", PeriodRequest("2027-1 Spring", "2027-01-15", "2027-06-15")) {}

        assertEquals("2027-1 Spring", viewModel.state.value.periods.single().name)
        assertTrue(viewModel.state.value.plans.all { it.period.name == "2027-1 Spring" })
    }

    @Test
    fun `si el periodo está en uso no se borra y sale el mensaje`() {
        val api = FakeApi()
        val viewModel = AcademicsViewModel(api)
        viewModel.openPlans()
        api.error = httpError(409, """{"error":{"code":"CONFLICT","message":"You cannot delete this period because it has academic plans."}}""")

        viewModel.deletePeriod("p1")

        assertEquals("You cannot delete this period because it has academic plans.", viewModel.state.value.error)
        assertEquals(1, viewModel.state.value.periods.size)
    }

    @Test
    fun `borrar un periodo sin uso lo quita de la lista`() {
        val viewModel = AcademicsViewModel(FakeApi())
        viewModel.openPlans()
        viewModel.savePeriod(null, PeriodRequest("Test", "2028-01-01", "2028-02-01")) {}

        viewModel.deletePeriod("p2")

        assertFalse(viewModel.state.value.periods.any { it.name == "Test" })
    }

    @Test
    fun `al abrir también trae las carreras para el formulario`() {
        val viewModel = AcademicsViewModel(FakeApi())

        viewModel.openPlans()

        assertEquals(listOf("Architecture", "Software Engineering"), viewModel.state.value.careers.map { it.name })
    }

    @Test
    fun `crear un plan lo pone en la lista en orden y cierra el formulario`() {
        val viewModel = AcademicsViewModel(FakeApi())
        viewModel.openPlans()
        var closed = false

        viewModel.savePlan(null, PlanRequest("Civil 2027-1", "p1", listOf("c2"))) { closed = true }

        assertTrue(closed)
        assertEquals(
            listOf("architecture 2027-1", "Civil 2027-1", "Software Engineering 2027-1"),
            viewModel.state.value.plans.map { it.name }
        )
    }

    @Test
    fun `editar un plan cambia nombre y carreras pero no el periodo`() {
        val viewModel = AcademicsViewModel(FakeApi())
        viewModel.openPlans()

        viewModel.savePlan("b", PlanRequest("SE 2027-1", "otro", listOf("c1", "c2"))) {}

        val plan = viewModel.state.value.plans.first { it.planId == "b" }
        assertEquals("SE 2027-1", plan.name)
        assertEquals(2, plan.careers.size)
        assertEquals("p1", plan.period.periodId)
    }

    @Test
    fun `si el nombre se repite sale el mensaje y no se cierra el formulario`() {
        val api = FakeApi()
        val viewModel = AcademicsViewModel(api)
        viewModel.openPlans()
        api.error = httpError(409, """{"error":{"code":"CONFLICT","message":"There is already a plan with that name in this period."}}""")
        var closed = false

        viewModel.savePlan(null, PlanRequest("architecture 2027-1", "p1", listOf("c2"))) { closed = true }

        assertFalse(closed)
        assertEquals("There is already a plan with that name in this period.", viewModel.state.value.error)
        assertEquals(2, viewModel.state.value.plans.size)
    }

    @Test
    fun `borrar un plan lo quita de la lista`() {
        val viewModel = AcademicsViewModel(FakeApi())
        viewModel.openPlans()

        viewModel.deletePlan("a")

        assertEquals(listOf("b"), viewModel.state.value.plans.map { it.planId })
    }

    @Test
    fun `al abrir también trae el catálogo en orden y el límite`() {
        val viewModel = AcademicsViewModel(FakeApi())

        viewModel.openPlans()

        assertEquals(listOf("Algebra", "Physics"), viewModel.state.value.subjects.map { it.name })
        assertEquals(6, viewModel.state.value.limit)
    }

    @Test
    fun `crear una materia la pone en el catálogo en orden y cierra el formulario`() {
        val viewModel = AcademicsViewModel(FakeApi())
        viewModel.openPlans()
        var closed = false

        viewModel.createSubject(SubjectRequest("Calculus", 4.5)) { closed = true }

        assertTrue(closed)
        assertEquals(listOf("Algebra", "Calculus", "Physics"), viewModel.state.value.subjects.map { it.name })
    }

    @Test
    fun `cambiar el límite guarda el nuevo y cierra el diálogo`() {
        val viewModel = AcademicsViewModel(FakeApi())
        viewModel.openPlans()
        var closed = false

        viewModel.saveLimit(8) { closed = true }

        assertTrue(closed)
        assertEquals(8, viewModel.state.value.limit)
    }

    @Test
    fun `si una carrera ya lleva más materias no baja el límite y sale el mensaje`() {
        val api = FakeApi()
        val viewModel = AcademicsViewModel(api)
        viewModel.openPlans()
        api.error = httpError(409, """{"error":{"code":"CONFLICT","message":"A career already has 6 subjects. Remove some before lowering the limit."}}""")
        var closed = false

        viewModel.saveLimit(3) { closed = true }

        assertFalse(closed)
        assertEquals(6, viewModel.state.value.limit)
        assertEquals("A career already has 6 subjects. Remove some before lowering the limit.", viewModel.state.value.error)
    }

    private val monday = ClassTime(DayOfWeek.MONDAY, "08:00", "10:00", "A-101")
    private fun physics(professorId: String = "t1") = PlanSubjectRequest("s1", professorId, listOf("c1"), listOf(monday))

    @Test
    fun `al abrir también trae los profesores en orden`() {
        val viewModel = AcademicsViewModel(FakeApi())

        viewModel.openPlans()

        assertEquals(listOf("Ana López", "Luis García"), viewModel.state.value.professors.map { it.name })
    }

    @Test
    fun `agregar una materia al plan la enseña con sus clases y cierra el formulario`() {
        val viewModel = AcademicsViewModel(FakeApi())
        viewModel.openPlans()
        var closed = false

        viewModel.savePlanSubject("b", null, physics()) { closed = true }

        assertTrue(closed)
        val subject = viewModel.state.value.plans.first { it.planId == "b" }.subjects.single()
        assertEquals("Physics", subject.subject.name)
        assertEquals(listOf(monday), subject.classes)
    }

    @Test
    fun `editar una materia del plan cambia su profesor`() {
        val viewModel = AcademicsViewModel(FakeApi())
        viewModel.openPlans()
        viewModel.savePlanSubject("b", null, physics()) {}

        viewModel.savePlanSubject("b", "ps1", physics(professorId = "t2")) {}

        assertEquals("Luis García", viewModel.state.value.plans.first { it.planId == "b" }.subjects.single().professor)
    }

    @Test
    fun `si hay cruce sale el mensaje y no se cierra el formulario`() {
        val api = FakeApi()
        val viewModel = AcademicsViewModel(api)
        viewModel.openPlans()
        api.error = httpError(409, """{"error":{"code":"CONFLICT","message":"The professor already has a class at that time (Physics, Monday 08:00-10:00)."}}""")
        var closed = false

        viewModel.savePlanSubject("b", null, physics()) { closed = true }

        assertFalse(closed)
        assertEquals("The professor already has a class at that time (Physics, Monday 08:00-10:00).", viewModel.state.value.error)
        assertTrue(viewModel.state.value.plans.first { it.planId == "b" }.subjects.isEmpty())
    }

    @Test
    fun `quitar una materia la saca del plan`() {
        val viewModel = AcademicsViewModel(FakeApi())
        viewModel.openPlans()
        viewModel.savePlanSubject("b", null, physics()) {}

        viewModel.removePlanSubject("ps1")

        assertTrue(viewModel.state.value.plans.first { it.planId == "b" }.subjects.isEmpty())
    }
}
