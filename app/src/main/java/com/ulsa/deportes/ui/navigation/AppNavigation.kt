package com.ulsa.deportes.ui.navigation

import android.app.Application
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Api
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Start

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ulsa.deportes.R
import com.ulsa.deportes.common.preferences.AppPreferences
import com.ulsa.deportes.ui.auth.data.SessionPreferences
import com.ulsa.deportes.ui.auth.domain.AuthRepository
import com.ulsa.deportes.ui.auth.domain.AuthRepositoryImpl
import com.ulsa.deportes.ui.auth.view.LoginScreenView
import com.ulsa.deportes.ui.auth.view.RegisterScreenView
import com.ulsa.deportes.ui.auth.viewmodel.LoginViewModel
import com.ulsa.deportes.ui.auth.viewmodel.LogoutViewModel
import com.ulsa.deportes.ui.auth.viewmodel.RegisterViewModel
import com.ulsa.deportes.ui.homeSection.homeHome.view.HomeHomeview
import com.ulsa.deportes.ui.matchesSection.matchesHome.view.matchesHomeView
import com.ulsa.deportes.ui.newsSection.newsHome.view.NewsHomeView
import com.ulsa.deportes.ui.onboarding.data.OnboardingPreferences
import com.ulsa.deportes.ui.onboarding.view.OnboardingScreenView
import com.ulsa.deportes.ui.onboarding.viewmodel.OnboardingViewModel
import com.ulsa.deportes.ui.profileSection.profileHome.view.profileHomeView
import com.ulsa.deportes.ui.qrSection.qrHome.view.QrScreenView
import com.ulsa.deportes.ui.qrSection.qrHome.view.RegistrationScreenView
import com.ulsa.deportes.ui.qrSection.qrScan.view.ScanScreenView
import com.ulsa.deportes.ui.details.view.*
import com.ulsa.deportes.ui.teamsSection.APIRequest.view.ApiRequestView
import com.ulsa.deportes.ui.teamsSection.enrollment.view.TeamEnrollmentView
import com.ulsa.deportes.ui.teamsSection.teamsAdmin.view.TeamsAdminView
import com.ulsa.deportes.ui.users.view.UsersView
import com.ulsa.deportes.ui.academics.view.ScheduleView
import com.ulsa.deportes.ui.academics.view.StudentsView
import com.ulsa.deportes.ui.academics.view.PlansView
import com.ulsa.deportes.ui.teamsSection.teamsHome.view.teamsHomeView

/** Ruta interna (no es tab) para la pantalla de creación de QR. */
private const val QR_ROUTE = "qr_screen"
/** La misma pantalla, pero abierta para editar el evento que le mando. */
private const val EDIT_EVENT_ROUTE = "qr_screen/{eventId}"
/** Ruta de la pantalla para manejar equipos. */
private const val TEAMS_ADMIN_ROUTE = "teams_admin"
/** Ruta de la pantalla para escanear los pases. */
private const val SCAN_ROUTE = "scan_qr"
/** Ruta de la pantalla donde el ADMIN cambia roles y permisos. */
private const val USERS_ROUTE = "users"
/** Ruta del horario semanal. */
private const val SCHEDULE_ROUTE = "schedule"
/** Ruta de la lista de alumnos para asignarles carrera. */
private const val STUDENTS_ROUTE = "students"
/** Ruta de los planes académicos y sus periodos. */
private const val PLANS_ROUTE = "plans"
/** Ruta interna para la pantalla de registro a eventos. */
private const val REGISTRATION_ROUTE = "registration_screen/{eventId}"
/** Ruta para la pantalla de registro de usuario. */
private const val REGISTER_ROUTE = "register"

/**
 * Sealed class defining all bottom-tab routes with their metadata.
 */
sealed class AppRoute(val route: String, @StringRes val labelRes: Int, val icon: ImageVector) {
    object Onboarding : AppRoute("onboarding", R.string.nav_onboarding, Icons.Filled.Start)
    object Login : AppRoute("login", R.string.nav_login, Icons.Filled.Person)
    object APIRequest : AppRoute("api_request", R.string.nav_api, Icons.Filled.Api)
    object TeamsSection : AppRoute("team_section", R.string.nav_teams, Icons.Filled.SportsSoccer)
    object HomeHome : AppRoute("home_home", R.string.nav_home, Icons.Filled.Home)
    object NewsSection : AppRoute("news_section", R.string.nav_news, Icons.Filled.Newspaper)
    object MatchesSection : AppRoute("matches_section", R.string.nav_matches, Icons.Filled.CalendarMonth)
    object ProfileSection : AppRoute("profile_section", R.string.nav_profile, Icons.Filled.Person)
}

