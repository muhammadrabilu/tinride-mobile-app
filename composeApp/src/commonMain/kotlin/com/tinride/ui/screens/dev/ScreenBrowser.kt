package com.tinride.ui.screens.dev

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.tinride.data.repositories.AuthRepository
import com.tinride.data.local.model.CurrentUser
import com.tinride.shared.data.local.model.UserRole
import com.tinride.shared.ui.component.AppChip
import com.tinride.shared.ui.component.ListRow
import com.tinride.shared.ui.component.PageHeader
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.White
import com.tinride.ui.screens.admin.AdminAikaScreenDestination
import com.tinride.ui.screens.admin.AdminAlertsScreenDestination
import com.tinride.ui.screens.admin.AdminDriversScreenDestination
import com.tinride.ui.screens.admin.AdminSupportScreenDestination
import com.tinride.ui.screens.auth.LoginScreenDestination
import com.tinride.ui.screens.auth.OtpScreenDestination
import com.tinride.ui.screens.auth.SignUpScreenDestination
import com.tinride.ui.screens.auth.WelcomeScreenDestination
import com.tinride.ui.screens.booking.BookScreenDestination
import com.tinride.ui.screens.booking.PlacesScreenDestination
import com.tinride.ui.screens.driver.CommissionScreenDestination
import com.tinride.ui.screens.driver.DriverIdScreenDestination
import com.tinride.ui.screens.driver.DriverKycScreenDestination
import com.tinride.ui.screens.driver.DriverProgressScreenDestination
import com.tinride.ui.screens.driver.DriverSignupScreenDestination
import com.tinride.ui.screens.driver.DriverToolsScreenDestination
import com.tinride.ui.screens.driver.DriverTripScreenDestination
import com.tinride.ui.screens.errand.AikaPickScreenDestination
import com.tinride.ui.screens.errand.ErrandScreenDestination
import com.tinride.ui.screens.errand.ErrandTrackScreenDestination
import com.tinride.ui.screens.home.HomeScreenDestination
import com.tinride.ui.screens.park.ParkSignupScreenDestination
import com.tinride.ui.screens.passenger.LanguageScreenDestination
import com.tinride.ui.screens.passenger.ScheduleScreenDestination
import com.tinride.ui.screens.passenger.SettingsScreenDestination
import com.tinride.ui.screens.placeholder.ActivityScreenDestination
import com.tinride.ui.screens.placeholder.ChatScreenDestination
import com.tinride.ui.screens.placeholder.DriverEarningsScreenDestination
import com.tinride.ui.screens.placeholder.DriverTripsScreenDestination
import com.tinride.ui.screens.placeholder.HelpScreenDestination
import com.tinride.ui.screens.placeholder.ParkDemandScreenDestination
import com.tinride.ui.screens.placeholder.ParkDeparturesScreenDestination
import com.tinride.ui.screens.placeholder.ParkRoutesScreenDestination
import com.tinride.ui.screens.profile.ParkAccountScreenDestination
import com.tinride.ui.screens.profile.ProfileScreenDestination
import com.tinride.ui.screens.support.ComplaintScreenDestination
import com.tinride.ui.screens.support.RideChatScreenDestination
import com.tinride.ui.screens.travel.ParkDetailScreenDestination
import com.tinride.ui.screens.travel.TicketScreenDestination
import com.tinride.ui.screens.travel.TravelScreenDestination
import com.tinride.ui.screens.trip.ScanDriverScreenDestination
import com.tinride.ui.screens.trip.TripScreenDestination
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject

/** Preview mode's screen menu (Constance.PREVIEW_MODE): opens any screen and switches role without a backend. */
@Serializable
object ScreenBrowserDestination

private const val SAMPLE_ID = "preview"

