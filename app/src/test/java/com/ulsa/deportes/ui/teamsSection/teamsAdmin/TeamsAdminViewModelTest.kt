package com.ulsa.deportes.ui.teamsSection.teamsAdmin

import com.ulsa.deportes.R
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.AssignCoachRequest
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.Coach
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.DeleteTeamResponse
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.MyPermissions
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.TeamCategory
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.TeamRequest
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.TeamResponse
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.TeamStatus
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.network.TeamsApi
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.viewmodel.TeamsAdminViewModel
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

/** Pruebo la pantalla de equipos con un servidor falso que guarda todo en una lista. */
@OptIn(ExperimentalCoroutinesApi::class)
class TeamsAdminViewModelTest {

    private class FakeApi : TeamsApi {
        val teams = mutableListOf<TeamResponse>()
        var error: HttpException? = null

        private fun check() = error?.let { throw it }

        override suspend fun getTeams(): List<TeamResponse> = teams.toList()

        override suspend fun createTeam(request: TeamRequest): TeamResponse {
            check()
            return team("t${teams.size + 1}", request.name).also { teams += it }
        }

        override suspend fun updateTeam(id: String, request: TeamRequest): TeamResponse {
            check()
            val updated = team(id, request.name)
            teams.replaceAll { if (it.teamId == id) updated else it }
            return updated
        }

        override suspend fun deleteTeam(id: String): DeleteTeamResponse {
            check()
            teams.removeAll { it.teamId == id }
            return DeleteTeamResponse(id, true)
        }

        val coaches = listOf(Coach("c1", "Ana Ruiz"))

        override suspend fun getCoaches(): List<Coach> = coaches

        override suspend fun assignCoach(id: String, request: AssignCoachRequest): TeamResponse {
            val name = coaches.first { it.coachId == request.coachId }.name
            return setCoach(id, request.coachId, name)
        }

        override suspend fun removeCoach(id: String): TeamResponse = setCoach(id, null, "")

        private fun setCoach(id: String, coachId: String?, name: String): TeamResponse {
            val updated = teams.first { it.teamId == id }.copy(coachId = coachId, coachName = name)
            teams.replaceAll { if (it.teamId == id) updated else it }
            return updated
        }

        override suspend fun getMyPermissions() = MyPermissions()
    }

    private companion object {
        fun team(id: String, name: String) = TeamResponse(
            id, name, "Fútbol", TeamCategory.MEN, "", null, "", 20, 0, 20, TeamStatus.AVAILABLE, false
        )

        fun request(name: String) = TeamRequest(name, "Fútbol", TeamCategory.MEN)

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
    fun `crear, editar y borrar actualizan la lista`() {
        val api = FakeApi()
        val viewModel = TeamsAdminViewModel(api)
        var closed = false

        viewModel.saveTeam(null, request("Halcones")) { closed = true }
        assertTrue(closed)
        assertEquals(listOf("Halcones"), viewModel.state.value.teams.map { it.name })

        viewModel.saveTeam("t1", request("Águilas")) {}
        assertEquals(listOf("Águilas"), viewModel.state.value.teams.map { it.name })

        viewModel.deleteTeam("t1")
        assertTrue(viewModel.state.value.teams.isEmpty())
    }

    @Test
    fun `al crear con entrenador se lo asigna con su nombre`() {
        val api = FakeApi()
        val viewModel = TeamsAdminViewModel(api)

        viewModel.saveTeam(null, request("Halcones"), coachId = "c1") {}

        assertEquals("Ana Ruiz", viewModel.state.value.teams.single().coachName)
    }

    @Test
    fun `al elegir sin entrenador se lo quita`() {
        val api = FakeApi()
        api.teams += team("t1", "Halcones").copy(coachId = "c1", coachName = "Ana Ruiz")
        val viewModel = TeamsAdminViewModel(api)

        viewModel.saveTeam("t1", request("Halcones"), coachId = null, oldCoachId = "c1") {}

        assertEquals(null, viewModel.state.value.teams.single().coachId)
    }

    @Test
    fun `un equipo repetido muestra el mensaje del servidor y no cierra el formulario`() {
        val api = FakeApi()
        val viewModel = TeamsAdminViewModel(api)
        api.error = httpError(409, """{"error":{"code":"CONFLICT","message":"A team with that name already exists."}}""")
        var closed = false

        viewModel.saveTeam(null, request("Halcones")) { closed = true }

        assertFalse(closed)
        assertEquals("A team with that name already exists.", viewModel.state.value.error)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun `sin permiso muestra mi mensaje`() {
        val api = FakeApi()
        val viewModel = TeamsAdminViewModel(api)
        api.error = httpError(403)

        viewModel.deleteTeam("t1")

        assertEquals(R.string.teams_admin_no_permission, viewModel.state.value.errorRes)
    }

    @Test
    fun `si ya lo habian borrado recargo la lista`() {
        val api = FakeApi()
        api.teams += team("t1", "Halcones")
        val viewModel = TeamsAdminViewModel(api)
        api.teams.clear()
        api.error = httpError(404, """{"error":{"code":"NOT_FOUND","message":"That team does not exist."}}""")

        viewModel.deleteTeam("t1")

        assertTrue(viewModel.state.value.teams.isEmpty())
        assertEquals("That team does not exist.", viewModel.state.value.error)
    }

    @Test
    fun `si la sesion vencio manda al login`() {
        val api = FakeApi()
        val viewModel = TeamsAdminViewModel(api)
        api.error = httpError(401)

        viewModel.saveTeam(null, request("Halcones")) {}

        assertTrue(viewModel.state.value.sessionExpired)
    }
}
