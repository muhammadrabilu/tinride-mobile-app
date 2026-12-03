package com.tinride.ui.screens.auth

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import com.tinride.data.local.model.CurrentUser
import androidx.compose.foundation.background
import com.tinride.shared.ui.component.TinLogo
import com.tinride.shared.ui.theme.White
import com.tinride.ui.screens.home.HomeScreenDestination
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject

@Serializable
object AuthMediatorDestination

/** The start destination: sends a signed-in user Home and everyone else to Welcome (01), removing itself on the way. */
@Composable
fun AuthMediatorScreen(navController: NavController) {
    val currentUser = koinInject<CurrentUser>()
    LaunchedEffect(Unit) {
        val next: Any = if (currentUser.isLogin()) HomeScreenDestination else WelcomeScreenDestination
        navController.navigate(next) {
            popUpTo<AuthMediatorDestination> { inclusive = true }
        }
    }
    Box(Modifier.fillMaxSize().background(White), contentAlignment = Alignment.Center) {
        TinLogo()
    }
}
