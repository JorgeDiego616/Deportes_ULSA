package com.ulsa.deportes.ui.teamsSection.APIRequest.view

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ulsa.deportes.ui.components.AppImage
import com.ulsa.deportes.R
import com.ulsa.deportes.ui.components.ErrorView
import com.ulsa.deportes.ui.components.LoadingView
import com.ulsa.deportes.ui.components.SportCard
import com.ulsa.deportes.ui.components.SportHeader
import com.ulsa.deportes.ui.teamsSection.APIRequest.model.Team
import com.ulsa.deportes.ui.teamsSection.APIRequest.viewmodel.APIRequestViewModel
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.model.TeamStatus
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.view.teamCategoryName
import androidx.compose.ui.graphics.Color

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApiRequestView(
    onBack: () -> Unit = {},
    viewModel: APIRequestViewModel = viewModel()
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.teams_title),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.teams_back),
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            TeamsListContent(viewModel = viewModel)
        }
    }
}

@Composable
fun TeamsListContent(
    onTeamClick: (Team) -> Unit = {},
    onManageTeams: (() -> Unit)? = null,
    viewModel: APIRequestViewModel = viewModel()
) {
    LaunchedEffect(Unit) { viewModel.fetchStudents() }

    val students by viewModel.students.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()

    when {
        isLoading -> LoadingView(message = stringResource(R.string.teams_loading))
        error != null -> ErrorView(
            message = stringResource(R.string.teams_error_loading),
            onRetry = { viewModel.fetchStudents() },
            retryText = stringResource(R.string.scan_retry)
        )
        else -> LazyColumn(
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                SportHeader(
                    title = stringResource(R.string.teams_header),
                    subtitle = stringResource(R.string.teams_header_subtitle),
                    // Solo lo ve quien puede manejar equipos.
                    actionText = onManageTeams?.let { stringResource(R.string.teams_admin_title) },
                    onActionClick = onManageTeams
                )
            }
            items(students) { team ->
                TeamCard(team = team, onClick = { onTeamClick(team) })
            }
        }
    }
}

@Composable
fun TeamCard(team: Team, onClick: () -> Unit = {}) {
    SportCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        onClick = onClick,
        contentPadding = 16.dp
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            // Escudo / Foto del Equipo
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .size(64.dp)
                    .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), CircleShape)
            ) {
                AppImage(
                    model = team.photoUrl,
                    contentDescription = team.teamName,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Badge de Disciplina / Deporte
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        // Le agregué la categoría que manda el servidor (Men, Women o Mixed).
                        text = listOfNotNull(team.sport, team.category?.let { teamCategoryName(it) })
                            .joinToString(" · ")
                            .uppercase(),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Nombre del equipo
                Text(
                    text = team.teamName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Si el equipo no tiene entrenador, no enseño el renglón vacío.
                if (team.coachName.isNotBlank()) Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.teams_coach, team.coachName),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Si hay lugares o está lleno, y si yo ya estoy inscrito.
                team.status?.let { status ->
                    val available = status == TeamStatus.AVAILABLE
                    Text(
                        text = listOfNotNull(
                            stringResource(if (available) R.string.team_spots_available else R.string.team_full),
                            if (team.alreadyEnrolled) stringResource(R.string.team_enrolled_badge) else null
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (available) Color(0xFF1F7A4D) else Color(0xFFD32F2F),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
