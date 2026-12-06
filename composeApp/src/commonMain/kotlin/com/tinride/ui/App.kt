package com.tinride.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.tinride.core.util.Constance
import com.tinride.shared.ui.theme.Ink
import com.tinride.ui.screens.dev.ScreenBrowserDestination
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
            // Preview mode's local sign-in has no real token, so the server refusing it means nothing
            if (Constance.PREVIEW_MODE) {
                SessionEnd.discard()
                return@LaunchedEffect
            }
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
            if (Constance.PREVIEW_MODE && currentRoute?.hasRoute(ScreenBrowserDestination::class) == false) {
                Text(
                    "Screens",
                    style = MaterialTheme.typography.labelSmall,
                    color = White,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .safeDrawingPadding()
                        .clip(RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp))
                        .background(Ink.copy(alpha = 0.75f))
                        .clickable { navController.navigate(ScreenBrowserDestination) }
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                )
            }
        }
    }
}
