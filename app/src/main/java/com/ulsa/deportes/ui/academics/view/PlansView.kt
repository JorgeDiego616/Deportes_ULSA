package com.ulsa.deportes.ui.academics.view

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ulsa.deportes.R
import com.ulsa.deportes.ui.academics.model.Period
import com.ulsa.deportes.ui.academics.model.PeriodRequest
import com.ulsa.deportes.ui.academics.model.Plan
import com.ulsa.deportes.ui.academics.model.ClassTime
import com.ulsa.deportes.ui.academics.model.PlanRequest
import com.ulsa.deportes.ui.academics.model.PlanSubject
import com.ulsa.deportes.ui.academics.model.PlanSubjectRequest
import com.ulsa.deportes.ui.academics.model.Professor
import com.ulsa.deportes.ui.academics.model.SubjectRequest
import com.ulsa.deportes.ui.academics.viewmodel.AcademicsUiState
import com.ulsa.deportes.ui.academics.viewmodel.AcademicsViewModel
import com.ulsa.deportes.ui.components.DateField
import com.ulsa.deportes.ui.components.OptionField
import com.ulsa.deportes.ui.components.TimeField
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.network.TeamsApiClient
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

private val Blue = Color(0xFF1A73E8)
private val Red = Color(0xFFD32F2F)
private val Gray = Color(0xFF6B7280)

// Qué parte de la pantalla está abierta. Así uso una sola pantalla con su botón de atrás.
private sealed interface PlanScreen {
    data object List : PlanScreen
    data class EditPlan(val plan: Plan?) : PlanScreen // null = plan nuevo
    // Guardo el id del plan y no el plan, para leerlo siempre actualizado del estado.
    data class EditPlanSubject(val planId: String, val planSubject: PlanSubject?) : PlanScreen // null = materia nueva
    data object Periods : PlanScreen
    data class EditPeriod(val period: Period?) : PlanScreen // null = periodo nuevo
    data object Subjects : PlanScreen
    data object NewSubject : PlanScreen // solo se crean; el back no deja editarlas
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
    // Cada formulario regresa a su lista; las listas, a la de planes.
    val goBack = {
        when (screen) {
            PlanScreen.List -> onBack()
            is PlanScreen.EditPeriod -> goTo(PlanScreen.Periods)
            PlanScreen.NewSubject -> goTo(PlanScreen.Subjects)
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
        is PlanScreen.EditPlanSubject ->
            stringResource(if (current.planSubject == null) R.string.plans_add_subject else R.string.plan_subject_edit)
        is PlanScreen.EditPeriod ->
            stringResource(if (current.period == null) R.string.periods_new else R.string.periods_edit)
        PlanScreen.Subjects -> stringResource(R.string.subjects_title)
        PlanScreen.NewSubject -> stringResource(R.string.subjects_new)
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
                PlanScreen.List -> PlanList(state, viewModel, errorText, goTo)
                is PlanScreen.EditPlan -> PlanForm(state, current.plan) { request ->
                    viewModel.savePlan(current.plan?.planId, request) { goTo(PlanScreen.List) }
                }
                is PlanScreen.EditPlanSubject -> state.plans.firstOrNull { it.planId == current.planId }?.let { plan ->
                    PlanSubjectForm(state, plan, current.planSubject) { request ->
                        viewModel.savePlanSubject(plan.planId, current.planSubject?.planSubjectId, request) {
                            goTo(PlanScreen.List)
                        }
                    }
                }
                PlanScreen.Periods -> PeriodList(state, viewModel, goTo)
                is PlanScreen.EditPeriod -> PeriodForm(state, current.period) { request ->
                    viewModel.savePeriod(current.period?.periodId, request) { goTo(PlanScreen.Periods) }
                }
                PlanScreen.Subjects -> SubjectList(state, goTo)
                PlanScreen.NewSubject -> SubjectForm(state) { request ->
                    viewModel.createSubject(request) { goTo(PlanScreen.Subjects) }
                }
            }
        }
    }
}

// ---------------- Listas ----------------

