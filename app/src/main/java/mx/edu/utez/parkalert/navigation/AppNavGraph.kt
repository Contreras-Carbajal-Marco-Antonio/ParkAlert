package mx.edu.utez.parkalert.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.launch
import mx.edu.utez.parkalert.AppContainer
import mx.edu.utez.parkalert.data.local.UserSession
import mx.edu.utez.parkalert.ui.components.BottomNavBar
import mx.edu.utez.parkalert.ui.components.LOGOUT_ITEM_ROUTE
import mx.edu.utez.parkalert.ui.components.LocalMessenger
import mx.edu.utez.parkalert.ui.components.adminNavItems
import mx.edu.utez.parkalert.ui.components.clientNavItems
import mx.edu.utez.parkalert.ui.screens.AdminDashboardScreen
import mx.edu.utez.parkalert.ui.screens.ClientMapScreen
import mx.edu.utez.parkalert.ui.screens.ForgotPasswordScreen
import mx.edu.utez.parkalert.ui.screens.LoginScreen
import mx.edu.utez.parkalert.ui.screens.ParkingDetailScreen
import mx.edu.utez.parkalert.ui.screens.ParkingFormScreen
import mx.edu.utez.parkalert.ui.screens.RegisterScreen
import mx.edu.utez.parkalert.ui.screens.ReservationsScreen
import mx.edu.utez.parkalert.ui.screens.ShareStreetScreen
import mx.edu.utez.parkalert.ui.viewmodels.AppViewModelProvider
import mx.edu.utez.parkalert.ui.viewmodels.AuthViewModel

/** Pantalla principal según el rol: Cliente -> mapa, Anfitrión -> panel. */
private fun homeRouteFor(session: UserSession): String = when {
    !session.isLoggedIn -> AppRoutes.Login.route
    session.isAdmin -> AppRoutes.AdminDashboard.route
    else -> AppRoutes.ClientMap.route
}

private val authRoutes = setOf(
    AppRoutes.Login.route,
    AppRoutes.Register.route,
    AppRoutes.ForgotPassword.route
)

