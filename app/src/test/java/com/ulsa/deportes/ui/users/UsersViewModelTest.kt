package com.ulsa.deportes.ui.users

import com.ulsa.deportes.R
import com.ulsa.deportes.ui.users.model.AppUser
import com.ulsa.deportes.ui.users.model.Coordinator
import com.ulsa.deportes.ui.users.model.PermissionsRequest
import com.ulsa.deportes.ui.users.model.RoleRequest
import com.ulsa.deportes.ui.users.network.UsersApi
import com.ulsa.deportes.ui.users.viewmodel.UsersViewModel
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

/** Pruebo la pantalla Users con un servidor falso que guarda los roles y permisos en memoria. */
@OptIn(ExperimentalCoroutinesApi::class)
class UsersViewModelTest {

    private class FakeApi : UsersApi {
        val users = mutableListOf(
            AppUser("u1", "20260001", "Ana Ruiz", "ESTUDIANTE"),
            AppUser("u2", "20260002", "Luis García", "COORDINADOR")
        )
        val coordinators = mutableMapOf("u2" to Coordinator("u2", "Luis García", sports = true, academics = false))
        var roleError: HttpException? = null
        var permissionsError: HttpException? = null
        var permissionCalls = 0

        override suspend fun getUsers() = users.toList()

        override suspend fun getRoles() = listOf("ADMIN", "COORDINADOR", "ESTUDIANTE")

        override suspend fun changeRole(userId: String, request: RoleRequest): AppUser {
            roleError?.let { throw it }
            val updated = users.first { it.userId == userId }.copy(role = request.role)
            users.replaceAll { if (it.userId == userId) updated else it }
            // Igual que el servidor: al cambiar de rol se pierden los permisos.
            coordinators.remove(userId)
            return updated
        }

        override suspend fun getCoordinators() = coordinators.values.toList()

        override suspend fun changePermissions(id: String, request: PermissionsRequest): Coordinator {
            permissionCalls++
            permissionsError?.let { throw it }
            val name = users.first { it.userId == id }.name
            return Coordinator(id, name, request.sports, request.academics).also { coordinators[id] = it }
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
    fun `al cargar trae usuarios, roles y permisos`() {
        val viewModel = UsersViewModel(FakeApi())
        viewModel.load()

        val state = viewModel.state.value
        assertEquals(2, state.users.size)
        assertEquals(3, state.roles.size)
        assertTrue(state.coordinators["u2"]?.sports == true)
    }

    @Test
    fun `volver coordinador a un alumno guarda el rol y luego sus permisos`() {
        val api = FakeApi()
        val viewModel = UsersViewModel(api)
        viewModel.load()
        var closed = false

        viewModel.save(api.users[0], "COORDINADOR", sports = false, academics = true) { closed = true }

        assertTrue(closed)
        val state = viewModel.state.value
        assertEquals("COORDINADOR", state.users.first { it.userId == "u1" }.role)
        assertTrue(state.coordinators["u1"]?.academics == true)
        assertFalse(state.coordinators["u1"]?.sports == true)
    }

    @Test
    fun `cambiar solo los permisos no toca el rol`() {
        val api = FakeApi()
        val viewModel = UsersViewModel(api)
        viewModel.load()
        api.roleError = httpError(500) // si llamara a cambiar el rol, fallaría

        viewModel.save(api.users[1], "COORDINADOR", sports = false, academics = false) {}

        assertNull(viewModel.state.value.errorRes)
        assertFalse(viewModel.state.value.coordinators["u2"]?.sports == true)
    }

    @Test
    fun `quitarle lo de coordinador borra sus permisos y no los manda`() {
        val api = FakeApi()
        val viewModel = UsersViewModel(api)
        viewModel.load()

        viewModel.save(api.users[1], "ESTUDIANTE", sports = true, academics = true) {}

        assertNull(viewModel.state.value.coordinators["u2"])
        assertEquals(0, api.permissionCalls)
    }

    @Test
    fun `si el servidor rechaza muestro su mensaje y no cierro el cuadro`() {
        val api = FakeApi()
        val viewModel = UsersViewModel(api)
        viewModel.load()
        api.roleError = httpError(403, """{"error":{"code":"FORBIDDEN","message":"You can't change your own role."}}""")
        var closed = false

        viewModel.save(api.users[0], "ADMIN", sports = false, academics = false) { closed = true }

        assertFalse(closed)
        assertEquals("You can't change your own role.", viewModel.state.value.error)
    }

    @Test
    fun `si se guardó el rol pero fallaron los permisos el rol nuevo ya se ve`() {
        val api = FakeApi()
        val viewModel = UsersViewModel(api)
        viewModel.load()
        api.permissionsError = httpError(503)

        viewModel.save(api.users[0], "COORDINADOR", sports = true, academics = false) {}

        val state = viewModel.state.value
        assertEquals(R.string.teams_admin_server_error, state.errorRes)
        assertEquals("COORDINADOR", state.users.first { it.userId == "u1" }.role)
    }

    @Test
    fun `sesión vencida`() {
        val api = FakeApi()
        val viewModel = UsersViewModel(api)
        api.roleError = httpError(401)

        viewModel.save(api.users[0], "PROFESOR", sports = false, academics = false) {}

        assertTrue(viewModel.state.value.sessionExpired)
    }
}
