package com.tinride.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.tinride.data.local.model.CurrentUser
import com.tinride.shared.data.local.model.UserRole
import com.tinride.shared.ui.component.AppCard
import com.tinride.shared.ui.component.ScreenPadding
import com.tinride.shared.ui.component.TinLogo
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.White
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject

@Serializable
object HomeScreenDestination

/**
 * The Home tab for every role: the server's role at login picks the passenger (spec 17), driver (35) or motor-park
 * (12) home. Admins get the dispatch overview (their phone bar is design 41).
 */
@Composable
fun HomeScreen(navController: NavController) {
    val user by koinInject<CurrentUser>().user.collectAsState()
    when (user.userRole) {
        UserRole.PASSENGER -> PassengerHome(navController, user)
        UserRole.DRIVER -> DriverHome(navController, user)
        UserRole.PARK -> ParkHome(navController, user)
        UserRole.ADMIN -> com.tinride.ui.screens.admin.AdminOverviewScreen(navController)
    }
}
