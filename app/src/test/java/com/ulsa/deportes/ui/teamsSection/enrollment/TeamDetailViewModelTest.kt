package com.ulsa.deportes.ui.teamsSection.enrollment

import com.ulsa.deportes.R
import com.ulsa.deportes.ui.teamsSection.enrollment.model.CapacityRequest
import com.ulsa.deportes.ui.teamsSection.enrollment.model.Career
import com.ulsa.deportes.ui.teamsSection.enrollment.model.EnrollmentRequest
import com.ulsa.deportes.ui.teamsSection.enrollment.model.EnrollmentResponse
import com.ulsa.deportes.ui.teamsSection.enrollment.network.EnrollmentApi
import com.ulsa.deportes.ui.teamsSection.enrollment.viewmodel.TeamDetailViewModel
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.TeamCategory
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.TeamResponse
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.TeamStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

/** Pruebo el detalle del equipo con un servidor falso que lleva la cuenta de los lugares. */
@OptIn(ExperimentalCoroutinesApi::class)
class TeamDetailViewModelTest {

    private class FakeApi(capacity: Int = 2) : EnrollmentApi {
        var team = team(capacity, enrolled = 0, mine = false)
        var error: HttpException? = null
        var enrolledCalls = 0

        private fun check() = error?.let { throw it }

        override suspend fun getTeam(id: String): TeamResponse = team

        override suspend fun enroll(id: String, request: EnrollmentRequest): EnrollmentResponse {
            check()
            team = team(team.capacity, team.enrolled + 1, mine = true)
            return EnrollmentResponse(
                "e1", request.firstName, request.lastName, request.studentId,
                request.career, request.semester, "2026-12-08T10:00:00Z", team
            )
        }

        override suspend fun dropOut(id: String): TeamResponse {
            check()
            team = team(team.capacity, team.enrolled - 1, mine = false)
            return team
        }

        override suspend fun getEnrolled(id: String): List<EnrollmentResponse> {
            check()
            enrolledCalls++
            return listOf(EnrollmentResponse("e1", "Ana", "Ruiz", "123456", "Sistemas", 3, "2026-12-08T10:00:00Z"))
        }

        override suspend fun updateCapacity(id: String, request: CapacityRequest): TeamResponse {
            check()
            team = team(request.capacity, team.enrolled, team.alreadyEnrolled)
            return team
        }

        override suspend fun getCareers() = listOf(Career("c2", "sistemas"), Career("c1", "Derecho"))
    }

    private companion object {
        fun team(capacity: Int, enrolled: Int, mine: Boolean) = TeamResponse(
            "t1", "Halcones", "Fútbol", TeamCategory.MEN, "", null, "", capacity, enrolled,
            capacity - enrolled, if (enrolled < capacity) TeamStatus.AVAILABLE else TeamStatus.FULL, mine
        )

        val request = EnrollmentRequest("Ana", "Ruiz", "123456", "Sistemas", 3)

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
    fun `al abrir carga el equipo`() {
        val viewModel = TeamDetailViewModel(FakeApi(), "t1")
        assertEquals("Halcones", viewModel.state.value.team?.name)
    }

    @Test
    fun `inscribirme ocupa un lugar y cierra el formulario`() {
        val viewModel = TeamDetailViewModel(FakeApi(), "t1")
        var closed = false

        viewModel.enroll(request) { closed = true }

        assertTrue(closed)
        assertEquals(1, viewModel.state.value.team?.enrolled)
        assertTrue(viewModel.state.value.team?.alreadyEnrolled == true)
    }

    @Test
    fun `darme de baja libera el lugar`() {
        val viewModel = TeamDetailViewModel(FakeApi(), "t1")
        viewModel.enroll(request) {}

        viewModel.dropOut()

        assertEquals(0, viewModel.state.value.team?.enrolled)
        assertFalse(viewModel.state.value.team?.alreadyEnrolled == true)
    }

    @Test
    fun `si el equipo se llenó muestro el mensaje del servidor y lo vuelvo a pedir`() {
        val api = FakeApi(capacity = 1)
        val viewModel = TeamDetailViewModel(api, "t1")
        // Otro estudiante ocupó el último lugar mientras yo llenaba el formulario.
        api.team = team(1, 1, mine = false)
        api.error = httpError(409, """{"error":{"code":"CONFLICT","message":"This team is full."}}""")
        var closed = false

        viewModel.enroll(request) { closed = true }

        assertFalse(closed)
        assertEquals("This team is full.", viewModel.state.value.error)
        assertEquals(TeamStatus.FULL, viewModel.state.value.team?.status)
    }

    @Test
    fun `cambiar el cupo actualiza el equipo`() {
        val viewModel = TeamDetailViewModel(FakeApi(), "t1")
        var closed = false

        viewModel.updateCapacity(30) { closed = true }

        assertTrue(closed)
        assertEquals(30, viewModel.state.value.team?.capacity)
    }

    @Test
    fun `los inscritos solo se piden al tocar el botón`() {
        val api = FakeApi()
        val viewModel = TeamDetailViewModel(api, "t1")
        assertNull(viewModel.state.value.enrolled)
        assertEquals(0, api.enrolledCalls)

        viewModel.loadEnrolled()
        assertEquals(listOf("Ruiz"), viewModel.state.value.enrolled?.map { it.lastName })

        viewModel.hideEnrolled()
        assertNull(viewModel.state.value.enrolled)
    }

    @Test
    fun `las carreras salen en orden alfabético`() {
        val viewModel = TeamDetailViewModel(FakeApi(), "t1")
        viewModel.loadCareers()
        assertEquals(listOf("Derecho", "sistemas"), viewModel.state.value.careers.map { it.name })
    }

    @Test
    fun `sesión vencida y error del servidor`() {
        val api = FakeApi()
        val viewModel = TeamDetailViewModel(api, "t1")

        api.error = httpError(500)
        viewModel.dropOut()
        assertEquals(R.string.teams_admin_server_error, viewModel.state.value.errorRes)

        api.error = httpError(401)
        viewModel.dropOut()
        assertTrue(viewModel.state.value.sessionExpired)
    }
}
