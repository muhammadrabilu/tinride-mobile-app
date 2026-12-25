package com.tinride.ui

import kotlinx.coroutines.flow.first
import androidx.compose.runtime.snapshotFlow
import com.tinride.ui.screens.trip.TripScreenDestination
import com.tinride.ui.screens.home.HomeScreenDestination
import com.tinride.ui.screens.auth.AuthMediatorDestination
import com.tinride.core.util.AppToast
import com.tinride.data.local.model.AppPreferences
import com.tinride.data.repositories.PushRepository
import com.tinride.core.push.PushEvents
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.tinride.core.util.ForceUpdate
import com.tinride.core.util.SessionEnd
import com.tinride.core.util.SharedScope.appScope
import com.tinride.data.local.model.CurrentUser
import com.tinride.data.repositories.AppVersionRepository
import com.tinride.data.repositories.AuthRepository
import com.tinride.shared.ui.theme.AppTheme
import com.tinride.shared.ui.theme.White
import com.tinride.ui.screens.component.BottomBar
import com.tinride.ui.screens.auth.LoginScreenDestination
import com.tinride.ui.screens.component.ToastHost
import com.tinride.ui.screens.update.UpdateRequiredScreen
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * The whole app, for Android (MainActivity) and iOS (MainViewController):
 *  - a build below the server's minBuild sees only the Update required screen;
 *  - a session the server ended (logged in elsewhere, suspended) clears the phone's data and goes to Login;
 *  - the bottom bar is the signed-in role's (passenger, driver, park) and shows on its tabs only;
 *  - AppToast messages show above everything.
 */
@Composable
fun App() {
    AppTheme {
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination
        val currentUser = koinInject<CurrentUser>()
        val authRepository = koinInject<AuthRepository>()
        val appVersionRepository = koinInject<AppVersionRepository>()
        val user by currentUser.user.collectAsState()

        // Push notifications: this phone's token on the backend while someone is logged in (again when the token or
        // the Profile "Ride notifications" switch changes)
        val pushRepository = koinInject<PushRepository>()
        val rideUpdates by koinInject<AppPreferences>().rideNotifications.value.collectAsState()
        val pushToken by PushEvents.token.collectAsState()
        LaunchedEffect(user.id, pushToken, rideUpdates) {
            val token = pushToken
            if (token != null && user.id != null && currentUser.isLogin()) pushRepository.register(token, rideUpdates)
        }
        // A tapped notification opens its screen, once the app has finished starting (past the splash)
        LaunchedEffect(Unit) {
            PushEvents.taps.collect { tap ->
                snapshotFlow { navController.currentBackStackEntry?.destination }
                    .first { it != null && !it.hasRoute(AuthMediatorDestination::class) }
                if (currentUser.isLogin()) {
                    val ride = tap.rideId
                    if (tap.type == "trip_update" && ride != null) navController.navigate(TripScreenDestination(ride))
                    else if (tap.type == "commission") navController.navigate(com.tinride.ui.screens.driver.CommissionScreenDestination)
                    else navController.navigateToTab(HomeScreenDestination)
                }
                PushEvents.tapHandled()
            }
        }
        // Pushes while the app is open: a request takes the driver to Home (its card rings there); trip updates show
        // as a message instead of a notification
        LaunchedEffect(Unit) {
            PushEvents.received.collect { push ->
                if (push.type == "ride_request") {
                    if (navController.currentBackStackEntry?.destination?.hasRoute(HomeScreenDestination::class) != true) {
                        navController.navigateToTab(HomeScreenDestination)
                    }
                } else {
                    AppToast.showMessage(listOfNotNull(push.title, push.body).joinToString(". "))
                }
            }
        }
        val role = user.userRole

        // minBuild can be raised while the app is in the background
        LifecycleEventEffect(Lifecycle.Event.ON_START) {
            appScope.launch { appVersionRepository.check() }
        }

        val versionInfo by ForceUpdate.info.collectAsState()
        val requiredUpdate = versionInfo?.takeIf { it.updateRequired }
        if (requiredUpdate != null) {
            UpdateRequiredScreen(requiredUpdate)
            return@AppTheme
        }

        val sessionEnded by SessionEnd.ended.collectAsState()
        LaunchedEffect(sessionEnded) {
            if (!sessionEnded) return@LaunchedEffect
            if (currentUser.isLogin()) {
                authRepository.endSession()
                navController.navigate(LoginScreenDestination) {
                    popUpTo(navController.graph.id) { inclusive = true }
                }
                SessionEnd.handled()
            } else {
                // A request still in flight from before the sign-out: nothing left to end
                SessionEnd.discard()
            }
        }

        Box {
            Scaffold(
                bottomBar = {
                    if (currentRoute != null && TopLevelDestination.isTopLevel(currentRoute, role)) {
                        BottomBar(
                            tabs = TopLevelDestination.forRole(role),
                            isSelected = { it.matches(currentRoute) },
                            onSelect = { navController.navigateToTab(it.route) },
                        )
                    }
                },
                containerColor = White,
                // Screens handle their own system-bar insets (the designs measure from the screen edges); only the
                // bottom bar's height is padded here
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
            ) { innerPadding ->
                AppNavHost(navController, Modifier.padding(bottom = innerPadding.calculateBottomPadding()))
            }
            ToastHost()
        }
    }
}
