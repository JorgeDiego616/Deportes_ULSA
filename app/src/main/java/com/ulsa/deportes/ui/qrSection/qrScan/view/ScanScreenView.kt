package com.ulsa.deportes.ui.qrSection.qrScan.view

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.zxing.client.android.Intents
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.ulsa.deportes.R
import com.ulsa.deportes.ui.qrSection.qrHome.model.getFormattedDate
import com.ulsa.deportes.ui.qrSection.qrHome.model.getFormattedTimeRange
import com.ulsa.deportes.ui.qrSection.qrHome.network.QrDependencies
import com.ulsa.deportes.ui.qrSection.qrScan.viewmodel.ScanResult
import com.ulsa.deportes.ui.qrSection.qrScan.viewmodel.ScanViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val Blue = Color(0xFF1A73E8)
private val Green = Color(0xFF1F7A4D)
private val Red = Color(0xFFD32F2F)
private val Orange = Color(0xFFBF5600)

/** Aquí elijo el evento, abro la cámara y veo si la persona puede pasar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanScreenView(
    onBack: () -> Unit = {},
    onSessionExpired: () -> Unit = {}
) {
    val context = LocalContext.current
    val api = remember { QrDependencies.createCheckInApi(context) }
    val viewModel: ScanViewModel = viewModel(factory = ScanViewModel.Factory(api))
    val state by viewModel.state.collectAsState()

    // Uso rememberSaveable para no perder el evento si Android cierra mi pantalla al abrir la cámara.
    var eventId by rememberSaveable { mutableStateOf<String?>(null) }

    val camera = rememberLauncherForActivityResult(ScanContract()) { scan ->
        val token = scan.contents
        val id = eventId
        if (token != null && id != null) {
            viewModel.checkIn(id, token)
        } else if (scan.originalIntent?.hasExtra(Intents.Scan.MISSING_CAMERA_PERMISSION) == true) {
            Toast.makeText(context, context.getString(R.string.scan_camera_permission), Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(Unit) { viewModel.loadEvents() }
    LaunchedEffect(state.sessionExpired) {
        if (state.sessionExpired) {
            Toast.makeText(context, context.getString(R.string.scan_session_expired), Toast.LENGTH_LONG).show()
            onSessionExpired()
        }
    }

    fun backToEvents() {
        viewModel.clearResult()
        eventId = null
    }

    // Con un evento abierto, el botón de atrás del celular me regresa a la lista.
    BackHandler(enabled = eventId != null) { backToEvents() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.scan_title), fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = { if (eventId != null) backToEvents() else onBack() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.qr_cd_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White,
                    titleContentColor = Color(0xFF1A1A1A),
                    navigationIconContentColor = Blue
                )
            )
        },
        containerColor = Color.White
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.isLoadingEvents || state.isChecking) {
                LinearProgressIndicator(color = Blue, modifier = Modifier.fillMaxWidth())
            }

            if (eventId == null) {
                Text(
                    stringResource(R.string.scan_choose_event),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1A1A1A)
                )
                state.eventsError?.let {
                    Text(stringResource(it), color = Red)
                    TextButton(onClick = { viewModel.loadEvents() }) {
                        Text(stringResource(R.string.scan_retry), color = Blue)
                    }
                }
                if (state.eventsLoaded && state.events.isEmpty()) {
                    Text(stringResource(R.string.scan_no_events), color = Color(0xFF6B7280))
                }
                LazyColumn {
                    items(state.events, key = { it.eventId }) { event ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { eventId = event.eventId }
                                .padding(vertical = 12.dp)
                        ) {
                            Text(event.title, fontWeight = FontWeight.Bold, color = Color(0xFF1A1A1A))
                            Text(
                                "${event.getFormattedDate()} · ${event.getFormattedTimeRange()}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF4B5563)
                            )
                            Text(
                                event.venue,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF4B5563)
                            )
                        }
                        HorizontalDivider()
                    }
                }
            } else {
                Text(
                    state.events.find { it.eventId == eventId }?.title.orEmpty(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1A1A1A)
                )
                state.result?.let { ResultCard(it) }

                val prompt = stringResource(R.string.scan_prompt)
                Button(
                    onClick = {
                        viewModel.clearResult()
                        camera.launch(
                            ScanOptions()
                                .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                                .setCaptureActivity(PortraitCaptureActivity::class.java)
                                .setOrientationLocked(false) // la vertical ya la puse en el Manifest
                                .setPrompt(prompt)
                                .setBeepEnabled(false) // porque suena aunque el pase no sirva
                        )
                    },
                    enabled = !state.isChecking,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Blue, contentColor = Color.White),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(
                        stringResource(if (state.result == null) R.string.scan_button else R.string.scan_next),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ResultCard(result: ScanResult) {
    when (result) {
        is ScanResult.Accepted -> ColorCard(
            color = Green,
            icon = Icons.Filled.CheckCircle,
            title = stringResource(R.string.scan_granted),
            lines = listOf(result.data.attendeeName, "${campusTime(result.data.checkedInAt)} · ${result.data.gate}")
        )
        is ScanResult.Rejected -> ColorCard(
            color = Red,
            icon = Icons.Filled.Cancel,
            title = stringResource(R.string.scan_denied),
            lines = listOf(result.message ?: stringResource(R.string.scan_invalid))
        )
        is ScanResult.Failed -> ColorCard(
            color = Orange,
            icon = Icons.Filled.Warning,
            title = stringResource(R.string.scan_failed),
            lines = listOf(stringResource(result.messageRes))
        )
    }
}

// Además del color le puse ícono y texto, por si alguien no distingue el verde del rojo.
@Composable
private fun ColorCard(color: Color, icon: ImageVector, title: String, lines: List<String>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = color, contentColor = Color.White)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(48.dp))
            Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            lines.forEach { Text(it, style = MaterialTheme.typography.titleMedium) }
        }
    }
}

// Paso la hora del servidor (UTC) a la del campus.
private fun campusTime(iso: String): String = try {
    Instant.parse(iso)
        .atZone(ZoneId.of("America/Mexico_City"))
        .format(DateTimeFormatter.ofPattern("HH:mm"))
} catch (e: Exception) {
    ""
}
