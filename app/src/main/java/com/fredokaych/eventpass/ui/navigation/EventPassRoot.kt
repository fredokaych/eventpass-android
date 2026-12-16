package com.fredokaych.eventpass.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.fredokaych.eventpass.R
import com.fredokaych.eventpass.di.AppContainer
import com.fredokaych.eventpass.ui.auth.ForgotPasswordScreen
import com.fredokaych.eventpass.ui.auth.LoginScreen
import com.fredokaych.eventpass.ui.auth.NewPasswordScreen
import com.fredokaych.eventpass.ui.auth.RegisterScreen
import com.fredokaych.eventpass.ui.auth.VerifyEmailScreen
import com.fredokaych.eventpass.ui.checkin.CheckInScreen
import com.fredokaych.eventpass.ui.checkin.EventCheckInScreen
import com.fredokaych.eventpass.ui.components.OfflineScreen
import com.fredokaych.eventpass.ui.components.SetupScreen
import com.fredokaych.eventpass.ui.components.SplashScreen
import com.fredokaych.eventpass.ui.event.EventDetailScreen
import com.fredokaych.eventpass.ui.home.HomeScreen
import com.fredokaych.eventpass.ui.profile.ProfileScreen
import com.fredokaych.eventpass.ui.tickets.MyTicketsScreen
import com.fredokaych.eventpass.ui.tickets.TicketDetailScreen
import io.github.jan.supabase.auth.status.RefreshFailureCause
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.launch

/** Route names of the two navigation graphs. Values in braces are arguments. */
object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val FORGOT_PASSWORD = "forgot_password"
    const val NEW_PASSWORD = "new_password"
    const val VERIFY_EMAIL = "verify_email/{email}"

    const val HOME = "home"
    const val TICKETS = "tickets"
    const val CHECK_IN = "checkin"
    const val PROFILE = "profile"
    const val EVENT = "event/{id}"
    const val TICKET = "ticket/{registrationId}"
    const val EVENT_CHECK_IN = "checkin/{eventId}"

    fun verifyEmail(email: String) = "verify_email/${android.net.Uri.encode(email)}"
    fun event(id: String) = "event/$id"
    fun ticket(registrationId: String) = "ticket/$registrationId"
    fun eventCheckIn(eventId: String) = "checkin/$eventId"
}

/**
 * The root of the app. It decides from the Supabase session which graph to
 * show: the splash while the session loads, the auth screens when nobody is
 * signed in, and the main tabs with their detail screens when someone is.
 */
@Composable
fun EventPassRoot(container: AppContainer) {
    if (!container.isConfigured) {
        SetupScreen()
        return
    }
    val auth = container.requireAuth()
    val status by auth.sessionStatus.collectAsStateWithLifecycle()
    val passwordReset by container.passwordResetRequested.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    when (val current = status) {
        is SessionStatus.Initializing -> SplashScreen()

        is SessionStatus.RefreshFailure -> OfflineScreen(
            networkProblem = current.cause is RefreshFailureCause.NetworkError,
            onRetry = { scope.launch { runCatching { auth.retrySession() } } },
            onSignInAgain = { scope.launch { runCatching { auth.signOut() } } },
        )

        is SessionStatus.NotAuthenticated -> AuthNavHost(container)

        is SessionStatus.Authenticated -> {
            if (passwordReset) {
                NewPasswordScreen(container, onDone = { container.passwordResetRequested.value = false })
            } else {
                MainNavHost(container)
            }
        }
    }
}

