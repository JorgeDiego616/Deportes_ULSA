// Qué hace: la pestaña NEWS con las tarjetas apiladas, el botón para crear y el formulario.
// Por qué lo creé: para cambiar las noticias de ejemplo por las tarjetas reales del servidor.
package com.ulsa.deportes.ui.newsSection.newsCards.view

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ulsa.deportes.R
import com.ulsa.deportes.ui.components.AppImage
import com.ulsa.deportes.ui.newsSection.newsCards.model.MAX_NEWS_CARDS
import com.ulsa.deportes.ui.newsSection.newsCards.model.NEWS_CARD_DURATIONS
import com.ulsa.deportes.ui.newsSection.newsCards.model.NewsCardColor
import com.ulsa.deportes.ui.newsSection.newsCards.model.NewsCardRequest
import com.ulsa.deportes.ui.newsSection.newsCards.model.NewsCardResponse
import com.ulsa.deportes.ui.newsSection.newsCards.viewmodel.NewsCardsViewModel
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.network.TeamsApiClient
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.view.rememberMyPermissions
import java.time.Duration
import java.time.Instant

private val FAB_BLUE = Color(0xFF1A73E8)

@Composable
fun NewsCardsView(onSessionExpired: () -> Unit) {
    val context = LocalContext.current
    val viewModel: NewsCardsViewModel = viewModel(
        factory = NewsCardsViewModel.Factory(TeamsApiClient.createNewsCards(context))
    )
    val state by viewModel.state.collectAsState()
    // ADMIN o COORDINADOR con permiso académico. El que de verdad decide es el servidor.
    val canCreate = rememberMyPermissions().academics

    // Si mi sesión venció, me manda al login igual que en Teams.
    LaunchedEffect(state.sessionExpired) { if (state.sessionExpired) onSessionExpired() }

    // creating: el formulario está abierto para una nueva. editing: la tarjeta que estoy editando (null si ninguna).
    var editing by remember { mutableStateOf<NewsCardResponse?>(null) }
    var creating by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<NewsCardResponse?>(null) }
    val isFull = state.cards.size >= MAX_NEWS_CARDS
    val errorText = state.error ?: state.errorRes?.let { stringResource(it) }

    Scaffold(
        // Sin insets propios: la barra de abajo ya la acomoda el Scaffold de las pestañas.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (canCreate) {
                // El mismo botón redondo y azul que en Teams; con 10 tarjetas se pone gris y no abre nada.
                FloatingActionButton(
                    onClick = { if (!isFull) creating = true },
                    containerColor = if (isFull) MaterialTheme.colorScheme.surfaceVariant else FAB_BLUE,
                    contentColor = if (isFull) MaterialTheme.colorScheme.onSurfaceVariant else Color.White
                ) {
                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.news_card_new))
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Text(
                stringResource(R.string.news_card_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                stringResource(R.string.news_card_subtitle), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            // El aviso del máximo lo pongo aquí porque el botón redondo no tiene espacio para texto.
            if (canCreate && isFull) {
                Text(
                    stringResource(R.string.news_card_max, MAX_NEWS_CARDS), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Spacer(Modifier.height(16.dp))

            when {
                state.isLoading && state.cards.isEmpty() ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }

                state.cards.isEmpty() -> EmptyNews()

                // LazyColumn ya se desliza arriba y abajo cuando no caben.
                else -> LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 88.dp) // para que el botón no tape la última
                ) {
                    items(state.cards, key = { it.cardId }) { card ->
                        NewsCardItem(card, onEdit = { editing = card }, onDelete = { toDelete = card })
                    }
                }
            }
        }
    }

    if (creating || editing != null) {
        NewsCardFormDialog(
            card = editing,
            isSaving = state.isSaving,
            serverError = errorText,
            onDismiss = { creating = false; editing = null; viewModel.clearError() },
            onSave = { request ->
                viewModel.save(editing?.cardId, request) { creating = false; editing = null }
            }
        )
    } else if (errorText != null) {
        // Errores que no son del formulario (cargar o borrar).
        AlertDialog(
            onDismissRequest = viewModel::clearError,
            confirmButton = { TextButton(onClick = viewModel::clearError) { Text(stringResource(R.string.news_card_ok)) } },
            text = { Text(errorText) }
        )
    }

    toDelete?.let { card ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text(stringResource(R.string.news_card_delete_title)) },
            text = { Text(stringResource(R.string.news_card_delete_text, card.title)) },
            confirmButton = {
                TextButton(onClick = { viewModel.delete(card.cardId); toDelete = null }) {
                    Text(stringResource(R.string.news_card_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text(stringResource(R.string.news_card_cancel)) } }
        )
    }
}

