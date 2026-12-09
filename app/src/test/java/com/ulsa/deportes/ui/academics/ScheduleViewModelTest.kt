package com.ulsa.deportes.ui.academics

import com.google.gson.Gson
import com.ulsa.deportes.R
import com.ulsa.deportes.ui.academics.model.AssignCareerRequest
import com.ulsa.deportes.ui.academics.model.AssignCareerResponse
import com.ulsa.deportes.ui.academics.model.Period
import com.ulsa.deportes.ui.academics.model.Schedule
import com.ulsa.deportes.ui.academics.model.ScheduleClass
import com.ulsa.deportes.ui.academics.model.ScheduleDay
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.time.DayOfWeek

/** Pruebo el horario con un servidor falso que recuerda qué carrera le pidieron. */
@OptIn(ExperimentalCoroutinesApi::class)
class ScheduleViewModelTest {

    private class FakeApi : AcademicApi {
        val careers = listOf(Career("c2", "Software Engineering"), Career("c1", "Architecture"))
        var askedCareer: String? = "nada"
        var error: HttpException? = null

        override suspend fun getSchedule(careerId: String?): Schedule {
            askedCareer = careerId
            error?.let { throw it }
            // Sin carrera, el servidor usa la del alumno; aquí digo que es la c2.
            val career = careers.first { it.careerId == (careerId ?: "c2") }
            return Schedule(career, period, listOf(ScheduleDay(DayOfWeek.MONDAY, listOf(mathClass))))
        }

        override suspend fun getCareers() = careers

        // Los alumnos no se usan en estas pruebas; están en StudentsViewModelTest.
        override suspend fun getStudents(): List<Student> = emptyList()

        override suspend fun assignCareer(userId: String, request: AssignCareerRequest) =
            AssignCareerResponse(userId, request.careerId, "")
    }

    private companion object {
        val period = Period("p1", "2027-1", "2027-01-15", "2027-05-30")
        val mathClass = ScheduleClass("ps1", "Math", "Luis García", "08:00", "10:00", null)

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
    fun `el alumno abre el de su carrera sin mandar carrera`() {
        val api = FakeApi()
        val viewModel = AcademicsViewModel(api)

        viewModel.openSchedule(isStudent = true)

        assertNull(api.askedCareer)
        assertEquals("Software Engineering", viewModel.state.value.schedule?.career?.name)
        // No le doy la lista de carreras, así no puede ver otras.
        assertTrue(viewModel.state.value.careers.isEmpty())
    }

    @Test
    fun `los demás abren la primera carrera en orden alfabético`() {
        val api = FakeApi()
        val viewModel = AcademicsViewModel(api)

        viewModel.openSchedule(isStudent = false)

        assertEquals("c1", api.askedCareer)
        assertEquals(listOf("Architecture", "Software Engineering"), viewModel.state.value.careers.map { it.name })
    }

    @Test
    fun `elegir otra carrera cambia el horario`() {
        val viewModel = AcademicsViewModel(FakeApi())
        viewModel.openSchedule(isStudent = false)

        viewModel.loadSchedule("c2")

        assertEquals("Software Engineering", viewModel.state.value.schedule?.career?.name)
    }

    @Test
    fun `el alumno sin carrera ve el mensaje del servidor`() {
        val api = FakeApi()
        api.error = httpError(404, """{"error":{"code":"NOT_FOUND","message":"You don't have a career assigned yet."}}""")
        val viewModel = AcademicsViewModel(api)

        viewModel.openSchedule(isStudent = true)

        assertEquals("You don't have a career assigned yet.", viewModel.state.value.error)
        assertTrue(viewModel.state.value.careers.isEmpty()) // y no puede elegir otra carrera
    }

    @Test
    fun `sesión vencida y error del servidor`() {
        val api = FakeApi()
        val viewModel = AcademicsViewModel(api)

        api.error = httpError(503)
        viewModel.loadSchedule("c1")
        assertEquals(R.string.teams_admin_server_error, viewModel.state.value.errorRes)

        api.error = httpError(401)
        viewModel.loadSchedule("c1")
        assertTrue(viewModel.state.value.sessionExpired)
    }

    @Test
    fun `el JSON del servidor se convierte bien`() {
        // Así lo manda el servidor (GUIA_ANDROID_ACADEMICO.md); reviso que el día y el salón nulo salgan bien.
        val json = """{"career":{"career_id":"c2","name":"Software Engineering"},
            "period":{"period_id":"p1","name":"2027-1","start_date":"2027-01-15","end_date":"2027-05-30"},
            "days":[{"day":"MONDAY","classes":[{"plan_subject_id":"ps1","subject":"Math","professor":"Luis García",
            "start_time":"08:00","end_time":"10:00","classroom":null}]}]}"""

        val schedule = Gson().fromJson(json, Schedule::class.java)

        assertEquals(DayOfWeek.MONDAY, schedule.days[0].day)
        assertEquals("08:00", schedule.days[0].classes[0].startTime)
        assertNull(schedule.days[0].classes[0].classroom)
    }
}
