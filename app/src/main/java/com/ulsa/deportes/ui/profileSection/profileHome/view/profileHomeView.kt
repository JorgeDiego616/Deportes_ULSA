package com.ulsa.deportes.ui.profileSection.profileHome.view

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ulsa.deportes.R
import com.ulsa.deportes.ui.auth.data.SessionPreferences
import com.ulsa.deportes.ui.profileSection.profileHome.viewmodel.profileHomeViewModel
import com.ulsa.deportes.ui.qrSection.qrHome.data.EventPreferences
import com.ulsa.deportes.ui.qrSection.qrHome.data.QrPreferences
import com.ulsa.deportes.ui.qrSection.qrHome.model.EventResponse
import com.ulsa.deportes.ui.qrSection.qrHome.model.getFormattedDate
import com.ulsa.deportes.ui.qrSection.qrHome.model.getFormattedTimeRange
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.view.rememberMyPermissions
import com.ulsa.deportes.ui.users.model.ADMIN_ROLE

@Composable
fun profileHomeView(
    onLogout: () -> Unit = {},
    onNavigateToQr: () -> Unit = {},
    onNavigateToScan: () -> Unit = {},
    onNavigateToUsers: () -> Unit = {},
    onNavigateToSchedule: () -> Unit = {},
    onNavigateToStudents: () -> Unit = {},
    onNavigateToPlans: () -> Unit = {},
    onEditEvent: (EventResponse) -> Unit = {},
    onRegisterToEvent: (EventResponse) -> Unit = {},
    @Suppress("UNUSED_PARAMETER") homeViewModel: profileHomeViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val eventPreferences = remember { EventPreferences(context) }
    val qrPreferences = remember { QrPreferences(context) }
    // Con esto sé si soy estudiante, para no enseñarle el botón de crear eventos.
    val canCreateEvents = remember { SessionPreferences(context).canCreateEvents() }
    // Solo el ADMIN ve el botón Users. El servidor de todos modos revisa que lo sea.
    val isAdmin = remember { SessionPreferences(context).role() == ADMIN_ROLE }
    // Le pregunto al servidor si puedo manejar lo académico (el ADMIN siempre puede).
    val permissions = rememberMyPermissions()
    val eventListState = remember { mutableStateOf(eventPreferences.getEventList()) }
    val eventList by eventListState

    var eventToDelete by remember { mutableStateOf<EventResponse?>(null) }

    // Refrescar la lista de eventos cuando la pantalla se hace visible (RESUMED)
    LaunchedEffect(lifecycleOwner.lifecycle.currentState) {
        if (lifecycleOwner.lifecycle.currentState == Lifecycle.State.RESUMED) {
            eventListState.value = eventPreferences.getEventList()
        }
    }

    // Con tantos botones ya no cabía todo en celulares chicos, así que ahora se desliza.
    // heightIn(min = maxHeight) es para que siga centrado cuando sí cabe.
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.profile_personal_info),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Mostrar eventos guardados con botón para abrir y botón para eliminar
            if (eventList.isNotEmpty()) {
                Text(
                    stringResource(R.string.profile_your_events, eventList.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF6B7280),
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    eventList.reversed().forEach { event ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Botón del evento (abre registro/detalle)
                            Button(
                                onClick = { onRegisterToEvent(event) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF1A73E8),
                                    contentColor = Color.White
                                )
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f, fill = true),
                                        horizontalAlignment = Alignment.Start,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            event.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "${event.getFormattedDate()} · ${event.getFormattedTimeRange()} · ${event.venue}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.9f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Filled.ArrowRight,
                                        contentDescription = stringResource(R.string.profile_open_event),
                                        tint = Color.White
                                    )
                                }
                            }

                            // Puse el lápiz aquí porque al tocar el evento solo me abre el registro.
                            if (canCreateEvents) {
                                IconButton(
                                    onClick = { onEditEvent(event) },
                                    modifier = Modifier.height(56.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = stringResource(R.string.common_edit),
                                        tint = Color(0xFF1A73E8)
                                    )
                                }
                            }

                            // Botón de eliminar con icono de bote de basura
                            IconButton(
                                onClick = { eventToDelete = event },
                                modifier = Modifier.height(56.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = stringResource(R.string.profile_delete_event),
                                    tint = Color(0xFFD32F2F)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            // Los botones van agrupados por tema. Cada grupo solo sale si tengo algo que hacer ahí.
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Antes el estudiante entraba y hasta el final le salía el error; ahora ni ve estos botones.
                if (canCreateEvents) {
                    ProfileSection(title = stringResource(R.string.profile_section_events)) {
                        ProfileAction(
                            icon = Icons.Filled.Event,
                            title = stringResource(R.string.profile_create_event),
                            subtitle = stringResource(R.string.profile_create_event_hint),
                            onClick = onNavigateToQr
                        )
                        // Escanean los mismos que pueden crear eventos.
                        ProfileAction(
                            icon = Icons.Filled.QrCodeScanner,
                            title = stringResource(R.string.scan_title),
                            subtitle = stringResource(R.string.profile_scan_hint),
                            onClick = onNavigateToScan,
                            showDivider = false
                        )
                    }
                }

                // El horario lo ven todos; alumnos y planes, solo quien maneja lo académico.
                ProfileSection(title = stringResource(R.string.profile_section_academics)) {
                    ProfileAction(
                        icon = Icons.Filled.CalendarMonth,
                        title = stringResource(R.string.profile_schedule),
                        subtitle = stringResource(R.string.profile_schedule_hint),
                        onClick = onNavigateToSchedule,
                        showDivider = permissions.academics
                    )
                    if (permissions.academics) {
                        ProfileAction(
                            icon = Icons.Filled.School,
                            title = stringResource(R.string.profile_students),
                            subtitle = stringResource(R.string.profile_students_hint),
                            onClick = onNavigateToStudents
                        )
                        ProfileAction(
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            title = stringResource(R.string.profile_plans),
                            subtitle = stringResource(R.string.profile_plans_hint),
                            onClick = onNavigateToPlans,
                            showDivider = false
                        )
                    }
                }

                if (isAdmin) {
                    ProfileSection(title = stringResource(R.string.profile_section_admin)) {
                        ProfileAction(
                            icon = Icons.Filled.Group,
                            title = stringResource(R.string.profile_users),
                            subtitle = stringResource(R.string.profile_users_hint),
                            onClick = onNavigateToUsers,
                            showDivider = false
                        )
                    }
                }

                // Cerrar sesión va aparte y en rojo, para no tocarlo por error.
                OutlinedButton(
                    onClick = onLogout,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFD32F2F)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFD32F2F)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.profile_logout), fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // Diálogo de confirmación para eliminar evento utilizando identificadores únicos (eventId y qrToken)
    if (eventToDelete != null) {
        val target = eventToDelete!!
        AlertDialog(
            onDismissRequest = { eventToDelete = null },
            title = { Text(stringResource(R.string.profile_delete_dialog_title), fontWeight = FontWeight.Bold) },
            text = {
                Text(stringResource(R.string.profile_delete_dialog_message, target.title))
            },
            confirmButton = {
                Button(
                    onClick = {
                        // Sincronización precisa por identificadores únicos (eventId y qrToken) sin afectar otros eventos con títulos similares
                        eventPreferences.removeEvent(target.eventId)
                        eventPreferences.removeEvent(target.qrToken)

                        qrPreferences.removeQr(target.eventId)
                        qrPreferences.removeQr(target.qrToken)

                        eventListState.value = eventPreferences.getEventList()
                        eventToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F))
                ) {
                    Text(stringResource(R.string.profile_delete), color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Button(
                    onClick = { eventToDelete = null },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF5F5F5), contentColor = Color(0xFF1A73E8))
                ) {
                    Text(stringResource(R.string.profile_cancel), fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}