@Composable
private fun EmptyNews() {
    Column(Modifier.fillMaxWidth().padding(top = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Filled.Newspaper, contentDescription = null, modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.outline)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.news_card_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Una tarjeta de noticia. La dejé pública para usarla también en Home (ahí con canEdit = false). */
@Composable
fun NewsCardItem(
    card: NewsCardResponse,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val background = NewsCardColor.from(card.color).color
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = background, contentColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        if (!card.imageUrl.isNullOrBlank()) {
            AppImage(
                model = card.imageUrl,
                contentDescription = card.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(if (compact) 100.dp else 160.dp)
            )
        }
        Column(Modifier.padding(if (compact) 12.dp else 16.dp)) {
            Text(
                card.title,
                style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(card.description, style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Lo que le queda en una cápsula clarita sobre el color de la tarjeta.
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.2f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Icon(Icons.Filled.Timer, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(timeLeft(card), style = MaterialTheme.typography.labelSmall)
                }
                Spacer(Modifier.weight(1f))
                if (card.canEdit) {
                    TextButton(onClick = onEdit, colors = ButtonDefaults.textButtonColors(contentColor = Color.White)) {
                        Text(stringResource(R.string.news_card_edit))
                    }
                    TextButton(onClick = onDelete, colors = ButtonDefaults.textButtonColors(contentColor = Color.White)) {
                        Text(stringResource(R.string.news_card_delete))
                    }
                }
            }
        }
    }
}

@Composable
private fun timeLeft(card: NewsCardResponse): String {
    val expires = card.expiresAtInstant() ?: return ""
    val hours = Duration.between(Instant.now(), expires).toHours()
    return if (hours >= 1) stringResource(R.string.news_card_expires_in, hours.toInt())
    else stringResource(R.string.news_card_expires_soon)
}

// Las mismas reglas que el servidor, para avisar antes de mandar.
private val URL_REGEX = Regex("^https?://\\S+$", RegexOption.IGNORE_CASE)

@Composable
private fun NewsCardFormDialog(
    card: NewsCardResponse?,
    isSaving: Boolean,
    serverError: String?,
    onDismiss: () -> Unit,
    onSave: (NewsCardRequest) -> Unit
) {
    // Al editar, el formulario empieza con lo que ya tenía la tarjeta.
    var title by rememberSaveable { mutableStateOf(card?.title.orEmpty()) }
    var description by rememberSaveable { mutableStateOf(card?.description.orEmpty()) }
    var color by rememberSaveable { mutableStateOf(card?.color ?: NewsCardColor.BLUE.apiName) }
    var duration by rememberSaveable { mutableIntStateOf(card?.durationHours ?: 24) }
    var imageUrl by rememberSaveable { mutableStateOf(card?.imageUrl.orEmpty()) }

    val titleError = if (title.trim().length !in 3..60) stringResource(R.string.news_card_title_error) else null
    val descriptionError = if (description.trim().length !in 10..300) stringResource(R.string.news_card_description_error) else null
    val imageError = imageUrl.trim().let {
        if (it.isNotEmpty() && (it.length > 500 || !URL_REGEX.matches(it))) stringResource(R.string.news_card_image_error) else null
    }
    val isValid = titleError == null && descriptionError == null && imageError == null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (card == null) R.string.news_card_new_title else R.string.news_card_edit_title)) },
        text = {
            // Con scroll por si el teclado tapa la parte de abajo en pantallas chicas.
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title, onValueChange = { title = it.take(60) }, label = { Text(stringResource(R.string.news_card_field_title)) },
                    singleLine = true, isError = title.isNotEmpty() && titleError != null,
                    supportingText = { Text(titleError ?: "${title.trim().length}/60") }
                )
                OutlinedTextField(
                    value = description, onValueChange = { description = it.take(300) },
                    label = { Text(stringResource(R.string.news_card_field_description)) },
                    minLines = 3, isError = description.isNotEmpty() && descriptionError != null,
                    supportingText = { Text(descriptionError ?: "${description.trim().length}/300") }
                )

                Text(stringResource(R.string.news_card_field_color), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NewsCardColor.entries.forEach { option ->
                        val selected = color == option.apiName
                        Box(
                            Modifier.size(36.dp).clip(CircleShape).background(option.color)
                                .border(if (selected) 3.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                .clickable { color = option.apiName },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Text(stringResource(R.string.news_card_field_duration), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NEWS_CARD_DURATIONS.forEach { hours ->
                        FilterChip(
                            selected = duration == hours, onClick = { duration = hours },
                            label = {
                                Text(if (hours == 24) stringResource(R.string.news_card_one_day)
                                     else stringResource(R.string.news_card_days, hours / 24))
                            }
                        )
                    }
                }
                if (card != null) {
                    Text(stringResource(R.string.news_card_duration_note), style = MaterialTheme.typography.bodySmall)
                }

                OutlinedTextField(
                    value = imageUrl, onValueChange = { imageUrl = it }, label = { Text(stringResource(R.string.news_card_field_image)) },
                    singleLine = true, isError = imageError != null, supportingText = imageError?.let { { Text(it) } }
                )

                serverError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(
                enabled = isValid && !isSaving,
                onClick = {
                    onSave(NewsCardRequest(title.trim(), description.trim(), color, duration, imageUrl.trim().ifEmpty { null }))
                }
            ) { Text(stringResource(if (isSaving) R.string.news_card_saving else R.string.news_card_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.news_card_cancel)) } }
    )
}