@Composable
private fun PlanList(
    state: AcademicsUiState,
    viewModel: AcademicsViewModel,
    errorText: String?,
    goTo: (PlanScreen) -> Unit
) {
    var planToDelete by remember { mutableStateOf<Plan?>(null) }
    // La materia que se va a quitar, junto con el nombre de su plan para el aviso.
    var subjectToRemove by remember { mutableStateOf<Pair<Plan, PlanSubject>?>(null) }
    var editingLimit by remember { mutableStateOf(false) }

    Button(
        onClick = { goTo(PlanScreen.EditPlan(null)) },
        colors = ButtonDefaults.buttonColors(containerColor = Blue),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(stringResource(R.string.plans_new), fontWeight = FontWeight.Bold)
    }
    // Lo que usan todos los planes va en una fila: periodos, catálogo de materias y límite.
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        SmallButton(stringResource(R.string.periods_title), Modifier.weight(1f)) { goTo(PlanScreen.Periods) }
        SmallButton(stringResource(R.string.subjects_title), Modifier.weight(1f)) { goTo(PlanScreen.Subjects) }
        SmallButton(
            stringResource(R.string.limit_button, state.limit?.toString() ?: "-"),
            Modifier.weight(1f)
        ) {
            viewModel.clearError()
            editingLimit = true
        }
    }

    if (editingLimit) {
        LimitDialog(
            current = state.limit,
            errorText = errorText,
            isLoading = state.isLoading,
            onSave = { viewModel.saveLimit(it) { editingLimit = false } },
            onDismiss = { editingLimit = false }
        )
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
            },
            onAddSubject = { goTo(PlanScreen.EditPlanSubject(plan.planId, null)) },
            onEditSubject = { goTo(PlanScreen.EditPlanSubject(plan.planId, it)) },
            onRemoveSubject = {
                viewModel.clearError()
                subjectToRemove = plan to it
            }
        )
    }

    subjectToRemove?.let { (plan, subject) ->
        ConfirmDialog(
            text = stringResource(R.string.plans_remove_subject_message, subject.subject.name, plan.name),
            onConfirm = { viewModel.removePlanSubject(subject.planSubjectId) },
            onDismiss = { subjectToRemove = null }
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

@Composable
private fun PlanCard(
    plan: Plan,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAddSubject: () -> Unit,
    onEditSubject: (PlanSubject) -> Unit,
    onRemoveSubject: (PlanSubject) -> Unit
) {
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(subject.subject.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    TextButton(onClick = { onEditSubject(subject) }) {
                        Text(stringResource(R.string.common_edit), color = Blue)
                    }
                    TextButton(onClick = { onRemoveSubject(subject) }) {
                        Text(stringResource(R.string.plans_remove), color = Red)
                    }
                }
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
            OutlinedButton(onClick = onAddSubject, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.plans_add_subject), color = Blue, fontWeight = FontWeight.Bold)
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
private fun SubjectList(state: AcademicsUiState, goTo: (PlanScreen) -> Unit) {
    Button(
        onClick = { goTo(PlanScreen.NewSubject) },
        colors = ButtonDefaults.buttonColors(containerColor = Blue),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(stringResource(R.string.subjects_new), fontWeight = FontWeight.Bold)
    }
    // Aviso desde aquí que no se pueden editar, para que lo sepan antes de crear una.
    Text(stringResource(R.string.subjects_note), style = MaterialTheme.typography.bodySmall, color = Gray)

    if (!state.isLoading && state.subjects.isEmpty()) {
        Text(stringResource(R.string.subjects_empty), color = Gray)
    }

    state.subjects.forEach { subject ->
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFF))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(subject.name, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text(stringResource(R.string.subjects_credits, formatCredits(subject.credits)), color = Gray)
            }
        }
    }
}

// 8.0 se ve como "8" y 4.5 como "4.5".
private fun formatCredits(credits: Double): String =
    if (credits % 1.0 == 0.0) credits.toLong().toString() else credits.toString()

// Una clase mientras se llena el formulario: todavía puede faltarle el día o las horas.
private data class ClassDraft(
    val day: DayOfWeek? = null,
    val start: String = "",
    val end: String = "",
    val classroom: String = ""
) {
    // Las horas "08:00" se pueden comparar como texto porque siempre llevan dos dígitos.
    val timesOk get() = start.isNotEmpty() && end.isNotEmpty() && end > start
    val ok get() = day != null && timesOk
}