/** Ordered list of all tabs shown in the bottom bar. */
private val TABS = listOf(
    AppRoute.HomeHome,
    AppRoute.TeamsSection,
    AppRoute.NewsSection,
    AppRoute.MatchesSection,
    AppRoute.ProfileSection,
)

/**
 * Grafo de navegación de nivel raíz.
 */
@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val application = context.applicationContext as Application
    
    // Create AuthRepository once
    val authRepository: AuthRepository = remember { AuthRepositoryImpl(application) }
    
    // Logic to decide start destination based on onboarding status AND session validity
    val startDestination = remember {
        val appPrefs = AppPreferences(context)
        val onboardingPrefs = OnboardingPreferences(appPrefs)
        val sessionPrefs = SessionPreferences(context)
        
        if (!onboardingPrefs.isOnboardingCompleted()) {
            AppRoute.Onboarding.route
        } else if (sessionPrefs.isSessionValid()) {
            "tabs"
        } else {
            AppRoute.Login.route
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(AppRoute.Onboarding.route) {
            val onboardingViewModel: OnboardingViewModel = viewModel(
                factory = OnboardingViewModel.Factory(application)
            )
            OnboardingScreenView(
                viewModel = onboardingViewModel,
                onFinished = {
                    navController.navigate(AppRoute.Login.route) {
                        popUpTo(AppRoute.Onboarding.route) { inclusive = true }
                    }
                }
            )
        }

        composable(AppRoute.Login.route) {
            val loginViewModel: LoginViewModel = viewModel(
                factory = LoginViewModel.Factory(application, authRepository)
            )
            LoginScreenView(
                viewModel = loginViewModel,
                onLoginSuccess = {
                    navController.navigate("tabs") {
                        popUpTo(AppRoute.Login.route) { inclusive = true }
                    }
                },
                onNavigateToRegister = {
                    navController.navigate(REGISTER_ROUTE)
                }
            )
        }

        composable(REGISTER_ROUTE) {
            val registerViewModel: RegisterViewModel = viewModel(
                factory = RegisterViewModel.Factory(application, authRepository)
            )
            RegisterScreenView(
                viewModel = registerViewModel,
                onRegisterSuccess = {
                    navController.navigate("tabs") {
                        popUpTo(REGISTER_ROUTE) { inclusive = true }
                        popUpTo(AppRoute.Login.route) { inclusive = true }
                    }
                },
                onBackToLogin = {
                    navController.popBackStack()
                }
            )
        }

        composable("tabs") {
            // Le paso el mismo authRepository del login para que pueda cerrar mi sesión en el servidor.
            val logoutViewModel: LogoutViewModel = viewModel(
                factory = LogoutViewModel.Factory(application, authRepository)
            )
            TabsScaffold(
                onLogout = {
                    logoutViewModel.logout {
                        navController.navigate(AppRoute.Login.route) {
                            popUpTo("tabs") { inclusive = true }
                        }
                    }
                },
                onNavigateToFirstApi = { navController.navigate("api_request") },
                onNavigateToSharedPreferencesExample = { navController.navigate("shared_preferences_example") },
                onNavigateToJetPackComposeExample = { navController.navigate("jetpack_compose_examples") },
                onNavigateTodetailColumn = { navController.navigate("detail_Column") }
            )
        }

        composable("api_request") {
            ApiRequestView(onBack = { navController.popBackStack() })
        }
    }
}


