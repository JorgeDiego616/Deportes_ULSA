package com.ulsa.deportes.ui.academics.view

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ulsa.deportes.R
import com.ulsa.deportes.ui.academics.model.Student
import com.ulsa.deportes.ui.academics.viewmodel.AcademicsUiState
import com.ulsa.deportes.ui.academics.viewmodel.AcademicsViewModel
import com.ulsa.deportes.ui.components.OptionField
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.network.TeamsApiClient

private val Blue = Color(0xFF1A73E8)
private val Red = Color(0xFFD32F2F)
private val Gray = Color(0xFF6B7280)

/** La lista de alumnos, con buscador, para asignarles carrera. De su carrera depende qué horario ven. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentsView(onBack: () -> Unit = {}, onSessionExpired: () -> Unit = {}) {
    val context = LocalContext.current
    val api = remember { TeamsApiClient.createAcademic(context) }
    val viewModel: AcademicsViewModel = viewModel(factory = AcademicsViewModel.Factory(api))
    val state by viewModel.state.collectAsState()

    var search by rememberSaveable { mutableStateOf("") }
    var onlyWithout by rememberSaveable { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Student?>(null) }

    LaunchedEffect(Unit) { viewModel.openStudents() }
    LaunchedEffect(state.sessionExpired) {
        if (state.sessionExpired) onSessionExpired()
    }

    // Busco en la lista que ya tengo, sin pedirle nada más al servidor.
    val query = search.trim()
    val visible = state.students.filter {
        (it.name.contains(query, ignoreCase = true) || it.studentId.contains(query)) &&
            (!onlyWithout || it.careerId == null)
    }
    val errorText = state.error ?: state.errorRes?.let { stringResource(it) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.students_title), fontWeight = FontWeight.SemiBold) },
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
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text(stringResource(R.string.users_search)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            // Para encontrar rápido a los que todavía no tienen carrera.
            FilterChip(
                selected = onlyWithout,
                onClick = { onlyWithout = !onlyWithout },
                label = { Text(stringResource(R.string.students_without_career)) }
            )

            if (state.isLoading) {
                LinearProgressIndicator(color = Blue, modifier = Modifier.fillMaxWidth())
            }
            // Con el cuadro abierto, el error sale dentro de él.
            if (selected == null) {
                errorText?.let {
                    Text(it, color = Red)
                    TextButton(onClick = { viewModel.openStudents() }) {
                        Text(stringResource(R.string.scan_retry), color = Blue)
                    }
                }
            }
            if (!state.isLoading && errorText == null && visible.isEmpty()) {
                Text(stringResource(R.string.students_empty), color = Gray)
            }

            LazyColumn {
                items(visible, key = { it.userId }) { student ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.clearError()
                                selected = student
                            }
                            .padding(vertical = 12.dp)
                    ) {
                        Text(student.name, fontWeight = FontWeight.Bold)
                        Text(student.studentId, style = MaterialTheme.typography.bodySmall, color = Gray)
                        Text(
                            student.career ?: stringResource(R.string.students_no_career),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (student.career == null) Red else Blue
                        )
                    }
                    HorizontalDivider()
                }
            }
        }
    }

    selected?.let { student ->
        CareerDialog(
            student = student,
            state = state,
            errorText = errorText,
            onSave = { careerId -> viewModel.assignCareer(student.userId, careerId) { selected = null } },
            onDismiss = { selected = null }
        )
    }
}

@Composable
private fun CareerDialog(
    student: Student,
    state: AcademicsUiState,
    errorText: String?,
    onSave: (careerId: String) -> Unit,
    onDismiss: () -> Unit
) {
    // Empiezo con la carrera que ya tiene, si tiene.
    var careerId by remember(student) { mutableStateOf(student.careerId) }
    val careerName = state.careers.firstOrNull { it.careerId == careerId }?.name.orEmpty()

    AlertDialog(
        onDismissRequest = { if (!state.isLoading) onDismiss() },
        title = { Text(student.name, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OptionField(
                    label = stringResource(R.string.schedule_career),
                    value = careerName,
                    options = state.careers.map { it.name },
                    onPick = { name -> careerId = state.careers.firstOrNull { it.name == name }?.careerId }
                )
                errorText?.let { Text(it, color = Red, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                onClick = { careerId?.let(onSave) },
                // Solo se puede guardar si eligió una carrera distinta a la que ya tenía.
                enabled = careerId != null && careerId != student.careerId && !state.isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = Blue)
            ) {
                Text(stringResource(R.string.teams_admin_save), color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !state.isLoading) {
                Text(stringResource(R.string.common_cancel), color = Blue)
            }
        }
    )
}
