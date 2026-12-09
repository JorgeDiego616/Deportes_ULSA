package com.ulsa.deportes.ui.teamsSection.enrollment.view

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ulsa.deportes.ui.components.AppImage
import com.ulsa.deportes.R
import com.ulsa.deportes.ui.auth.data.SessionPreferences
import com.ulsa.deportes.ui.teamsSection.enrollment.model.EnrollmentRequest
import com.ulsa.deportes.ui.teamsSection.enrollment.model.EnrollmentResponse
import com.ulsa.deportes.ui.teamsSection.enrollment.viewmodel.TeamDetailUiState
import com.ulsa.deportes.ui.teamsSection.enrollment.viewmodel.TeamDetailViewModel
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.TeamResponse
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.TeamStatus
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.network.TeamsApiClient
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.view.rememberMyPermissions
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.view.teamCategoryName

private val Blue = Color(0xFF1A73E8)
private val Green = Color(0xFF1F7A4D)
private val Red = Color(0xFFD32F2F)
private val Gray = Color(0xFF6B7280)

// Son las mismas reglas que revisa el servidor; aquí solo sirven para avisar antes de mandar.
private val NAME_RULE = Regex("^\\p{L}+(?:[ '’-]\\p{L}+)*$")
private val STUDENT_ID_RULE = Regex("^\\d{6,10}$")
private const val MAX_CAPACITY = 500

