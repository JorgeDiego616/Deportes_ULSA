// Qué hace: la pestaña de partidos con las tarjetas, la etiqueta de estado y los botones del gestor.
// Por qué lo creé: para cambiar los partidos de ejemplo por los reales del servidor.
package com.ulsa.deportes.ui.matchesSection.matches.view

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ulsa.deportes.R
import com.ulsa.deportes.ui.components.AppImage
import com.ulsa.deportes.ui.components.DateField
import com.ulsa.deportes.ui.components.TimeField
import com.ulsa.deportes.ui.matchesSection.matches.model.MatchRequest
import com.ulsa.deportes.ui.matchesSection.matches.model.MatchResponse
import com.ulsa.deportes.ui.matchesSection.matches.model.MatchTeam
import com.ulsa.deportes.ui.matchesSection.matches.model.STATUS_FINISHED
import com.ulsa.deportes.ui.matchesSection.matches.model.STATUS_LIVE
import com.ulsa.deportes.ui.matchesSection.matches.model.ScoreRequest
import com.ulsa.deportes.ui.matchesSection.matches.viewmodel.MatchesListViewModel
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.TeamResponse
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.network.TeamsApiClient
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.view.rememberMyPermissions
import kotlinx.coroutines.delay
import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val LIVE_RED = Color(0xFFC62828)
private val UPCOMING_BLUE = Color(0xFF1565C0)
private val FAB_BLUE = Color(0xFF1A73E8)
private val FINISHED_BLACK = Color(0xFF212121)
private val SHOW_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")

/** La hora "de ahora" que se actualiza cada 30 s; la uso aquí y en Home para que Upcoming pase a Live solo. */
@Composable
fun rememberNowEvery30s(): Instant {
    val now by produceState(Instant.now()) {
        while (true) { delay(30_000); value = Instant.now() }
    }
    return now
}

@Composable
fun MatchesListView(onSessionExpired: () -> Unit) {
    val context = LocalContext.current
    val viewModel: MatchesListViewModel = viewModel(
        factory = MatchesListViewModel.Factory(TeamsApiClient.createMatches(context), TeamsApiClient.create(context))
    )
    val state by viewModel.state.collectAsState()
    // ADMIN o COORDINADOR con permiso de deportes. El que de verdad decide es el servidor.
    val isManager = rememberMyPermissions().sports
    val now = rememberNowEvery30s()

    // Si mi sesión venció, me manda al login igual que en Teams.
    LaunchedEffect(state.sessionExpired) { if (state.sessionExpired) onSessionExpired() }

    var formFor by remember { mutableStateOf<MatchResponse?>(null) }   // partido que edito
    var creating by remember { mutableStateOf(false) }
    var scoreFor by remember { mutableStateOf<MatchResponse?>(null) }  // finalizar o corregir
    var toDelete by remember { mutableStateOf<MatchResponse?>(null) }
    val errorText = state.error ?: state.errorRes?.let { stringResource(it) }

    Scaffold(
        // Sin insets propios: la barra de abajo ya la acomoda el Scaffold de las pestañas.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (isManager) {
                // El mismo botón redondo y azul que en Teams, para que se vea igual en toda la app.
                FloatingActionButton(
                    onClick = { viewModel.loadTeams(); creating = true },
                    containerColor = FAB_BLUE,
                    contentColor = Color.White
                ) {
                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.match_new))
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Text(
                stringResource(R.string.match_title), style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary
            )
            Text(
                stringResource(R.string.match_subtitle), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))

            when {
                state.isLoading && state.matches.isEmpty() ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                state.matches.isEmpty() -> EmptyMatches()
                else -> LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 88.dp) // para que el botón no tape el último
                ) {
                    items(state.matches, key = { it.matchId }) { match ->
                        MatchCard(
                            match = match,
                            status = match.statusAt(now),
                            isManager = isManager,
                            onEdit = { viewModel.loadTeams(); formFor = match },
                            onScore = { scoreFor = match },
                            onDelete = { toDelete = match }
                        )
                    }
                }
            }
        }
    }

    if (creating || formFor != null) {
        MatchFormDialog(
            match = formFor,
            teams = state.teams,
            isSaving = state.isSaving,
            serverError = errorText,
            onDismiss = { creating = false; formFor = null; viewModel.clearError() },
            onSave = { request -> viewModel.save(formFor?.matchId, request) { creating = false; formFor = null } }
        )
    } else if (scoreFor != null) {
        val match = scoreFor!!
        val finishing = match.status != STATUS_FINISHED
        ScoreDialog(
            match = match,
            title = stringResource(if (finishing) R.string.match_finish else R.string.match_correct_score),
            isSaving = state.isSaving,
            serverError = errorText,
            onDismiss = { scoreFor = null; viewModel.clearError() },
            onSave = { score ->
                if (finishing) viewModel.finish(match.matchId, score) { scoreFor = null }
                else viewModel.correctScore(match.matchId, score) { scoreFor = null }
            }
        )
    } else if (errorText != null) {
        AlertDialog(
            onDismissRequest = viewModel::clearError,
            confirmButton = { TextButton(onClick = viewModel::clearError) { Text(stringResource(R.string.match_ok)) } },
            text = { Text(errorText) }
        )
    }

    toDelete?.let { match ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text(stringResource(R.string.match_delete_title)) },
            text = { Text(stringResource(R.string.match_delete_text, teamName(match.homeTeam), teamName(match.awayTeam))) },
            confirmButton = {
                TextButton(onClick = { viewModel.delete(match.matchId); toDelete = null }) {
                    Text(stringResource(R.string.match_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text(stringResource(R.string.match_cancel)) } }
        )
    }
}

