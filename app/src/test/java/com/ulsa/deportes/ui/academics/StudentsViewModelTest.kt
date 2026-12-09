package com.ulsa.deportes.ui.academics

import com.ulsa.deportes.ui.academics.model.AssignCareerRequest
import com.ulsa.deportes.ui.academics.model.AssignCareerResponse
import com.ulsa.deportes.ui.academics.model.Schedule
import com.ulsa.deportes.ui.academics.model.Student
import com.ulsa.deportes.ui.academics.network.AcademicApi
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

/** Pruebo la lista de alumnos con un servidor falso que guarda la carrera de cada uno. */
@OptIn(ExperimentalCoroutinesApi::class)
class StudentsViewModelTest {

    private class FakeApi : AcademicApi {
        val careers = listOf(Career("c2", "Software Engineering"), Career("c1", "Architecture"))
        val students = mutableListOf(
            Student("u1", "20260001", "Ana Ruiz", null, null),
            Student("u2", "20260002", "Luis García", "c1", "Architecture")
        )
        var error: HttpException? = null

        override suspend fun getSchedule(careerId: String?): Schedule = throw UnsupportedOperationException()

        override suspend fun getCareers() = careers

        override suspend fun getStudents(): List<Student> {
            error?.let { throw it }
            return students.toList()
        }

        override suspend fun assignCareer(userId: String, request: AssignCareerRequest): AssignCareerResponse {
            error?.let { throw it }
            val name = careers.first { it.careerId == request.careerId }.name
            students.replaceAll { if (it.userId == userId) it.copy(careerId = request.careerId, career = name) else it }
            return AssignCareerResponse(userId, request.careerId, name)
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
    fun `al abrir trae los alumnos y las carreras en orden`() {
        val viewModel = AcademicsViewModel(FakeApi())

        viewModel.openStudents()

        assertEquals(2, viewModel.state.value.students.size)
        assertEquals(listOf("Architecture", "Software Engineering"), viewModel.state.value.careers.map { it.name })
    }

    @Test
    fun `asignar carrera cambia solo a ese alumno y cierra el cuadro`() {
        val viewModel = AcademicsViewModel(FakeApi())
        viewModel.openStudents()
        var closed = false

        viewModel.assignCareer("u1", "c2") { closed = true }

        assertTrue(closed)
        val students = viewModel.state.value.students
        assertEquals("Software Engineering", students.first { it.userId == "u1" }.career)
        assertEquals("Architecture", students.first { it.userId == "u2" }.career)
    }

    @Test
    fun `sin permiso muestro el mensaje del servidor y no cierro el cuadro`() {
        val api = FakeApi()
        val viewModel = AcademicsViewModel(api)
        viewModel.openStudents()
        api.error = httpError(403, """{"error":{"code":"FORBIDDEN","message":"You don't have permission to manage academics."}}""")
        var closed = false

        viewModel.assignCareer("u1", "c2") { closed = true }

        assertFalse(closed)
        assertEquals("You don't have permission to manage academics.", viewModel.state.value.error)
        assertNull(viewModel.state.value.students.first { it.userId == "u1" }.career)
    }

    @Test
    fun `sesión vencida al abrir`() {
        val api = FakeApi()
        api.error = httpError(401)
        val viewModel = AcademicsViewModel(api)

        viewModel.openStudents()

        assertTrue(viewModel.state.value.sessionExpired)
    }
}
