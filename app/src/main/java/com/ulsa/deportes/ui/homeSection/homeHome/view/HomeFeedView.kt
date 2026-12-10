// Qué hace: la pestaña Home: partidos en fila, noticias en 2 columnas y el botón de mi horario.
// Por qué lo creé: para cambiar el Home de ejemplo por los datos reales del servidor.
package com.ulsa.deportes.ui.homeSection.homeHome.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ulsa.deportes.R
import com.ulsa.deportes.ui.homeSection.homeHome.viewmodel.HomeFeedViewModel
import com.ulsa.deportes.ui.matchesSection.matches.view.MatchCard
import com.ulsa.deportes.ui.matchesSection.matches.view.rememberNowEvery30s
import com.ulsa.deportes.ui.newsSection.newsCards.view.NewsCardItem
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.network.TeamsApiClient

@Composable
fun HomeFeedView(onOpenSchedule: () -> Unit) {
    val context = LocalContext.current
    val viewModel: HomeFeedViewModel = viewModel(
        factory = HomeFeedViewModel.Factory(TeamsApiClient.createMatches(context), TeamsApiClient.createNewsCards(context))
    )
    val state by viewModel.state.collectAsState()
    // El ViewModel sigue vivo al cambiar de pestaña, así que recargo cada vez que vuelvo a Home;
    // mientras carga sigo enseñando lo que ya tenía para que no parpadee.
    LaunchedEffect(Unit) { viewModel.load() }
    // La misma hora que usa la pestaña de partidos: con ella cambia Upcoming a Live y se quitan las noticias vencidas.
    val now = rememberNowEvery30s()
    val activeNews = state.news.filter { it.isActiveAt(now) }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(
            stringResource(R.string.home_feed_title), style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary
        )
        Text(
            stringResource(R.string.home_feed_subtitle), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))

        // ---- Arriba: partidos en una fila que se desliza a los lados ----
        SectionTitle(Icons.Filled.SportsSoccer, stringResource(R.string.home_feed_matches))
        Spacer(Modifier.height(8.dp))
        if (state.matches.isEmpty()) {
            Text(
                stringResource(if (state.isLoading) R.string.home_feed_loading else R.string.match_empty),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 4.dp)) {
                items(state.matches, key = { it.matchId }) { match ->
                    // Sin botones: en Home nadie edita, eso sigue en su pestaña.
                    MatchCard(
                        match = match, status = match.statusAt(now), isManager = false,
                        onEdit = {}, onScore = {}, onDelete = {}, modifier = Modifier.width(280.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // ---- En medio: noticias en 2 columnas que se deslizan hacia abajo ----
        SectionTitle(Icons.Filled.Newspaper, stringResource(R.string.home_feed_news))
        Spacer(Modifier.height(8.dp))
        // weight(1f) hace que las noticias usen el espacio que sobra y el botón quede siempre abajo.
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                activeNews.isEmpty() && state.isLoading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                activeNews.isEmpty() -> Text(
                    stringResource(R.string.news_card_empty), style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                else -> LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalItemSpacing = 10.dp
                ) {
                    items(activeNews, key = { it.cardId }) { card ->
                        // canEdit = false para que en Home no salgan Edit ni Delete.
                        NewsCardItem(card.copy(canEdit = false), onEdit = {}, onDelete = {}, compact = true)
                    }
                }
            }
        }
        if (state.hasError && !state.isLoading) {
            TextButton(onClick = { viewModel.load() }) { Text(stringResource(R.string.home_feed_retry)) }
        }

        Spacer(Modifier.height(12.dp))

        // ---- Abajo: botón para ver mi horario ----
        Button(
            onClick = onOpenSchedule,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            Icon(Icons.Filled.CalendarMonth, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.home_feed_schedule), fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun SectionTitle(icon: ImageVector, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    }
}
