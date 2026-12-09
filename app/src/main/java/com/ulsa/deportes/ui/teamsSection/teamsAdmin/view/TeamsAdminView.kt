package com.ulsa.deportes.ui.teamsSection.teamsAdmin.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ulsa.deportes.R
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.Coach
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.TeamCategory
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.TeamRequest
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.TeamResponse
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.network.TeamsApiClient
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.viewmodel.TeamsAdminViewModel

private val Blue = Color(0xFF1A73E8)
private val Red = Color(0xFFD32F2F)
private val Gray = Color(0xFF6B7280)

/** El formulario: si team es null estoy creando, si no, editando. */
private data class TeamForm(val team: TeamResponse?)

/** Aquí el ADMIN o el coordinador con permiso crea, edita y borra equipos. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamsAdminView(
    onBack: () -> Unit = {},
    onSessionExpired: () -> Unit = {}
) {
    val context = LocalContext.current
    val api = remember { TeamsApiClient.create(context) }
    val viewModel: TeamsAdminViewModel = viewModel(factory = TeamsAdminViewModel.Factory(api))
    val state by viewModel.state.collectAsState()

    var form by remember { mutableStateOf<TeamForm?>(null) }
    var teamToDelete by remember { mutableStateOf<TeamResponse?>(null) }

    LaunchedEffect(state.sessionExpired) {
        if (state.sessionExpired) onSessionExpired()
    }

    val errorText = state.error ?: state.errorRes?.let { stringResource(it) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.teams_admin_title), fontWeight = FontWeight.SemiBold) },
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
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    viewModel.clearError()
                    form = TeamForm(null)
                },
                containerColor = Blue,
                contentColor = Color.White
            ) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.teams_admin_new))
            }
        },
        containerColor = Color.White
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            if (state.isLoading) {
                LinearProgressIndicator(color = Blue, modifier = Modifier.fillMaxWidth())
            }
            // Si el formulario está abierto, el error lo enseño ahí.
            if (errorText != null && form == null) {
                Text(errorText, color = Red, modifier = Modifier.padding(vertical = 8.dp))
                TextButton(onClick = { viewModel.loadTeams() }) {
                    Text(stringResource(R.string.scan_retry), color = Blue)
                }
            }
            if (!state.isLoading && state.teams.isEmpty() && errorText == null) {
                Text(stringResource(R.string.teams_admin_empty), color = Gray, modifier = Modifier.padding(vertical = 16.dp))
            }

            LazyColumn(contentPadding = PaddingValues(bottom = 88.dp)) {
                items(state.teams, key = { it.teamId }) { team ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(team.name, fontWeight = FontWeight.Bold, color = Color(0xFF1A1A1A))
                            Text(
                                "${team.sport} · ${teamCategoryName(team.category)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Gray
                            )
                        }
                        IconButton(onClick = {
                            viewModel.clearError()
                            form = TeamForm(team)
                        }) {
                            Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.common_edit), tint = Blue)
                        }
                        IconButton(onClick = { teamToDelete = team }) {
                            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.common_delete), tint = Red)
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }

    form?.let { current ->
        // Cada vez que abro el formulario pido los entrenadores, por si registraron uno nuevo.
        LaunchedEffect(current) { viewModel.loadCoaches() }

        TeamFormDialog(
            team = current.team,
            coaches = state.coaches,
            isSaving = state.isLoading,
            errorText = errorText,
            onDismiss = { form = null },
            onSave = { request, coachId ->
                viewModel.saveTeam(current.team?.teamId, request, coachId, current.team?.coachId) { form = null }
            }
        )
    }

    // Siempre pregunto antes, porque el servidor también borra sus prácticas e inscripciones.
    teamToDelete?.let { team ->
        AlertDialog(
            onDismissRequest = { teamToDelete = null },
            title = { Text(stringResource(R.string.teams_admin_delete_title), fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.teams_admin_delete_message, team.name)) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteTeam(team.teamId)
                        teamToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Red)
                ) {
                    Text(stringResource(R.string.common_delete), color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { teamToDelete = null }) {
                    Text(stringResource(R.string.common_cancel), color = Blue)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TeamFormDialog(
    team: TeamResponse?,
    coaches: List<Coach>,
    isSaving: Boolean,
    errorText: String?,
    onDismiss: () -> Unit,
    onSave: (TeamRequest, String?) -> Unit
) {
    // Al editar lo lleno con lo que ya tenía, porque si mando vacío el servidor lo borra.
    var name by rememberSaveable { mutableStateOf(team?.name.orEmpty()) }
    var sport by rememberSaveable { mutableStateOf(team?.sport.orEmpty()) }
    var category by rememberSaveable { mutableStateOf(team?.category ?: TeamCategory.MIXED) }
    // El entrenador lo elijo de la lista; null = sin entrenador.
    var coachId by rememberSaveable { mutableStateOf(team?.coachId) }
    var coachExpanded by remember { mutableStateOf(false) }
    // Los equipos viejos tienen el nombre escrito a mano, sin un entrenador registrado.
    // Lo conservo mientras no elija otro, para no borrarlo sin querer.
    val oldCoachName = team?.coachName?.takeIf { team.coachId == null && it.isNotBlank() }
    var keepOldCoach by rememberSaveable { mutableStateOf(oldCoachName != null) }
    var photoUrl by rememberSaveable { mutableStateOf(team?.photoUrl.orEmpty()) }
    var categoryExpanded by remember { mutableStateOf(false) }

    val isValid = name.isNotBlank() && sport.isNotBlank()

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = {
            Text(
                stringResource(if (team == null) R.string.teams_admin_new else R.string.teams_admin_edit),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.teams_admin_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = sport,
                    onValueChange = { sport = it },
                    label = { Text(stringResource(R.string.teams_admin_sport)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Uso una lista porque el servidor solo acepta estas 3.
                ExposedDropdownMenuBox(
                    expanded = categoryExpanded,
                    onExpandedChange = { categoryExpanded = it }
                ) {
                    OutlinedTextField(
                        value = teamCategoryName(category),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.teams_admin_category)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = { categoryExpanded = false }
                    ) {
                        TeamCategory.values().forEach { option ->
                            DropdownMenuItem(
                                text = { Text(teamCategoryName(option)) },
                                onClick = {
                                    category = option
                                    categoryExpanded = false
                                }
                            )
                        }
                    }
                }

                // Igual que la categoría: solo puedo elegir entrenadores que existen.
                val noCoach = stringResource(R.string.teams_admin_no_coach)
                val coachLabel = when {
                    keepOldCoach -> oldCoachName.orEmpty()
                    coachId == null -> noCoach
                    // Si todavía no llega la lista, enseño el nombre que ya tenía el equipo.
                    else -> coaches.find { it.coachId == coachId }?.name ?: team?.coachName.orEmpty()
                }
                ExposedDropdownMenuBox(
                    expanded = coachExpanded,
                    onExpandedChange = { coachExpanded = it }
                ) {
                    OutlinedTextField(
                        value = coachLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.teams_admin_coach)) },
                        supportingText = if (coaches.isEmpty()) {
                            { Text(stringResource(R.string.teams_admin_no_coaches)) }
                        } else null,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = coachExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = coachExpanded,
                        onDismissRequest = { coachExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(noCoach) },
                            onClick = {
                                coachId = null
                                keepOldCoach = false
                                coachExpanded = false
                            }
                        )
                        coaches.forEach { coach ->
                            DropdownMenuItem(
                                text = { Text(coach.name) },
                                onClick = {
                                    coachId = coach.coachId
                                    keepOldCoach = false
                                    coachExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = photoUrl,
                    onValueChange = { photoUrl = it },
                    label = { Text(stringResource(R.string.teams_admin_photo)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                errorText?.let { Text(it, color = Red, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        TeamRequest(
                            name = name.trim(),
                            sport = sport.trim(),
                            category = category,
                            // El nombre del entrenador lo pone el servidor al asignarlo.
                            coachName = if (keepOldCoach) oldCoachName.orEmpty() else "",
                            photoUrl = photoUrl.trim()
                        ),
                        coachId
                    )
                },
                enabled = isValid && !isSaving,
                colors = ButtonDefaults.buttonColors(containerColor = Blue)
            ) {
                Text(stringResource(R.string.teams_admin_save), color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text(stringResource(R.string.common_cancel), color = Blue)
            }
        }
    )
}

// La dejo pública porque también la uso en el detalle del equipo.
@Composable
fun teamCategoryName(category: TeamCategory): String = stringResource(
    when (category) {
        TeamCategory.MEN -> R.string.teams_category_men
        TeamCategory.WOMEN -> R.string.teams_category_women
        TeamCategory.MIXED -> R.string.teams_category_mixed
    }
)