@Composable
private fun PlanSubjectForm(
    state: AcademicsUiState,
    plan: Plan,
    planSubject: PlanSubject?,
    onSave: (PlanSubjectRequest) -> Unit
) {
    var subjectId by remember(planSubject) { mutableStateOf(planSubject?.subject?.subjectId) }
    var professorId by remember(planSubject) { mutableStateOf(planSubject?.professorId) }
    // Al agregar, todas las carreras del plan ya van marcadas; al editar, las que ya tenía.
    var careerIds by remember(planSubject) {
        mutableStateOf((planSubject?.careers ?: plan.careers).map { it.careerId }.toSet())
    }
    // Una materia nueva empieza con una clase vacía, porque el back pide al menos una.
    var classes by remember(planSubject) {
        mutableStateOf(
            planSubject?.classes?.map { ClassDraft(it.day, it.startTime, it.endTime, it.classroom.orEmpty()) }
                ?: listOf(ClassDraft())
        )
    }

    // En el catálogo no enseño las que ya están en el plan, porque el back no deja repetirlas.
    val usedIds = plan.subjects.map { it.subject.subjectId }.toSet()
    val subjectOptions = state.subjects.filter { it.subjectId !in usedIds }
    // Si el profesor de la materia ya no sale en la lista, lo agrego para que no se pierda.
    val professorOptions = (state.professors +
        listOfNotNull(planSubject?.let { Professor(it.professorId, it.professor) })).distinctBy { it.professorId }

    // La materia solo se elige al agregar; al editar el servidor no la cambia, así que solo la enseño.
    if (planSubject == null) {
        OptionField(
            label = stringResource(R.string.plan_subject_subject),
            value = state.subjects.firstOrNull { it.subjectId == subjectId }?.name.orEmpty(),
            options = subjectOptions.map { it.name },
            onPick = { picked -> subjectId = subjectOptions.firstOrNull { it.name == picked }?.subjectId }
        )
    } else {
        Text(stringResource(R.string.plan_subject_fixed, planSubject.subject.name), color = Gray)
    }

    OptionField(
        label = stringResource(R.string.plan_subject_professor),
        value = professorOptions.firstOrNull { it.professorId == professorId }?.name.orEmpty(),
        options = professorOptions.map { it.name },
        onPick = { picked -> professorId = professorOptions.firstOrNull { it.name == picked }?.professorId }
    )
    if (professorOptions.isEmpty()) {
        Text(stringResource(R.string.plan_subject_no_professors), style = MaterialTheme.typography.bodySmall, color = Red)
    }

    // Solo las carreras del plan, porque el back no acepta otras.
    Text(stringResource(R.string.plans_careers), fontWeight = FontWeight.Bold)
    plan.careers.forEach { career ->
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

    Text(stringResource(R.string.plan_subject_classes), fontWeight = FontWeight.Bold)
    classes.forEachIndexed { index, draft ->
        // Cambia solo la clase de esta posición.
        val change: (ClassDraft) -> Unit = { updated ->
            classes = classes.mapIndexed { i, old -> if (i == index) updated else old }
        }
        ClassCard(
            draft = draft,
            onChange = change,
            // Si solo queda una no la dejo quitar, porque el back pide al menos una.
            onRemove = if (classes.size > 1) {
                { classes = classes.filterIndexed { i, _ -> i != index } }
            } else null
        )
    }
    OutlinedButton(onClick = { classes = classes + ClassDraft() }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.plan_subject_add_class), color = Blue, fontWeight = FontWeight.Bold)
    }

    val ready = subjectId != null && professorId != null && careerIds.isNotEmpty() && classes.all { it.ok }
    Button(
        onClick = {
            val subject = subjectId ?: return@Button
            val professor = professorId ?: return@Button
            onSave(
                PlanSubjectRequest(
                    subjectId = subject,
                    professorId = professor,
                    careerIds = careerIds.toList(),
                    classes = classes.map {
                        // El salón es opcional: si está vacío mando null.
                        ClassTime(it.day!!, it.start, it.end, it.classroom.trim().ifEmpty { null })
                    }
                )
            )
        },
        enabled = ready && !state.isLoading,
        colors = ButtonDefaults.buttonColors(containerColor = Blue),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(stringResource(R.string.teams_admin_save), fontWeight = FontWeight.Bold)
    }
}

