package com.ulsa.deportes.ui.academics.view

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ulsa.deportes.R
import com.ulsa.deportes.ui.academics.model.Schedule
import com.ulsa.deportes.ui.academics.model.ScheduleClass
import com.ulsa.deportes.ui.academics.model.ScheduleDay
import com.ulsa.deportes.ui.academics.viewmodel.AcademicsViewModel
import com.ulsa.deportes.ui.auth.data.SessionPreferences
import com.ulsa.deportes.ui.components.OptionField
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.network.TeamsApiClient
import java.time.format.TextStyle
import java.util.Locale

private val Blue = Color(0xFF1A73E8)
private val Red = Color(0xFFD32F2F)
private val Gray = Color(0xFF6B7280)

// Medidas de la tabla: cada hora mide lo mismo, así una clase de 2 horas ocupa el doble.
private val HOUR_HEIGHT = 72.dp
private val HEADER_HEIGHT = 32.dp
private val DAY_WIDTH = 120.dp
private val HOURS_WIDTH = 48.dp

// Cada materia lleva siempre el mismo color de esta lista.
private val SUBJECT_COLORS = listOf(
    Color(0xFF0D47A1), Color(0xFF2E7D32), Color(0xFF6A1B9A), Color(0xFFBF360C),
    Color(0xFF00695C), Color(0xFFAD1457), Color(0xFF4E342E), Color(0xFF37474F)
)

/** La tabla de la semana con las clases de una carrera. La ven todos. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleView(onBack: () -> Unit = {}, onSessionExpired: () -> Unit = {}) {
    val context = LocalContext.current
    // Solo lo uso para saber cuál horario abrir primero; el servidor sabe mi carrera.
    val isStudent = remember { SessionPreferences(context).role() == "ESTUDIANTE" }
    val api = remember { TeamsApiClient.createAcademic(context) }
    val viewModel: AcademicsViewModel = viewModel(factory = AcademicsViewModel.Factory(api))
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) { viewModel.openSchedule(isStudent) }
    LaunchedEffect(state.sessionExpired) {
        if (state.sessionExpired) onSessionExpired()
    }

    val errorText = state.error ?: state.errorRes?.let { stringResource(it) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.schedule_title), fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.teams_back))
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
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // El alumno solo ve su carrera, sin poder cambiarla. Los demás eligen cuál ver.
            if (isStudent) {
                state.schedule?.let {
                    Text(it.career.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            } else {
                OptionField(
                    label = stringResource(R.string.schedule_career),
                    value = state.schedule?.career?.name.orEmpty(),
                    options = state.careers.map { it.name },
                    onPick = { name ->
                        state.careers.firstOrNull { it.name == name }?.let { viewModel.loadSchedule(it.careerId) }
                    }
                )
            }

            if (state.isLoading) {
                LinearProgressIndicator(color = Blue, modifier = Modifier.fillMaxWidth())
            }
            errorText?.let { Text(it, color = Red) }

            state.schedule?.let { schedule ->
                Text(
                    stringResource(R.string.schedule_period, schedule.period.name),
                    fontWeight = FontWeight.Bold
                )
                ScheduleGrid(schedule)
            }
        }
    }
}

// "08:30" -> 510 minutos desde las 00:00.
private fun minutesOf(time: String): Int = time.substring(0, 2).toInt() * 60 + time.substring(3, 5).toInt()

private fun heightOf(minutes: Int): Dp = HOUR_HEIGHT * (minutes / 60f)

@Composable
private fun ScheduleGrid(schedule: Schedule) {
    val classes = schedule.days.flatMap { it.classes }
    if (classes.isEmpty()) {
        Text(stringResource(R.string.schedule_empty), color = Gray)
        return
    }

    // La tabla empieza en la primera clase de la semana y termina en la última.
    val firstHour = classes.minOf { minutesOf(it.startTime) } / 60
    val lastHour = (classes.maxOf { minutesOf(it.endTime) } + 59) / 60
    val subjects = classes.map { it.subject }.distinct()

    Row(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        // Las horas se quedan fijas a la izquierda.
        Column(modifier = Modifier.width(HOURS_WIDTH)) {
            Spacer(modifier = Modifier.height(HEADER_HEIGHT))
            (firstHour until lastHour).forEach { hour ->
                Text(
                    String.format(Locale.ROOT, "%02d:00", hour),
                    style = MaterialTheme.typography.labelSmall,
                    color = Gray,
                    modifier = Modifier.height(HOUR_HEIGHT)
                )
            }
        }
        // Y los días se deslizan hacia los lados.
        Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
            schedule.days.forEach { DayColumn(it, firstHour, lastHour, subjects) }
        }
    }
}

@Composable
private fun DayColumn(day: ScheduleDay, firstHour: Int, lastHour: Int, subjects: List<String>) {
    Column(modifier = Modifier.width(DAY_WIDTH)) {
        Text(
            day.day.getDisplayName(TextStyle.FULL, Locale.ENGLISH),
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(HEADER_HEIGHT)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(HOUR_HEIGHT * (lastHour - firstHour))
                .border(0.5.dp, Color.LightGray)
        ) {
            day.classes.forEach { item ->
                val start = minutesOf(item.startTime)
                ClassCard(
                    item = item,
                    color = SUBJECT_COLORS[subjects.indexOf(item.subject) % SUBJECT_COLORS.size],
                    modifier = Modifier
                        .offset(y = heightOf(start - firstHour * 60))
                        .fillMaxWidth()
                        .height(heightOf(minutesOf(item.endTime) - start))
                )
            }
        }
    }
}

@Composable
private fun ClassCard(item: ScheduleClass, color: Color, modifier: Modifier) {
    Column(
        modifier = modifier
            .padding(2.dp)
            .background(color, RoundedCornerShape(8.dp))
            .padding(4.dp)
    ) {
        // Si la clase es corta y no cabe todo, por lo menos se ve la materia.
        Text(
            item.subject,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelMedium
        )
        listOfNotNull("${item.startTime}-${item.endTime}", item.classroom, item.professor).forEach {
            Text(
                it,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}