@Composable
private fun TabsScaffold(
    onLogout: () -> Unit,
    onNavigateToFirstApi: () -> Unit,
    onNavigateToSharedPreferencesExample: () -> Unit,
    onNavigateToJetPackComposeExample: () -> Unit,
    onNavigateTodetailColumn: () -> Unit
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar {
                TABS.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.route,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.startDestinationId) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = stringResource(tab.labelRes)) },
                        label = { Text(stringResource(tab.labelRes), fontSize = 10.sp) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AppRoute.TeamsSection.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(AppRoute.TeamsSection.route) {
                teamsHomeView(
                    // Ahora mando el id del equipo, porque el detalle lo pide al servidor.
                    onNavigateToTeam = { teamId ->
                        navController.navigate("team_enrollment/${Uri.encode(teamId)}")
                    },
                    onManageTeams = { navController.navigate(TEAMS_ADMIN_ROUTE) },
                    onNavigateToFirstApi = onNavigateToFirstApi
                )
            }
            // Si mi sesión venció, cierro sesión para que me mande al login.
            composable(TEAMS_ADMIN_ROUTE) {
                TeamsAdminView(
                    onBack = { navController.popBackStack() },
                    onSessionExpired = onLogout
                )
            }
            composable(AppRoute.HomeHome.route) {
                HomeHomeview(
                    onNavigateToMatch = { matchId -> navController.navigate("match_detail/$matchId") },
                    onNavigateToNews = { newsId -> navController.navigate("news_detail/$newsId") },
                    onNavigateToEvent = { eventId -> navController.navigate("event_detail/$eventId") }
                )
            }
            composable(AppRoute.NewsSection.route) { NewsHomeView() }
            composable(AppRoute.MatchesSection.route) {
                matchesHomeView(
                    onNavigateToMatch = { matchId -> navController.navigate("match_detail/$matchId") }
                )
            }
            composable(AppRoute.ProfileSection.route) {
                profileHomeView(
                    onLogout = onLogout,
                    onNavigateToQr = { navController.navigate(QR_ROUTE) },
                    onNavigateToScan = { navController.navigate(SCAN_ROUTE) },
                    onNavigateToUsers = { navController.navigate(USERS_ROUTE) },
                    onNavigateToSchedule = { navController.navigate(SCHEDULE_ROUTE) },
                    onNavigateToStudents = { navController.navigate(STUDENTS_ROUTE) },
                    onNavigateToPlans = { navController.navigate(PLANS_ROUTE) },
                    onEditEvent = { event -> navController.navigate("qr_screen/${event.eventId}") },
                    onRegisterToEvent = { event ->
                        navController.navigate("registration_screen/${event.eventId}")
                    }
                )
            }
            composable(QR_ROUTE) {
                QrScreenView(onBack = { navController.popBackStack() })
            }
            // Igual que en las otras: si mi sesión venció, me manda al login.
            composable(SCHEDULE_ROUTE) {
                ScheduleView(
                    onBack = { navController.popBackStack() },
                    onSessionExpired = onLogout
                )
            }
            composable(STUDENTS_ROUTE) {
                StudentsView(
                    onBack = { navController.popBackStack() },
                    onSessionExpired = onLogout
                )
            }
            composable(PLANS_ROUTE) {
                PlansView(
                    onBack = { navController.popBackStack() },
                    onSessionExpired = onLogout
                )
            }
            composable(USERS_ROUTE) {
                UsersView(
                    onBack = { navController.popBackStack() },
                    onSessionExpired = onLogout
                )
            }
            // Si mi sesión ya venció, cierro sesión para que me mande al login.
            composable(SCAN_ROUTE) {
                ScanScreenView(
                    onBack = { navController.popBackStack() },
                    onSessionExpired = onLogout
                )
            }
            // Cuando toco el lápiz en mi perfil, entro directo a editar ese evento.
            composable(
                route = EDIT_EVENT_ROUTE,
                arguments = listOf(navArgument("eventId") { type = NavType.StringType })
            ) { backStackEntry ->
                QrScreenView(
                    eventIdToEdit = backStackEntry.arguments?.getString("eventId"),
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                route = REGISTRATION_ROUTE,
                arguments = listOf(navArgument("eventId") { type = NavType.StringType })
            ) { backStackEntry ->
                val eventId = backStackEntry.arguments?.getString("eventId") ?: return@composable
                val context = LocalContext.current
                val eventPreferences = remember { com.ulsa.deportes.ui.qrSection.qrHome.data.EventPreferences(context) }
                val event = eventPreferences.getEventList().find { it.eventId == eventId }
                if (event != null) {
                    RegistrationScreenView(event = event, onBack = { navController.popBackStack() })
                } else {
                    androidx.compose.material3.Text(
                        text = stringResource(R.string.nav_event_not_found),
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        style = androidx.compose.material3.MaterialTheme.typography.bodyMedium
                    )
                }
            }

            // F06: Detalle de Partido, Noticia, Evento y Equipo
            composable(
                route = "match_detail/{id}",
                arguments = listOf(navArgument("id") { type = NavType.IntType })
            ) {
                MatchDetailView(onBack = { navController.popBackStack() })
            }
            composable(
                route = "news_detail/{id}",
                arguments = listOf(navArgument("id") { type = NavType.IntType })
            ) {
                NewsDetailView(onBack = { navController.popBackStack() })
            }
            composable(
                route = "event_detail/{id}",
                arguments = listOf(navArgument("id") { type = NavType.IntType })
            ) {
                EventDetailView(onBack = { navController.popBackStack() })
            }
            // Antes abría estadísticas de partidos de prueba; ahora el detalle con lo que manda el servidor.
            composable(
                route = "team_enrollment/{teamId}",
                arguments = listOf(navArgument("teamId") { type = NavType.StringType })
            ) { backStackEntry ->
                TeamEnrollmentView(
                    teamId = backStackEntry.arguments?.getString("teamId").orEmpty(),
                    onBack = { navController.popBackStack() },
                    onSessionExpired = onLogout
                )
            }
        }
    }
}