// Una clase: día, hora de inicio y fin (con reloj) y salón.
@Composable
private fun ClassCard(draft: ClassDraft, onChange: (ClassDraft) -> Unit, onRemove: (() -> Unit)?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFF))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OptionField(
                label = stringResource(R.string.plan_subject_day),
                value = draft.day?.let { dayName(it) }.orEmpty(),
                options = DayOfWeek.entries.map { dayName(it) },
                onPick = { picked -> onChange(draft.copy(day = DayOfWeek.entries.first { dayName(it) == picked })) }
            )
            val badTimes = draft.start.isNotEmpty() && draft.end.isNotEmpty() && !draft.timesOk
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TimeField(
                    label = stringResource(R.string.plan_subject_start),
                    value = draft.start,
                    onPick = { onChange(draft.copy(start = it)) },
                    modifier = Modifier.weight(1f)
                )
                TimeField(
                    label = stringResource(R.string.plan_subject_end),
                    value = draft.end,
                    onPick = { onChange(draft.copy(end = it)) },
                    modifier = Modifier.weight(1f),
                    isError = badTimes
                )
            }
            if (badTimes) {
                Text(stringResource(R.string.plan_subject_bad_time), style = MaterialTheme.typography.bodySmall, color = Red)
            }
            OutlinedTextField(
                value = draft.classroom,
                onValueChange = { onChange(draft.copy(classroom = it)) },
                label = { Text(stringResource(R.string.plan_subject_classroom)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            onRemove?.let {
                TextButton(onClick = it) {
                    Text(stringResource(R.string.plan_subject_remove_class), color = Red)
                }
            }
        }
    }
}

@Composable
private fun SubjectForm(state: AcademicsUiState, onSave: (SubjectRequest) -> Unit) {
    var name by remember { mutableStateOf("") }
    var credits by remember { mutableStateOf("") }

    // Las mismas reglas del back: de 2 a 80 letras empezando con letra, y créditos de 0 para arriba.
    val cleanName = name.trim()
    val nameOk = cleanName.length in 2..80 && cleanName.first().isLetter()
    val creditsValue = credits.toDoubleOrNull()
    val creditsOk = creditsValue != null && creditsValue >= 0

    OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text(stringResource(R.string.subjects_name)) },
        supportingText = { Text(stringResource(R.string.subjects_name_hint)) },
        isError = name.isNotEmpty() && !nameOk,
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = credits,
        onValueChange = { credits = it.trim() },
        label = { Text(stringResource(R.string.subjects_credits_label)) },
        supportingText = { Text(stringResource(R.string.subjects_credits_hint)) },
        isError = credits.isNotEmpty() && !creditsOk,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )

    Button(
        onClick = { creditsValue?.let { onSave(SubjectRequest(cleanName, it)) } },
        enabled = nameOk && creditsOk && !state.isLoading,
        colors = ButtonDefaults.buttonColors(containerColor = Blue),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(stringResource(R.string.teams_admin_save), fontWeight = FontWeight.Bold)
    }
}

// Botón chico para la fila de Periods, Subjects y Limit.
@Composable
private fun SmallButton(text: String, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
        modifier = modifier
    ) {
        Text(text, color = Blue, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

// El error va dentro del diálogo, porque el diálogo tapa el que sale arriba de la pantalla.
@Composable
private fun LimitDialog(
    current: Int?,
    errorText: String?,
    isLoading: Boolean,
    onSave: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf(current?.toString().orEmpty()) }
    val value = text.toIntOrNull()
    val ok = value != null && value in 1..20

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.limit_title), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.limit_message))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.filter(Char::isDigit).take(2) },
                    label = { Text(stringResource(R.string.limit_label)) },
                    isError = text.isNotEmpty() && !ok,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                errorText?.let { Text(it, color = Red) }
            }
        },
        confirmButton = {
            TextButton(onClick = { value?.let(onSave) }, enabled = ok && value != current && !isLoading) {
                Text(stringResource(R.string.teams_admin_save), color = Blue)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel))
            }
        }
    )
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