@Composable
private fun EmptyMatches() {
    Column(Modifier.fillMaxWidth().padding(top = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Filled.SportsSoccer, contentDescription = null, modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.outline)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.match_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun teamName(team: MatchTeam?) = team?.name ?: stringResource(R.string.match_deleted_team)

private fun showDate(iso: String?): String = runCatching {
    Instant.parse(iso).atZone(ZoneId.systemDefault()).format(SHOW_FORMAT)
}.getOrDefault("")

@Composable
private fun categoryLabel(category: String) = when (category) {
    "MEN" -> stringResource(R.string.match_category_men)
    "WOMEN" -> stringResource(R.string.match_category_women)
    "MIXED" -> stringResource(R.string.match_category_mixed)
    else -> category
}

/** La tarjeta de un partido. La dejé pública para usarla también en Home (ahí sin botones). */
@Composable
fun MatchCard(
    match: MatchResponse,
    status: String,
    isManager: Boolean,
    onEdit: () -> Unit,
    onScore: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        // Una franja del color del estado arriba para que se note de lejos.
        Box(Modifier.fillMaxWidth().height(6.dp).background(statusColor(status)))
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${match.sport} · ${categoryLabel(match.category)}",
                    style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
                )
                StatusBadge(status)
            }
            Spacer(Modifier.height(14.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                TeamColumn(match.homeTeam, Modifier.weight(1f))
                // El score solo existe cuando terminó; antes enseño "vs".
                val center = if (status == STATUS_FINISHED && match.homeScore != null && match.awayScore != null) {
                    stringResource(R.string.match_score, match.homeScore, match.awayScore)
                } else {
                    stringResource(R.string.match_vs)
                }
                Text(
                    center, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold,
                    color = if (status == STATUS_FINISHED) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary
                )
                TeamColumn(match.awayTeam, Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(6.dp))
                Text(
                    if (status == STATUS_FINISHED) stringResource(R.string.match_finished_at, showDate(match.finishedAt))
                    else stringResource(R.string.match_starts, showDate(match.startsAt)),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (isManager) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    if (status != STATUS_FINISHED) TextButton(onClick = onEdit) { Text(stringResource(R.string.match_edit)) }
                    if (status == STATUS_LIVE) TextButton(onClick = onScore) { Text(stringResource(R.string.match_finish)) }
                    if (status == STATUS_FINISHED) TextButton(onClick = onScore) { Text(stringResource(R.string.match_correct_score)) }
                    TextButton(onClick = onDelete) {
                        Text(stringResource(R.string.match_delete), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

private fun statusColor(status: String) = when (status) {
    STATUS_LIVE -> LIVE_RED
    STATUS_FINISHED -> FINISHED_BLACK
    else -> UPCOMING_BLUE
}

@Composable
fun StatusBadge(status: String) {
    val label = when (status) {
        STATUS_LIVE -> stringResource(R.string.match_status_live)
        STATUS_FINISHED -> stringResource(R.string.match_status_finished)
        else -> stringResource(R.string.match_status_upcoming)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(statusColor(status))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        // En vivo le pongo un puntito que parpadea, como en las transmisiones.
        if (status == STATUS_LIVE) {
            val blink by rememberInfiniteTransition(label = "live").animateFloat(
                initialValue = 1f, targetValue = 0.2f,
                animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "liveDot"
            )
            Box(Modifier.size(8.dp).alpha(blink).clip(CircleShape).background(Color.White))
            Spacer(Modifier.width(6.dp))
        }
        Text(label, color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun TeamColumn(team: MatchTeam?, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(60.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            if (team != null && !team.photoUrl.isNullOrBlank()) {
                AppImage(model = team.photoUrl, contentDescription = team.name, contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize())
            } else {
                Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(32.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(teamName(team), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

// "Fútbol" y "futbol" cuentan como el mismo deporte, igual que en el servidor.
private fun sameSport(a: String, b: String): Boolean {
    fun clean(s: String) = Normalizer.normalize(s, Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "").trim().lowercase()
    return clean(a) == clean(b)
}

@Composable
private fun MatchFormDialog(
    match: MatchResponse?,
    teams: List<TeamResponse>,
    isSaving: Boolean,
    serverError: String?,
    onDismiss: () -> Unit,
    onSave: (MatchRequest) -> Unit
) {
    // Al editar, empiezo con lo que ya tenía el partido (fecha y hora en la zona del celular).
    val startLocal = match?.startsAtInstant()?.atZone(ZoneId.systemDefault())
    var homeId by rememberSaveable { mutableStateOf(match?.homeTeamId) }
    var awayId by rememberSaveable { mutableStateOf(match?.awayTeamId) }
    var date by rememberSaveable { mutableStateOf(startLocal?.toLocalDate()?.toString() ?: "") }   // "2026-12-12"
    var time by rememberSaveable { mutableStateOf(startLocal?.toLocalTime()?.toString()?.take(5) ?: "") } // "18:00"

    val home = teams.firstOrNull { it.teamId == homeId }
    // El visitante solo puede ser del mismo deporte y categoría que el local, y no el mismo equipo.
    val awayOptions = teams.filter {
        home != null && it.teamId != home.teamId && sameSport(it.sport, home.sport) && it.category == home.category
    }
    // Si cambian el local y el visitante ya no es válido, lo quito (en un efecto, no al dibujar).
    LaunchedEffect(homeId, teams) {
        if (awayId != null && home != null && awayOptions.none { it.teamId == awayId }) awayId = null
    }

    val startsAt: Instant? = runCatching {
        LocalDateTime.of(LocalDate.parse(date), LocalTime.parse(time)).atZone(ZoneId.systemDefault()).toInstant()
    }.getOrNull()
    // Solo exijo que sea a futuro si la hora es nueva (al editar sin cambiarla se puede dejar).
    val timeChanged = startsAt != match?.startsAtInstant()
    val dateError = if (startsAt != null && timeChanged && !startsAt.isAfter(Instant.now())) {
        stringResource(R.string.match_future)
    } else null
    val isValid = homeId != null && awayId != null && startsAt != null && dateError == null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (match == null) R.string.match_new else R.string.match_edit_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (teams.isEmpty()) LinearProgressIndicator(Modifier.fillMaxWidth())
                TeamPicker(stringResource(R.string.match_home_team), teams, homeId) { homeId = it }
                TeamPicker(stringResource(R.string.match_away_team), awayOptions, awayId, enabled = home != null) { awayId = it }
                if (home != null && awayOptions.isEmpty()) {
                    Text(stringResource(R.string.match_no_other_teams, home.sport), style = MaterialTheme.typography.bodySmall)
                }
                DateField(label = stringResource(R.string.match_date), value = date, onPick = { date = it },
                    isError = dateError != null, supportingText = dateError)
                TimeField(label = stringResource(R.string.match_start_time), value = time, onPick = { time = it })
                serverError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(enabled = isValid && !isSaving, onClick = {
                onSave(MatchRequest(homeId!!, awayId!!, startsAt!!.toString()))
            }) { Text(stringResource(if (isSaving) R.string.match_saving else R.string.match_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.match_cancel)) } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TeamPicker(
    label: String,
    options: List<TeamResponse>,
    selectedId: String?,
    enabled: Boolean = true,
    onPick: (String) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    val selected = options.firstOrNull { it.teamId == selectedId }
    ExposedDropdownMenuBox(expanded = open, onExpandedChange = { if (enabled) open = it }) {
        OutlinedTextField(
            value = selected?.let { "${it.name} (${it.sport})" } ?: "",
            onValueChange = {}, readOnly = true, enabled = enabled, label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = open) },
            modifier = Modifier.menuAnchor().fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { team ->
                DropdownMenuItem(
                    text = { Text("${team.name} · ${team.sport} · ${categoryLabel(team.category.name)}") },
                    onClick = { onPick(team.teamId); open = false }
                )
            }
        }
    }
}

@Composable
private fun ScoreDialog(
    match: MatchResponse,
    title: String,
    isSaving: Boolean,
    serverError: String?,
    onDismiss: () -> Unit,
    onSave: (ScoreRequest) -> Unit
) {
    var home by rememberSaveable { mutableStateOf(match.homeScore?.toString() ?: "") }
    var away by rememberSaveable { mutableStateOf(match.awayScore?.toString() ?: "") }
    val homeScore = home.toIntOrNull()?.takeIf { it in 0..999 }
    val awayScore = away.toIntOrNull()?.takeIf { it in 0..999 }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(home, { home = it.filter(Char::isDigit).take(3) }, label = { Text(teamName(match.homeTeam)) },
                        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(away, { away = it.filter(Char::isDigit).take(3) }, label = { Text(teamName(match.awayTeam)) },
                        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                if (match.status != STATUS_FINISHED) {
                    Text(stringResource(R.string.match_finish_note), style = MaterialTheme.typography.bodySmall)
                }
                serverError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(enabled = homeScore != null && awayScore != null && !isSaving,
                onClick = { onSave(ScoreRequest(homeScore!!, awayScore!!)) }) {
                Text(stringResource(if (isSaving) R.string.match_saving else R.string.match_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.match_cancel)) } }
    )
}