/** Log in, register, verify the email and request a password reset. */
@Composable
private fun AuthNavHost(container: AppContainer) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Routes.LOGIN) {
        composable(Routes.LOGIN) {
            LoginScreen(
                container = container,
                onRegister = { navController.navigate(Routes.REGISTER) },
                onForgotPassword = { navController.navigate(Routes.FORGOT_PASSWORD) },
            )
        }
        composable(Routes.REGISTER) {
            RegisterScreen(
                container = container,
                onBack = { navController.popBackStack() },
                onNeedsConfirmation = { email ->
                    navController.navigate(Routes.verifyEmail(email)) {
                        // Leave the register screen so Back does not reopen the form.
                        popUpTo(Routes.LOGIN)
                    }
                },
            )
        }
        composable(
            route = Routes.VERIFY_EMAIL,
            arguments = listOf(navArgument("email") { type = NavType.StringType }),
        ) { entry ->
            VerifyEmailScreen(
                container = container,
                email = entry.arguments?.getString("email").orEmpty(),
                onOpenLogin = { navController.popBackStack(route = Routes.LOGIN, inclusive = false) },
            )
        }
        composable(Routes.FORGOT_PASSWORD) {
            ForgotPasswordScreen(container = container, onBack = { navController.popBackStack() })
        }
    }
}

/** The four tabs and the screens they open. */
@Composable
private fun MainNavHost(container: AppContainer) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in TAB_ROUTES

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                BottomBar(navController = navController, currentRoute = currentRoute)
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(padding),
        ) {
            composable(Routes.HOME) {
                HomeScreen(container = container, onOpenEvent = { navController.navigate(Routes.event(it)) })
            }
            composable(Routes.TICKETS) {
                MyTicketsScreen(
                    container = container,
                    onOpenTicket = { navController.navigate(Routes.ticket(it)) },
                    onBrowseEvents = { navController.navigateToTab(Routes.HOME) },
                )
            }
            composable(Routes.CHECK_IN) {
                CheckInScreen(container = container, onOpenEvent = { navController.navigate(Routes.eventCheckIn(it)) })
            }
            composable(Routes.PROFILE) {
                ProfileScreen(container = container, onOpenTicket = { navController.navigate(Routes.ticket(it)) })
            }
            composable(
                route = Routes.EVENT,
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { entry ->
                EventDetailScreen(
                    container = container,
                    eventId = entry.arguments?.getString("id").orEmpty(),
                    onBack = { navController.navigateUp() },
                    onOpenTicket = { navController.navigate(Routes.ticket(it)) },
                )
            }
            composable(
                route = Routes.TICKET,
                arguments = listOf(navArgument("registrationId") { type = NavType.StringType }),
            ) { entry ->
                TicketDetailScreen(
                    container = container,
                    registrationId = entry.arguments?.getString("registrationId").orEmpty(),
                    onBack = { navController.navigateUp() },
                )
            }
            composable(
                route = Routes.EVENT_CHECK_IN,
                arguments = listOf(navArgument("eventId") { type = NavType.StringType }),
            ) { entry ->
                EventCheckInScreen(
                    container = container,
                    eventId = entry.arguments?.getString("eventId").orEmpty(),
                    onBack = { navController.navigateUp() },
                )
            }
        }
    }
}

/** One button of the bottom bar. */
private class Tab(val route: String, val labelRes: Int, val icon: ImageVector)

private val TABS = listOf(
    Tab(Routes.HOME, R.string.nav_home, Icons.Default.Home),
    Tab(Routes.TICKETS, R.string.nav_tickets, Icons.Default.ConfirmationNumber),
    Tab(Routes.CHECK_IN, R.string.nav_check_in, Icons.Default.QrCodeScanner),
    Tab(Routes.PROFILE, R.string.nav_profile, Icons.Default.Person),
)

private val TAB_ROUTES = TABS.map { it.route }.toSet()

/** Switches tab without piling up copies of the same screen in the back stack. */
private fun NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun BottomBar(navController: NavHostController, currentRoute: String?) {
    NavigationBar {
        TABS.forEach { tab ->
            NavigationBarItem(
                selected = currentRoute == tab.route,
                onClick = { navController.navigateToTab(tab.route) },
                icon = { Icon(tab.icon, contentDescription = null) },
                label = { Text(stringResource(tab.labelRes)) },
            )
        }
    }
}