@Composable
fun AppNavGraph(appContainer: AppContainer) {
    val navController = rememberNavController()

    // El AuthViewModel vive a nivel Activity (compartido por Login y Registro)
    val authViewModel: AuthViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val session by authViewModel.sessionState.collectAsStateWithLifecycle()

    // Esperar a que DataStore emita el estado inicial de la sesión
    val currentSession = session ?: run {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) { CircularProgressIndicator() }
        return
    }
    val startDestination = remember { homeRouteFor(currentSession) }

    // Mensajes (Snackbar) que sobreviven a la navegación entre pantallas
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val messenger: (String) -> Unit = remember {
        { message ->
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(message)
            }
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentSession.isLoggedIn && currentRoute != null && currentRoute !in authRoutes

    // Punto verde en "Mi Reserva" cuando el cliente tiene una reserva activa
    val clientReservationsFlow = remember(currentSession.userId) {
        appContainer.reservationRepository.observeClientReservations(currentSession.userId)
    }
    val clientReservations by clientReservationsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    val logout: () -> Unit = {
        authViewModel.logout {
            messenger("Sesión cerrada")
            navController.navigate(AppRoutes.Login.route) {
                popUpTo(navController.graph.id) { inclusive = true }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets.navigationBars,
        bottomBar = {
            if (showBottomBar) {
                val items = if (currentSession.isAdmin) {
                    adminNavItems()
                } else {
                    clientNavItems(hasActiveReservation = clientReservations.isNotEmpty())
                }
                BottomNavBar(items = items, currentRoute = currentRoute) { item ->
                    when (item.route) {
                        LOGOUT_ITEM_ROUTE -> logout()
                        AppRoutes.ParkingForm.route -> navController.navigate(AppRoutes.ParkingForm.create()) {
                            launchSingleTop = true
                        }
                        else -> navController.navigateFromBottomBar(item.route, homeRouteFor(currentSession))
                    }
                }
            }
        }
    ) { innerPadding ->
        CompositionLocalProvider(LocalMessenger provides messenger) {
            NavHost(
                navController = navController,
                startDestination = startDestination,
                modifier = Modifier
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            ) {
                // ----------------- Autenticación -----------------
                composable(AppRoutes.Login.route) {
                    LoginScreen(
                        viewModel = authViewModel,
                        onNavigateToRegister = { navController.navigate(AppRoutes.Register.route) },
                        onForgotPassword = { navController.navigate(AppRoutes.ForgotPassword.route) },
                        onLoginSuccess = { newSession -> navController.navigateToHome(newSession) }
                    )
                }

                composable(AppRoutes.Register.route) {
                    RegisterScreen(
                        viewModel = authViewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onRegisterSuccess = { newSession -> navController.navigateToHome(newSession) }
                    )
                }

                composable(AppRoutes.ForgotPassword.route) {
                    ForgotPasswordScreen(
                        viewModel = viewModel(factory = AppViewModelProvider.Factory),
                        onNavigateBack = { navController.popBackStack() },
                        onCompleted = { navController.popBackStack() }
                    )
                }

                // ----------------- Cliente -----------------
                composable(AppRoutes.ClientMap.route) {
                    ClientMapScreen(
                        viewModel = viewModel(factory = AppViewModelProvider.Factory),
                        onParkingClick = { id -> navController.navigate(AppRoutes.ParkingDetail.create(id)) },
                        onShareStreet = { navController.navigate(AppRoutes.ShareStreet.route) }
                    )
                }

                composable(
                    route = AppRoutes.ParkingDetail.route,
                    arguments = listOf(navArgument(AppRoutes.ParkingDetail.ARG_ID) { type = NavType.LongType })
                ) {
                    ParkingDetailScreen(
                        viewModel = viewModel(factory = AppViewModelProvider.Factory),
                        onNavigateBack = { navController.popBackStack() },
                        onGoToReservations = {
                            navController.navigateFromBottomBar(AppRoutes.Reservations.route, AppRoutes.ClientMap.route)
                        }
                    )
                }

                composable(AppRoutes.Reservations.route) {
                    ReservationsScreen(
                        viewModel = viewModel(factory = AppViewModelProvider.Factory),
                        onGoToMap = {
                            navController.navigateFromBottomBar(AppRoutes.ClientMap.route, AppRoutes.ClientMap.route)
                        },
                        onLogout = logout
                    )
                }

                composable(AppRoutes.ShareStreet.route) {
                    ShareStreetScreen(
                        viewModel = viewModel(factory = AppViewModelProvider.Factory),
                        onNavigateBack = { navController.popBackStack() },
                        onPublished = {
                            navController.navigateFromBottomBar(AppRoutes.ClientMap.route, AppRoutes.ClientMap.route)
                        }
                    )
                }

                // ----------------- Anfitrión -----------------
                composable(AppRoutes.AdminDashboard.route) {
                    AdminDashboardScreen(
                        viewModel = viewModel(factory = AppViewModelProvider.Factory),
                        onCreateParking = { navController.navigate(AppRoutes.ParkingForm.create()) },
                        onEditParking = { id -> navController.navigate(AppRoutes.ParkingForm.create(id)) }
                    )
                }

                composable(
                    route = AppRoutes.ParkingForm.route,
                    arguments = listOf(navArgument(AppRoutes.ParkingForm.ARG_ID) {
                        type = NavType.LongType
                        defaultValue = -1L
                    })
                ) {
                    ParkingFormScreen(
                        viewModel = viewModel(factory = AppViewModelProvider.Factory),
                        onNavigateBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}

/** Después de login/registro: limpia la pila y abre el home del rol. */
private fun NavHostController.navigateToHome(session: UserSession) {
    navigate(homeRouteFor(session)) {
        popUpTo(graph.id) { inclusive = true }
    }
}

/** Navegación de la barra inferior: no apila pantallas repetidas. */
private fun NavHostController.navigateFromBottomBar(route: String, homeRoute: String) {
    navigate(route) {
        popUpTo(homeRoute)
        launchSingleTop = true
    }
}