private val GROUPS: List<Pair<String, List<Pair<String, Any>>>> = listOf(
    "Sign in" to listOf(
        "01 Welcome" to WelcomeScreenDestination,
        "02 Passenger sign up" to SignUpScreenDestination,
        "03 Driver sign up" to DriverSignupScreenDestination,
        "04 Verify code" to OtpScreenDestination("+2348000000000", "PASSENGER"),
        "05 Login" to LoginScreenDestination,
        "11 Park sign up" to ParkSignupScreenDestination,
    ),
    "Passenger" to listOf(
        "Home" to HomeScreenDestination,
        "06 Language" to LanguageScreenDestination,
        "07 Travel" to TravelScreenDestination,
        "08 Park detail" to ParkDetailScreenDestination,
        "09 Ticket" to TicketScreenDestination,
        "18 Activity" to ActivityScreenDestination,
        "19 Places" to PlacesScreenDestination,
        "20 Book" to BookScreenDestination,
        "21 Settings" to SettingsScreenDestination,
        "22 Schedule" to ScheduleScreenDestination,
        "Live trip" to TripScreenDestination(SAMPLE_ID),
        "27 Scan driver ID" to ScanDriverScreenDestination(SAMPLE_ID),
        "28 Ride chat" to RideChatScreenDestination(SAMPLE_ID),
        "29 Profile" to ProfileScreenDestination,
        "Errand" to ErrandScreenDestination,
        "Pick an Aika" to AikaPickScreenDestination,
        "Errand tracking" to ErrandTrackScreenDestination(SAMPLE_ID),
        "31 Help" to HelpScreenDestination,
        "Complaint" to ComplaintScreenDestination(),
    ),
    "Driver" to listOf(
        "32 Verify identity (KYC)" to DriverKycScreenDestination,
        "Onboarding progress" to DriverProgressScreenDestination,
        "Driver tools" to DriverToolsScreenDestination,
        "36 Driver trip" to DriverTripScreenDestination,
        "37 Trips" to DriverTripsScreenDestination,
        "38 Tin Ride ID" to DriverIdScreenDestination,
        "39 Earnings" to DriverEarningsScreenDestination,
        "40 Commission" to CommissionScreenDestination,
        "Chat" to ChatScreenDestination,
        "Ride chat (driver side)" to RideChatScreenDestination(SAMPLE_ID, driverSide = true),
    ),
    "Motor park" to listOf(
        "13 Departures" to ParkDeparturesScreenDestination,
        "14 Demand" to ParkDemandScreenDestination,
        "15 Routes" to ParkRoutesScreenDestination,
        "Account" to ParkAccountScreenDestination,
    ),
    "Admin (phone)" to listOf(
        "41 Aika dispatch" to AdminAikaScreenDestination,
        "Drivers" to AdminDriversScreenDestination,
        "Alerts" to AdminAlertsScreenDestination,
        "Support" to AdminSupportScreenDestination,
    ),
)

/**
 * Lists every screen. Screens that need server data show their empty or error state, since there is no backend yet.
 * Picking a role signs in locally as that role and opens its Home with its bottom bar.
 */
@Composable
fun ScreenBrowserScreen(navController: NavController) {
    val currentUser = koinInject<CurrentUser>()
    val auth = koinInject<AuthRepository>()
    val user by currentUser.user.collectAsState()
    val signedIn = currentUser.isLogin()

    Column(Modifier.fillMaxSize().background(White).statusBarsPadding()) {
        PageHeader("Screens (preview)", onBack = { navController.popBackStack() })
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)) {
            Text("Sign in as", style = MaterialTheme.typography.titleSmall)
            Row(Modifier.padding(top = 8.dp, bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                UserRole.entries.forEach { role ->
                    AppChip(
                        text = role.name.lowercase().replaceFirstChar { it.uppercase() },
                        selected = signedIn && user.userRole == role,
                        onClick = {
                            auth.previewSignIn(role.name)
                            navController.navigate(HomeScreenDestination) { popUpTo(navController.graph.id) { inclusive = true } }
                        },
                    )
                }
            }
            GROUPS.forEach { (group, screens) ->
                Text(group.uppercase(), style = MaterialTheme.typography.labelSmall, color = Muted, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
                screens.forEach { (title, route) ->
                    ListRow(title, onClick = {
                        // Screens past sign in read the signed-in user; give them one if there isn't
                        if (!currentUser.isLogin() && group != "Sign in") auth.previewSignIn(user.userRole.name)
                        navController.navigate(route)
                    })
                }
            }
        }
    }
}
