package com.ulsa.deportes.ui.academics.view

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.ulsa.deportes.ui.academics.model.Period
import com.ulsa.deportes.ui.academics.model.PeriodRequest
import com.ulsa.deportes.ui.academics.model.Plan
import com.ulsa.deportes.ui.academics.model.PlanRequest
import com.ulsa.deportes.ui.academics.viewmodel.AcademicsUiState
import com.ulsa.deportes.ui.academics.viewmodel.AcademicsViewModel
import com.ulsa.deportes.ui.components.DateField
import com.ulsa.deportes.ui.components.OptionField
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.network.TeamsApiClient
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

private val Blue = Color(0xFF1A73E8)
private val Red = Color(0xFFD32F2F)
private val Gray = Color(0xFF6B7280)

// Qué parte de la pantalla está abierta. Así uso una sola pantalla con su botón de atrás.
// Los formularios de materias los agrego en la parte 3c.
private sealed interface PlanScreen {
    data object List : PlanScreen
    data class EditPlan(val plan: Plan?) : PlanScreen // null = plan nuevo
    data object Periods : PlanScreen
    data class EditPeriod(val period: Period?) : PlanScreen // null = periodo nuevo
}

/** Donde el ADMIN y los coordinadores con permiso académico arman los planes y sus periodos. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlansView(onBack: () -> Unit = {}, onSessionExpired: () -> Unit = {}) {
    val context = LocalContext.current
    val api = remember { TeamsApiClient.createAcademic(context) }
    val viewModel: AcademicsViewModel = viewModel(factory = AcademicsViewModel.Factory(api))
    val state by viewModel.state.collectAsState()

    var screen by remember { mutableStateOf<PlanScreen>(PlanScreen.List) }
    // Al cambiar de parte borro el error, para que no se quede el de la anterior.
    val goTo: (PlanScreen) -> Unit = {
        viewModel.clearError()
        screen = it
    }
    // El formulario de periodo regresa a la lista de periodos; lo demás, a la de planes.
    val goBack = {
        when (screen) {
            PlanScreen.List -> onBack()
            is PlanScreen.EditPeriod -> goTo(PlanScreen.Periods)
            else -> goTo(PlanScreen.List)
        }
    }

    LaunchedEffect(Unit) { viewModel.openPlans() }
    LaunchedEffect(state.sessionExpired) {
        if (state.sessionExpired) onSessionExpired()
    }
    // El botón de atrás del celular hace lo mismo que la flecha de arriba.
    BackHandler(enabled = screen != PlanScreen.List) { goBack() }

    val errorText = state.error ?: state.errorRes?.let { stringResource(it) }
    val title = when (val current = screen) {
        PlanScreen.List -> stringResource(R.string.plans_title)
        PlanScreen.Periods -> stringResource(R.string.periods_title)
        is PlanScreen.EditPlan ->
            stringResource(if (current.plan == null) R.string.plans_new else R.string.plans_edit)
        is PlanScreen.EditPeriod ->
            stringResource(if (current.period == null) R.string.periods_new else R.string.periods_edit)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = goBack) {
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
                .imePadding() // para que el teclado no tape los campos
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (state.isLoading) {
                LinearProgressIndicator(color = Blue, modifier = Modifier.fillMaxWidth())
            }
            errorText?.let { Text(it, color = Red) }

            when (val current = screen) {
                PlanScreen.List -> PlanList(state, viewModel, goTo)
                is PlanScreen.EditPlan -> PlanForm(state, current.plan) { request ->
                    viewModel.savePlan(current.plan?.planId, request) { goTo(PlanScreen.List) }
                }
                PlanScreen.Periods -> PeriodList(state, viewModel, goTo)
                is PlanScreen.EditPeriod -> PeriodForm(state, current.period) { request ->
                    viewModel.savePeriod(current.period?.periodId, request) { goTo(PlanScreen.Periods) }
                }
            }
        }
    }
}

// ---------------- Listas ----------------

@Composable
private fun PlanList(state: AcademicsUiState, viewModel: AcademicsViewModel, goTo: (PlanScreen) -> Unit) {
    var planToDelete by remember { mutableStateOf<Plan?>(null) }

    Button(
        onClick = { goTo(PlanScreen.EditPlan(null)) },
        colors = ButtonDefaults.buttonColors(containerColor = Blue),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(stringResource(R.string.plans_new), fontWeight = FontWeight.Bold)
    }
    OutlinedButton(onClick = { goTo(PlanScreen.Periods) }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.periods_title), color = Blue, fontWeight = FontWeight.Bold)
    }

    if (!state.isLoading && state.plans.isEmpty()) {
        Text(stringResource(R.string.plans_empty), color = Gray)
    }

    state.plans.forEach { plan ->
        PlanCard(
            plan = plan,
            onEdit = { goTo(PlanScreen.EditPlan(plan)) },
            onDelete = {
                viewModel.clearError()
                planToDelete = plan
            }
        )
    }

    // Aviso que también se borran sus materias y clases, porque eso cambia el horario.
    planToDelete?.let { plan ->
        ConfirmDialog(
            text = stringResource(R.string.plans_delete_message, plan.name),
            onConfirm = { viewModel.deletePlan(plan.planId) },
            onDismiss = { planToDelete = null }
        )
    }
}

// Las materias del plan por ahora solo se ven; agregarlas y editarlas va en la parte 3c.
@Composable
private fun PlanCard(plan: Plan, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFF))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(plan.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                stringResource(R.string.plans_period_careers, plan.period.name, plan.careers.joinToString { it.name }),
                style = MaterialTheme.typography.bodySmall,
                color = Gray
            )
            Row {
                TextButton(onClick = onEdit) {
                    Text(stringResource(R.string.common_edit), color = Blue)
                }
                TextButton(onClick = onDelete) {
                    Text(stringResource(R.string.profile_delete), color = Red)
                }
            }
            if (plan.subjects.isEmpty()) {
                Text(stringResource(R.string.plans_no_subjects), style = MaterialTheme.typography.bodySmall, color = Gray)
            }
            plan.subjects.forEach { subject ->
                HorizontalDivider()
                Text(subject.subject.name, fontWeight = FontWeight.Bold)
                Text(
                    "${subject.professor} · ${subject.careers.joinToString { it.name }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Gray
                )
                subject.classes.forEach {
                    Text(
                        listOfNotNull(dayName(it.day), "${it.startTime}-${it.endTime}", it.classroom).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = Blue
                    )
                }
            }
        }
    }
}

@Composable
private fun PeriodList(state: AcademicsUiState, viewModel: AcademicsViewModel, goTo: (PlanScreen) -> Unit) {
    var periodToDelete by remember { mutableStateOf<Period?>(null) }

    Button(
        onClick = { goTo(PlanScreen.EditPeriod(null)) },
        colors = ButtonDefaults.buttonColors(containerColor = Blue),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(stringResource(R.string.periods_new), fontWeight = FontWeight.Bold)
    }

    state.periods.forEach { period ->
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFF))
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(period.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    stringResource(R.string.periods_dates, period.startDate, period.endDate),
                    style = MaterialTheme.typography.bodySmall,
                    color = Gray
                )
                Row {
                    TextButton(onClick = { goTo(PlanScreen.EditPeriod(period)) }) {
                        Text(stringResource(R.string.common_edit), color = Blue)
                    }
                    TextButton(onClick = {
                        viewModel.clearError()
                        periodToDelete = period
                    }) {
                        Text(stringResource(R.string.profile_delete), color = Red)
                    }
                }
            }
        }
    }

    // Si está en uso, el servidor no lo borra y su mensaje sale arriba.
    periodToDelete?.let { period ->
        ConfirmDialog(
            text = stringResource(R.string.periods_delete_message, period.name),
            onConfirm = { viewModel.deletePeriod(period.periodId) },
            onDismiss = { periodToDelete = null }
        )
    }
}

private fun dayName(day: DayOfWeek): String = day.getDisplayName(TextStyle.FULL, Locale.ENGLISH)

// ---------------- Formularios ----------------

// Revisa que sea una fecha que de verdad existe, como 2027-08-15 (y no 2027-02-30).
private fun isDate(text: String): Boolean = try {
    LocalDate.parse(text)
    true
} catch (_: Exception) {
    false
}

@Composable
private fun PeriodForm(state: AcademicsUiState, period: Period?, onSave: (PeriodRequest) -> Unit) {
    var name by remember(period) { mutableStateOf(period?.name.orEmpty()) }
    var start by remember(period) { mutableStateOf(period?.startDate.orEmpty()) }
    var end by remember(period) { mutableStateOf(period?.endDate.orEmpty()) }

    val nameOk = name.trim().length in 1..60
    // Con el formato año-mes-día, comparar el texto ya compara las fechas.
    val datesOk = isDate(start) && isDate(end) && start <= end

    OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text(stringResource(R.string.periods_name)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    // Las fechas se eligen en un calendario, así no se pueden escribir mal.
    DateField(
        label = stringResource(R.string.periods_start),
        value = start,
        onPick = { start = it }
    )
    val endBeforeStart = isDate(start) && isDate(end) && end < start
    DateField(
        label = stringResource(R.string.periods_end),
        value = end,
        onPick = { end = it },
        isError = endBeforeStart,
        supportingText = if (endBeforeStart) stringResource(R.string.periods_end_before_start) else null
    )
    Button(
        onClick = { onSave(PeriodRequest(name.trim(), start, end)) },
        enabled = nameOk && datesOk && !state.isLoading,
        colors = ButtonDefaults.buttonColors(containerColor = Blue),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(stringResource(R.string.teams_admin_save), fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PlanForm(state: AcademicsUiState, plan: Plan?, onSave: (PlanRequest) -> Unit) {
    var name by remember(plan) { mutableStateOf(plan?.name.orEmpty()) }
    var periodId by remember(plan) { mutableStateOf(plan?.period?.periodId) }
    var careerIds by remember(plan) { mutableStateOf(plan?.careers?.map { it.careerId }?.toSet() ?: emptySet()) }
    // Pongo también las del plan, por si alguna ya no está en el catálogo.
    val careerOptions = (plan?.careers.orEmpty() + state.careers).distinctBy { it.careerId }

    val nameOk = name.trim().length in 3..80

    OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text(stringResource(R.string.plans_name)) },
        supportingText = { Text(stringResource(R.string.plans_name_hint)) },
        isError = name.isNotEmpty() && !nameOk,
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )

    // El periodo solo se elige al crear; al editar el servidor no lo cambia, así que solo lo enseño.
    if (plan == null) {
        OptionField(
            label = stringResource(R.string.plans_period),
            value = state.periods.firstOrNull { it.periodId == periodId }?.name.orEmpty(),
            options = state.periods.map { it.name },
            onPick = { picked -> periodId = state.periods.firstOrNull { it.name == picked }?.periodId }
        )
    } else {
        Text(stringResource(R.string.plans_period_fixed, plan.period.name), color = Gray)
    }

    Text(stringResource(R.string.plans_careers), fontWeight = FontWeight.Bold)
    careerOptions.forEach { career ->
        val checked = career.careerId in careerIds
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { careerIds = if (checked) careerIds - career.careerId else careerIds + career.careerId },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = { careerIds = if (it) careerIds + career.careerId else careerIds - career.careerId },
                colors = CheckboxDefaults.colors(checkedColor = Blue)
            )
            Text(career.name)
        }
    }

    Button(
        onClick = { periodId?.let { onSave(PlanRequest(name.trim(), it, careerIds.toList())) } },
        enabled = nameOk && periodId != null && careerIds.isNotEmpty() && !state.isLoading,
        colors = ButtonDefaults.buttonColors(containerColor = Blue),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(stringResource(R.string.teams_admin_save), fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ConfirmDialog(text: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        text = { Text(text) },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm()
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Red)
            ) {
                Text(stringResource(R.string.profile_delete), color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel), color = Blue)
            }
        }
    )
}
