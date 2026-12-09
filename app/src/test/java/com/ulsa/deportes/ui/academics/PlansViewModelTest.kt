package com.ulsa.deportes.ui.academics

import com.ulsa.deportes.ui.academics.model.DeletePeriodResponse
import com.ulsa.deportes.ui.academics.model.Period
import com.ulsa.deportes.ui.academics.model.PeriodRequest
import com.ulsa.deportes.ui.academics.model.Plan
import com.ulsa.deportes.ui.academics.viewmodel.AcademicsViewModel
import com.ulsa.deportes.ui.teamsSection.enrollment.model.Career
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
        val plans = listOf(
            Plan("b", "Software Engineering 2027-1", periods[0], listOf(Career("c1", "Software Engineering")), emptyList()),
            Plan("a", "architecture 2027-1", periods[0], emptyList(), emptyList())
        )
        var error: HttpException? = null

        override suspend fun getPlans() = plans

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
}
