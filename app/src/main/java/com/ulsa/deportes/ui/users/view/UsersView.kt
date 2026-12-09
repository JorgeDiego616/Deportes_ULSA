package com.ulsa.deportes.ui.users.view

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.ulsa.deportes.ui.auth.data.SessionPreferences
import com.ulsa.deportes.ui.components.OptionField
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.network.TeamsApiClient
import com.ulsa.deportes.ui.users.model.ADMIN_ROLE
import com.ulsa.deportes.ui.users.model.AppUser
import com.ulsa.deportes.ui.users.model.COORDINATOR_ROLE
import com.ulsa.deportes.ui.users.viewmodel.UsersUiState
import com.ulsa.deportes.ui.users.viewmodel.UsersViewModel

private val Blue = Color(0xFF1A73E8)
private val Red = Color(0xFFD32F2F)
private val Gray = Color(0xFF6B7280)

/** La lista de usuarios. Al tocar a alguien, el ADMIN le cambia el rol y, si es coordinador, sus permisos. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsersView(onBack: () -> Unit = {}, onSessionExpired: () -> Unit = {}) {
    val context = LocalContext.current
    val myId = remember { SessionPreferences(context).userId() }
    val api = remember { TeamsApiClient.createUsers(context) }
    val viewModel: UsersViewModel = viewModel(factory = UsersViewModel.Factory(api))
    val state by viewModel.state.collectAsState()

    val allRoles = stringResource(R.string.users_all_roles)
    var search by rememberSaveable { mutableStateOf("") }
    var roleFilter by rememberSaveable { mutableStateOf("") } // vacío = todos los roles
    var selected by remember { mutableStateOf<AppUser?>(null) }

    LaunchedEffect(Unit) { viewModel.load() }
    LaunchedEffect(state.sessionExpired) {
        if (state.sessionExpired) onSessionExpired()
    }

    // Busco en la lista que ya tengo, sin pedirle nada más al servidor.
    val query = search.trim()
    val visible = state.users.filter {
        (it.name.contains(query, ignoreCase = true) || it.studentId.contains(query)) &&
            (roleFilter.isEmpty() || it.role == roleFilter)
    }
    val errorText = state.error ?: state.errorRes?.let { stringResource(it) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.users_title), fontWeight = FontWeight.SemiBold) },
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
            OptionField(
                label = stringResource(R.string.users_role),
                value = roleFilter.ifEmpty { allRoles },
                options = listOf(allRoles) + state.roles,
                onPick = { roleFilter = if (it == allRoles) "" else it }
            )

            if (state.isLoading) {
                LinearProgressIndicator(color = Blue, modifier = Modifier.fillMaxWidth())
            }
            // Con el cuadro abierto, el error sale dentro de él.
            if (selected == null) {
                errorText?.let {
                    Text(it, color = Red)
                    TextButton(onClick = { viewModel.load() }) {
                        Text(stringResource(R.string.scan_retry), color = Blue)
                    }
                }
            }
            if (!state.isLoading && errorText == null && visible.isEmpty()) {
                Text(stringResource(R.string.users_empty), color = Gray)
            }

            LazyColumn {
                items(visible, key = { it.userId }) { user ->
                    // A mí mismo no me puedo cambiar el rol, así que mi renglón no se toca.
                    val isMe = user.userId == myId
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isMe) {
                                viewModel.clearError()
                                selected = user
                            }
                            .padding(vertical = 12.dp)
                    ) {
                        Text(
                            if (isMe) stringResource(R.string.users_you, user.name) else user.name,
                            fontWeight = FontWeight.Bold
                        )
                        Text(user.studentId, style = MaterialTheme.typography.bodySmall, color = Gray)
                        Text(roleText(user, state), style = MaterialTheme.typography.bodySmall, color = Blue)
                    }
                    HorizontalDivider()
                }
            }
        }
    }

    selected?.let { user ->
        UserDialog(
            user = user,
            state = state,
            errorText = errorText,
            onSave = { newRole, sports, academics ->
                // Uso como está ahora, por si antes se guardó el rol pero fallaron los permisos.
                val current = state.users.find { it.userId == user.userId } ?: user
                viewModel.save(current, newRole, sports, academics) { selected = null }
            },
            onDismiss = {
                selected = null
                // Si algo quedó a medias, al cerrar vuelvo a pedir la lista.
                if (errorText != null) viewModel.load()
            }
        )
    }
}

// Por ejemplo "COORDINADOR · Sports, Academics".
@Composable
private fun roleText(user: AppUser, state: UsersUiState): String {
    if (user.role != COORDINATOR_ROLE) return user.role

    val coordinator = state.coordinators[user.userId]
    val areas = listOfNotNull(
        stringResource(R.string.users_sports).takeIf { coordinator?.sports == true },
        stringResource(R.string.users_academics).takeIf { coordinator?.academics == true }
    )
    return "${user.role} · ${areas.joinToString().ifEmpty { stringResource(R.string.users_no_permissions) }}"
}

@Composable
private fun UserDialog(
    user: AppUser,
    state: UsersUiState,
    errorText: String?,
    onSave: (role: String, sports: Boolean, academics: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val current = state.coordinators[user.userId]
    var role by remember(user) { mutableStateOf(user.role) }
    var sports by remember(user) { mutableStateOf(current?.sports ?: false) }
    var academics by remember(user) { mutableStateOf(current?.academics ?: false) }

    // Su rol guardado, que puede ser otro si se guardó el rol pero fallaron los permisos.
    val saved = state.users.find { it.userId == user.userId } ?: user
    val changed = role != saved.role || (role == COORDINATOR_ROLE &&
        (current == null || sports != current.sports || academics != current.academics))

    AlertDialog(
        onDismissRequest = { if (!state.isLoading) onDismiss() },
        title = { Text(user.name, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OptionField(
                    label = stringResource(R.string.users_role),
                    value = role,
                    options = state.roles,
                    onPick = { role = it }
                )
                // Los permisos solo existen para el coordinador.
                if (role == COORDINATOR_ROLE) {
                    SwitchRow(stringResource(R.string.users_sports), sports) { sports = it }
                    SwitchRow(stringResource(R.string.users_academics), academics) { academics = it }
                }
                if (role == ADMIN_ROLE && saved.role != role) {
                    Text(stringResource(R.string.users_admin_warning), color = Red, style = MaterialTheme.typography.bodySmall)
                }
                if (role != saved.role) {
                    Text(stringResource(R.string.users_relogin, user.name), color = Gray, style = MaterialTheme.typography.bodySmall)
                }
                errorText?.let { Text(it, color = Red, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(role, sports, academics) },
                enabled = changed && !state.isLoading,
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

@Composable
private fun SwitchRow(text: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text)
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = Blue)
        )
    }
}