/** El detalle de un equipo con lo que manda el servidor, y el formulario para inscribirse. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamEnrollmentView(
    teamId: String,
    onBack: () -> Unit = {},
    onSessionExpired: () -> Unit = {}
) {
    val context = LocalContext.current
    val session = remember { SessionPreferences(context) }
    val api = remember { TeamsApiClient.createEnrollment(context) }
    val viewModel: TeamDetailViewModel = viewModel(factory = TeamDetailViewModel.Factory(api, teamId))
    val state by viewModel.state.collectAsState()
    val permissions = rememberMyPermissions()

    var showForm by rememberSaveable { mutableStateOf(false) }
    var showCapacityDialog by remember { mutableStateOf(false) }
    var showDropOutDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.sessionExpired) {
        if (state.sessionExpired) onSessionExpired()
    }

    fun closeForm() {
        viewModel.clearError()
        showForm = false
    }

    // Con el formulario abierto, el botón de atrás del celular me regresa al detalle.
    BackHandler(enabled = showForm) { closeForm() }

    val errorText = state.error ?: state.errorRes?.let { stringResource(it) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(if (showForm) R.string.enroll_title else R.string.team_detail_title),
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { if (showForm) closeForm() else onBack() }) {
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.isLoading) {
                LinearProgressIndicator(color = Blue, modifier = Modifier.fillMaxWidth())
            }
            errorText?.let { Text(it, color = Red) }

            val team = state.team
            when {
                team == null -> {
                    if (state.isLoading) {
                        CircularProgressIndicator(color = Blue)
                    } else {
                        TextButton(onClick = { viewModel.loadTeam() }) {
                            Text(stringResource(R.string.scan_retry), color = Blue)
                        }
                    }
                }

                showForm -> {
                    LaunchedEffect(Unit) { viewModel.loadCareers() }
                    EnrollmentForm(
                        state = state,
                        onSubmit = { request -> viewModel.enroll(request) { showForm = false } }
                    )
                }

                else -> {
                    TeamInfo(team)

                    // El servidor revisa el permiso; aquí solo decido qué botones se ven.
                    val isStudent = session.role() == "ESTUDIANTE"
                    val isItsCoach = session.role() == "ENTRENADOR" && team.coachId == session.userId()
                    val canManage = permissions.sports || isItsCoach

                    if (isStudent) {
                        if (team.alreadyEnrolled) {
                            OutlinedButton(
                                onClick = { showDropOutDialog = true },
                                enabled = !state.isLoading,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(stringResource(R.string.team_drop_out), color = Red, fontWeight = FontWeight.Bold)
                            }
                        } else if (team.status == TeamStatus.AVAILABLE) {
                            Button(
                                onClick = {
                                    viewModel.clearError()
                                    showForm = true
                                },
                                enabled = !state.isLoading,
                                colors = ButtonDefaults.buttonColors(containerColor = Blue),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(stringResource(R.string.team_enroll), fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (canManage) {
                        HorizontalDivider()
                        Button(
                            onClick = {
                                viewModel.clearError()
                                showCapacityDialog = true
                            },
                            enabled = !state.isLoading,
                            colors = ButtonDefaults.buttonColors(containerColor = Blue),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.team_edit_capacity), fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                if (state.enrolled == null) viewModel.loadEnrolled() else viewModel.hideEnrolled()
                            },
                            enabled = !state.isLoading,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                stringResource(
                                    if (state.enrolled == null) R.string.team_show_enrolled else R.string.team_hide_enrolled
                                ),
                                color = Blue,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        state.enrolled?.let { EnrolledList(it) }
                    }
                }
            }
        }
    }

    if (showDropOutDialog) {
        AlertDialog(
            onDismissRequest = { showDropOutDialog = false },
            title = { Text(stringResource(R.string.team_drop_out_title), fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.team_drop_out_message, state.team?.name.orEmpty())) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.dropOut()
                        showDropOutDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Red)
                ) {
                    Text(stringResource(R.string.team_drop_out), color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDropOutDialog = false }) {
                    Text(stringResource(R.string.common_cancel), color = Blue)
                }
            }
        )
    }

    val team = state.team
    if (showCapacityDialog && team != null) {
        CapacityDialog(
            team = team,
            isSaving = state.isLoading,
            errorText = errorText,
            onDismiss = { showCapacityDialog = false },
            onSave = { capacity -> viewModel.updateCapacity(capacity) { showCapacityDialog = false } }
        )
    }
}

@Composable
private fun TeamInfo(team: TeamResponse) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        // Si no tiene foto, se queda el círculo vacío, igual que en la lista.
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .size(72.dp)
                .border(2.dp, Blue.copy(alpha = 0.3f), CircleShape)
        ) {
            AppImage(
                model = team.photoUrl,
                contentDescription = team.name,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )
        }
        Spacer(Modifier.width(16.dp))
        Column {
            Text(team.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("${team.sport} · ${teamCategoryName(team.category)}", color = Gray)
        }
    }

    if (team.coachName.isNotBlank()) {
        Text(stringResource(R.string.teams_coach, team.coachName), color = Gray)
    }

    val available = team.status == TeamStatus.AVAILABLE
    Text(
        stringResource(if (available) R.string.team_spots_available else R.string.team_full),
        color = if (available) Green else Red,
        fontWeight = FontWeight.Bold
    )
    Text(stringResource(R.string.team_enrolled_count, team.enrolled, team.capacity), color = Gray)
    if (team.alreadyEnrolled) {
        Text(stringResource(R.string.team_you_are_enrolled), color = Green, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun EnrolledList(enrolled: List<EnrollmentResponse>) {
    if (enrolled.isEmpty()) {
        Text(stringResource(R.string.team_no_enrolled), color = Gray)
        return
    }
    enrolled.forEach { student ->
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
            Text("${student.lastName}, ${student.firstName}", fontWeight = FontWeight.Bold)
            Text(
                stringResource(R.string.team_enrolled_detail, student.studentId, student.career, student.semester),
                style = MaterialTheme.typography.bodySmall,
                color = Gray
            )
        }
        HorizontalDivider()
    }
}

@Composable
private fun EnrollmentForm(state: TeamDetailUiState, onSubmit: (EnrollmentRequest) -> Unit) {
    var firstName by rememberSaveable { mutableStateOf("") }
    var lastName by rememberSaveable { mutableStateOf("") }
    var studentId by rememberSaveable { mutableStateOf("") }
    var career by rememberSaveable { mutableStateOf("") }
    var semester by rememberSaveable { mutableStateOf<Int?>(null) }

    fun nameOk(value: String) = value.trim().let { it.length in 2..50 && NAME_RULE.matches(it) }
    val idOk = STUDENT_ID_RULE.matches(studentId)
    val formOk = nameOk(firstName) && nameOk(lastName) && idOk && career.isNotEmpty() && semester != null

    Text(stringResource(R.string.enroll_subtitle, state.team?.name.orEmpty()), color = Gray)

    OutlinedTextField(
        value = firstName,
        onValueChange = { firstName = it },
        label = { Text(stringResource(R.string.enroll_first_name)) },
        isError = firstName.isNotEmpty() && !nameOk(firstName),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = lastName,
        onValueChange = { lastName = it },
        label = { Text(stringResource(R.string.enroll_last_name)) },
        isError = lastName.isNotEmpty() && !nameOk(lastName),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = studentId,
        // Solo dejo números, porque la matrícula no lleva letras ni espacios.
        onValueChange = { studentId = it.filter { c -> c.isDigit() }.take(10) },
        label = { Text(stringResource(R.string.enroll_student_id)) },
        supportingText = { Text(stringResource(R.string.enroll_student_id_hint)) },
        isError = studentId.isNotEmpty() && !idOk,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth()
    )
    OptionField(
        label = stringResource(R.string.enroll_career),
        value = career,
        options = state.careers.map { it.name },
        onPick = { career = it }
    )
    OptionField(
        label = stringResource(R.string.enroll_semester),
        value = semester?.toString().orEmpty(),
        options = (1..10).map { it.toString() },
        onPick = { semester = it.toInt() }
    )

    Spacer(Modifier.height(4.dp))
    Button(
        onClick = {
            onSubmit(EnrollmentRequest(firstName.trim(), lastName.trim(), studentId, career, semester ?: 0))
        },
        // Se apaga mientras se manda, para no inscribirme dos veces.
        enabled = formOk && !state.isLoading,
        colors = ButtonDefaults.buttonColors(containerColor = Blue),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(stringResource(R.string.team_enroll), fontWeight = FontWeight.Bold)
    }
}

// Lista para elegir; la uso para la carrera y el semestre, igual que la categoría en Manage teams.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OptionField(label: String, value: String, options: List<String>, onPick: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onPick(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun CapacityDialog(
    team: TeamResponse,
    isSaving: Boolean,
    errorText: String?,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit
) {
    var text by rememberSaveable { mutableStateOf(team.capacity.toString()) }
    val value = text.toIntOrNull()
    // No puede ser menor que los que ya están inscritos.
    val minimum = maxOf(1, team.enrolled)
    val isValid = value != null && value in minimum..MAX_CAPACITY

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text(stringResource(R.string.team_edit_capacity), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.filter { c -> c.isDigit() }.take(3) },
                    label = { Text(stringResource(R.string.team_capacity)) },
                    supportingText = { Text(stringResource(R.string.team_capacity_hint, minimum, MAX_CAPACITY)) },
                    isError = text.isNotEmpty() && !isValid,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                errorText?.let { Text(it, color = Red, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                onClick = { value?.let(onSave) },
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
