package com.ulsa.deportes.ui.qrSection.qrScan

import com.ulsa.deportes.R
import com.ulsa.deportes.ui.qrSection.qrHome.model.EventCategory
import com.ulsa.deportes.ui.qrSection.qrHome.model.EventResponse
import com.ulsa.deportes.ui.qrSection.qrScan.model.CheckInRequest
import com.ulsa.deportes.ui.qrSection.qrScan.model.CheckInResponse
import com.ulsa.deportes.ui.qrSection.qrScan.network.CheckInApi
import com.ulsa.deportes.ui.qrSection.qrScan.viewmodel.ScanResult
import com.ulsa.deportes.ui.qrSection.qrScan.viewmodel.ScanViewModel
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
import java.io.IOException

/** Pruebo el escáner con un servidor falso, para no necesitar la cámara ni internet. */
@OptIn(ExperimentalCoroutinesApi::class)
class ScanViewModelTest {

    private val accepted = CheckInResponse("r1", "Ana Ruiz", "2026-12-09T00:05:00.000Z", "Puerta principal")

    private class FakeApi(
        private val events: List<EventResponse> = emptyList(),
        private val onCheckIn: () -> CheckInResponse
    ) : CheckInApi {
        override suspend fun getEvents(): List<EventResponse> = events
        override suspend fun checkIn(eventId: String, request: CheckInRequest): CheckInResponse = onCheckIn()
    }

    private fun httpError(code: Int, body: String = "") =
        HttpException(Response.error<Any>(code, body.toResponseBody(null)))

    private fun scan(onCheckIn: () -> CheckInResponse) =
        ScanViewModel(FakeApi(onCheckIn = onCheckIn)).apply { checkIn("e1", "token") }.state.value

    private fun event(id: String, token: String) = EventResponse(
        id, "Evento", EventCategory.DEPORTIVO, "Sede", "2026-12-15", "18:00", "20:00",
        "Ana", "1", "", 10, token, ""
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `solo muestra los eventos que puedo escanear`() {
        val api = FakeApi(listOf(event("mio", "abc"), event("ajeno", ""))) { accepted }
        val viewModel = ScanViewModel(api)
        viewModel.loadEvents()
        assertEquals(listOf("mio"), viewModel.state.value.events.map { it.eventId })
    }

    @Test
    fun `un pase valido sale aceptado`() {
        val state = scan { accepted }
        assertEquals(ScanResult.Accepted(accepted), state.result)
        assertFalse(state.isChecking)
    }

    @Test
    fun `un pase usado sale rechazado con la razon del servidor`() {
        val body = """{"error":{"code":"CONFLICT","message":"This QR code was already used."}}"""
        val state = scan { throw httpError(409, body) }
        assertEquals(ScanResult.Rejected("This QR code was already used."), state.result)
    }

    @Test
    fun `sin internet no dice que el pase este mal`() {
        val state = scan { throw IOException() }
        assertEquals(ScanResult.Failed(R.string.error_no_connection), state.result)
    }

    @Test
    fun `un evento ajeno no dice que el pase este mal`() {
        val state = scan { throw httpError(403) }
        assertEquals(ScanResult.Failed(R.string.scan_error_not_owner), state.result)
    }

    @Test
    fun `si la sesion vencio manda al login`() {
        val state = scan { throw httpError(401) }
        assertTrue(state.sessionExpired)
        assertNull(state.result)
    }
}
