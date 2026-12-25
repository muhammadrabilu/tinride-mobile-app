package com.tinride.ui

import androidx.compose.runtime.Composable
import com.tinride.shared.ui.icon.TinArt
import com.tinride.shared.ui.icon.TinIcons
import com.tinride.shared.ui.icon.HomeSolid
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.tinride.shared.data.local.model.UserRole
import com.tinride.ui.screens.auth.AuthMediatorDestination
import com.tinride.ui.screens.auth.AuthMediatorScreen
import com.tinride.ui.screens.auth.LoginScreen
import com.tinride.ui.screens.auth.LoginScreenDestination
import com.tinride.ui.screens.auth.OtpScreen
import com.tinride.ui.screens.auth.OtpScreenDestination
import com.tinride.ui.screens.auth.WelcomeScreen
import com.tinride.ui.screens.auth.WelcomeScreenDestination
import com.tinride.ui.screens.booking.BookScreen
import com.tinride.ui.screens.booking.BookScreenDestination
import com.tinride.ui.screens.booking.PlacesScreen
import com.tinride.ui.screens.booking.PlacesScreenDestination
import com.tinride.ui.screens.home.HomeScreen
import com.tinride.ui.screens.admin.AdminAikaScreen
import com.tinride.ui.screens.admin.AdminAikaScreenDestination
import com.tinride.ui.screens.admin.AdminAlertsScreenDestination
import com.tinride.ui.screens.admin.AdminDesktopOnlyScreen
import com.tinride.ui.screens.admin.AdminDriversScreenDestination
import com.tinride.ui.screens.admin.AdminSupportScreenDestination
import com.tinride.ui.screens.auth.SignUpScreen
import com.tinride.ui.screens.auth.SignUpScreenDestination
import com.tinride.ui.screens.park.ParkDeparturesScreen
import com.tinride.ui.screens.park.ParkDemandScreen
import com.tinride.ui.screens.park.ParkRoutesScreen
import com.tinride.ui.screens.park.ParkSignupScreen
import com.tinride.ui.screens.park.ParkSignupScreenDestination
import com.tinride.ui.screens.driver.DriverSignupScreen
import com.tinride.ui.screens.driver.DriverSignupScreenDestination
import com.tinride.ui.screens.driver.DriverProgressScreen
import com.tinride.ui.screens.driver.DriverProgressScreenDestination
import com.tinride.ui.screens.driver.CommissionScreen
import com.tinride.ui.screens.driver.CommissionScreenDestination
import com.tinride.ui.screens.driver.DriverChatTab
import com.tinride.ui.screens.driver.DriverEarningsScreen
import com.tinride.ui.screens.driver.DriverIdScreen
import com.tinride.ui.screens.driver.DriverIdScreenDestination
import com.tinride.ui.screens.driver.DriverToolsScreen
import com.tinride.ui.screens.driver.DriverToolsScreenDestination
import com.tinride.ui.screens.driver.DriverTripScreen
import com.tinride.ui.screens.driver.DriverTripScreenDestination
import com.tinride.ui.screens.driver.DriverTripsScreen
import com.tinride.ui.screens.support.ComplaintScreen
import com.tinride.ui.screens.support.ComplaintScreenDestination
import com.tinride.ui.screens.support.HelpScreen
import com.tinride.ui.screens.support.RideChatScreen
import com.tinride.ui.screens.support.RideChatScreenDestination
import com.tinride.ui.screens.errand.AikaPickScreen
import com.tinride.ui.screens.errand.AikaPickScreenDestination
import com.tinride.ui.screens.errand.ErrandScreen
import com.tinride.ui.screens.errand.ErrandScreenDestination
import com.tinride.ui.screens.errand.ErrandTrackScreen
import com.tinride.ui.screens.errand.ErrandTrackScreenDestination
import com.tinride.ui.screens.passenger.ActivityScreen
import com.tinride.ui.screens.passenger.LanguageScreen
import com.tinride.ui.screens.passenger.LanguageScreenDestination
import com.tinride.ui.screens.passenger.ScheduleScreen
import com.tinride.ui.screens.passenger.ScheduleScreenDestination
import com.tinride.ui.screens.passenger.SettingsScreen
import com.tinride.ui.screens.passenger.SettingsScreenDestination
import com.tinride.ui.screens.home.HomeScreenDestination
import com.tinride.ui.screens.placeholder.ActivityScreenDestination
import com.tinride.ui.screens.placeholder.ChatScreenDestination
import com.tinride.ui.screens.placeholder.ComingSoonScreen
import com.tinride.ui.screens.placeholder.DriverEarningsScreenDestination
import com.tinride.ui.screens.placeholder.DriverTripsScreenDestination
import com.tinride.ui.screens.placeholder.HelpScreenDestination
import com.tinride.ui.screens.placeholder.ParkDemandScreenDestination
import com.tinride.ui.screens.placeholder.ParkDeparturesScreenDestination
import com.tinride.ui.screens.placeholder.ParkRoutesScreenDestination
import com.tinride.ui.screens.travel.TravelScreenDestination
import com.tinride.ui.screens.travel.TravelSearchScreenDestination
import com.tinride.ui.screens.travel.TravelScreen
import com.tinride.ui.screens.travel.TravelSearchScreen
import com.tinride.ui.screens.travel.ParkDetailScreen
import com.tinride.ui.screens.travel.ParkDetailScreenDestination
import com.tinride.ui.screens.travel.TicketScreen
import com.tinride.ui.screens.travel.TicketScreenDestination
import com.tinride.ui.screens.profile.ParkAccountScreen
import com.tinride.ui.screens.profile.ParkAccountScreenDestination
import com.tinride.ui.screens.profile.ProfileScreen
import com.tinride.ui.screens.profile.ProfileScreenDestination
import com.tinride.ui.screens.trip.ScanDriverScreen
import com.tinride.ui.screens.trip.ScanDriverScreenDestination
import com.tinride.ui.screens.trip.TripScreen
import com.tinride.ui.screens.trip.TripScreenDestination
import kotlin.reflect.KClass

/**
 * Bottom-bar tabs. Each role has its own bar (spec page 2 and the role screens): see [forRole]. A new tab: add an
 * object here, put it in the role's list, and register its screen in [AppNavHost]. [raised] is the passenger bar's
 * round yellow Travel button in the middle. Routes are @Serializable objects next to their screens.
 */
sealed class TopLevelDestination(
    val route: Any,
    val routeClass: KClass<*>,
    val icon: ImageVector,
    val text: String,
    val raised: Boolean = false,
    /** The open tab's icon when the design fills it (passenger and driver bars); the park bar keeps outlines. */
    val selectedIcon: ImageVector = icon,
    /** Screens opened inside this tab that keep the bar with this tab selected (Travel: search after My bookings). */
    val inner: List<KClass<*>> = emptyList(),
) {
    fun matches(destination: NavDestination) = destination.hasRoute(routeClass) || inner.any { destination.hasRoute(it) }

    data object Home : TopLevelDestination(HomeScreenDestination, HomeScreenDestination::class, TinIcons.HomeNav, "Home", selectedIcon = TinIcons.HomeFilled)
    data object Profile : TopLevelDestination(ProfileScreenDestination, ProfileScreenDestination::class, TinIcons.UserNav, "Profile", selectedIcon = TinIcons.UserFilled)
    data object Help : TopLevelDestination(HelpScreenDestination, HelpScreenDestination::class, TinIcons.HelpNav, "Help")

    // Passenger
    data object Activity : TopLevelDestination(ActivityScreenDestination, ActivityScreenDestination::class, TinIcons.ReceiptNav, "Activity", selectedIcon = TinIcons.Receipt)
    data object Travel : TopLevelDestination(TravelScreenDestination, TravelScreenDestination::class, TinArt.TravelBus, "Travel", raised = true, inner = listOf(TravelSearchScreenDestination::class))

    // Driver
    data object Trips : TopLevelDestination(DriverTripsScreenDestination, DriverTripsScreenDestination::class, TinIcons.ReceiptNav, "Trips")
    data object Earnings : TopLevelDestination(DriverEarningsScreenDestination, DriverEarningsScreenDestination::class, TinIcons.Card, "Earnings")
    data object Chat : TopLevelDestination(ChatScreenDestination, ChatScreenDestination::class, TinIcons.ChatNav, "Chat")

    // Motor park (design 12: outline icons, the open tab yellow)
    data object ParkHome : TopLevelDestination(HomeScreenDestination, HomeScreenDestination::class, TinIcons.Home, "Home", selectedIcon = TinIcons.HomeSolid)
    data object Departures : TopLevelDestination(ParkDeparturesScreenDestination, ParkDeparturesScreenDestination::class, TinIcons.Bus, "Departures")
    data object Demand : TopLevelDestination(ParkDemandScreenDestination, ParkDemandScreenDestination::class, TinIcons.Chart, "Demand")
    data object Routes : TopLevelDestination(ParkRoutesScreenDestination, ParkRoutesScreenDestination::class, TinIcons.Route, "Routes")
    // Admin on the phone (design 41's bar)
    data object AdminHome : TopLevelDestination(HomeScreenDestination, HomeScreenDestination::class, TinIcons.Chart, "Overview")
    data object AdminAika : TopLevelDestination(AdminAikaScreenDestination, AdminAikaScreenDestination::class, TinIcons.Bolt, "Aika")
    data object AdminDrivers : TopLevelDestination(AdminDriversScreenDestination, AdminDriversScreenDestination::class, TinIcons.Users, "Drivers")
    data object AdminAlerts : TopLevelDestination(AdminAlertsScreenDestination, AdminAlertsScreenDestination::class, TinIcons.Bell, "Alerts")
    data object AdminSupport : TopLevelDestination(AdminSupportScreenDestination, AdminSupportScreenDestination::class, TinIcons.ChatNav, "Support")

    data object Account : TopLevelDestination(ParkAccountScreenDestination, ParkAccountScreenDestination::class, TinIcons.User, "Account")

    companion object {
        fun forRole(role: UserRole): List<TopLevelDestination> = when (role) {
            UserRole.PASSENGER -> listOf(Home, Activity, Travel, Help, Profile)
            UserRole.DRIVER -> listOf(Home, Trips, Earnings, Chat, Help)
            UserRole.PARK -> listOf(ParkHome, Departures, Demand, Routes, Account)
            // Admins: Aika dispatch on the phone (design 41); the rest of admin is in the desktop app
            UserRole.ADMIN -> listOf(AdminHome, AdminAika, AdminDrivers, AdminAlerts, AdminSupport)
        }

        fun isTopLevel(destination: NavDestination, role: UserRole) = forRole(role).any { it.matches(destination) }
    }
}

/**
 * Opens a bottom-bar tab, keeping at most one copy of each: everything above Home is cleared first, so Back from any
 * tab goes Home and Back from Home leaves the app. Pops to Home rather than the graph's start destination
 * (AuthMediator), which removes itself on the way to Home.
 */
fun NavController.navigateToTab(route: Any) {
    navigate(route) {
        popUpTo<HomeScreenDestination> {
            // Each tab comes back where it was left (scroll position, open sub-screens)
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun AppNavHost(navController: NavHostController, modifier: Modifier = Modifier) {
    NavHost(navController = navController, startDestination = AuthMediatorDestination, modifier = modifier) {
        composable<AuthMediatorDestination> { AuthMediatorScreen(navController) }
        composable<WelcomeScreenDestination> { WelcomeScreen(navController) }
        composable<LoginScreenDestination> { LoginScreen(navController) }
        composable<OtpScreenDestination> {
            val route: OtpScreenDestination = it.toRoute()
            OtpScreen(navController, phoneNumber = route.phoneNumber, sentBy = route.sentBy)
        }
        composable<HomeScreenDestination> { HomeScreen(navController) }
        composable<ProfileScreenDestination> { ProfileScreen(navController) }
        composable<ParkAccountScreenDestination> { ParkAccountScreen(navController) }

        composable<LanguageScreenDestination> { LanguageScreen(navController) }

        // Aika errands: form → choose your Aika → tracking
        composable<ErrandScreenDestination> { ErrandScreen(navController) }
        composable<AikaPickScreenDestination> { AikaPickScreen(navController) }
        composable<ErrandTrackScreenDestination> { ErrandTrackScreen(navController, it.toRoute<ErrandTrackScreenDestination>().id) }
        composable<SettingsScreenDestination> { SettingsScreen(navController) }
        composable<ScheduleScreenDestination> { ScheduleScreen(navController) }

        // Passenger booking: Places → Book → Live Trip ⇄ Scan driver ID
        composable<PlacesScreenDestination> { PlacesScreen(navController) }
        composable<BookScreenDestination> { BookScreen(navController) }
        composable<com.tinride.ui.screens.trip.TripDetailsScreenDestination> {
            val route: com.tinride.ui.screens.trip.TripDetailsScreenDestination = it.toRoute()
            com.tinride.ui.screens.trip.TripDetailsScreen(navController, route.rideId, route.driverSide)
        }
        composable<TripScreenDestination> {
            val route: TripScreenDestination = it.toRoute()
            TripScreen(navController, route.rideId)
        }
        composable<ScanDriverScreenDestination> {
            val route: ScanDriverScreenDestination = it.toRoute()
            ScanDriverScreen(navController, route.rideId)
        }

        // Tabs still to build (spec screen numbers)
        composable<ActivityScreenDestination> { ActivityScreen(navController) }
        composable<TravelScreenDestination> { TravelScreen(navController) }
        composable<TravelSearchScreenDestination> { TravelSearchScreen(navController) }
        composable<ParkDetailScreenDestination> { ParkDetailScreen(navController) }
        composable<TicketScreenDestination> { TicketScreen(navController) }
        composable<HelpScreenDestination> { HelpScreen(navController) }
        composable<com.tinride.ui.screens.profile.DeleteAccountScreenDestination> { com.tinride.ui.screens.profile.DeleteAccountScreen(navController) }
        composable<RideChatScreenDestination> { it.toRoute<RideChatScreenDestination>().let { r -> RideChatScreen(navController, r.rideId, r.driverSide) } }
        composable<ComplaintScreenDestination> { it.toRoute<ComplaintScreenDestination>().let { r -> ComplaintScreen(navController, r.topic, r.rideId) } }
        composable<DriverTripsScreenDestination> { DriverTripsScreen(navController) }
        composable<DriverEarningsScreenDestination> { DriverEarningsScreen(navController) }
        composable<CommissionScreenDestination> { CommissionScreen(navController) }
        composable<DriverIdScreenDestination> { DriverIdScreen(navController) }
        composable<DriverToolsScreenDestination> { DriverToolsScreen(navController) }
        composable<DriverTripScreenDestination> { DriverTripScreen(navController) }
        composable<DriverSignupScreenDestination> { DriverSignupScreen(navController) }
        composable<ParkSignupScreenDestination> { ParkSignupScreen(navController) }
        composable<SignUpScreenDestination> { SignUpScreen(navController) }
        composable<AdminAikaScreenDestination> { AdminAikaScreen(navController) }
        composable<AdminDriversScreenDestination> { AdminDesktopOnlyScreen("Drivers", "Approve drivers, check documents and IDs") }
        composable<AdminAlertsScreenDestination> { AdminDesktopOnlyScreen("Alerts", "SOS, flagged commission and reports") }
        composable<AdminSupportScreenDestination> { AdminDesktopOnlyScreen("Support", "Complaints and chats with Tin HQ") }
        composable<DriverProgressScreenDestination> { DriverProgressScreen(navController) }
        composable<ChatScreenDestination> { DriverChatTab(navController) }
        composable<ParkDeparturesScreenDestination> { ParkDeparturesScreen(navController) }
        composable<ParkDemandScreenDestination> { ParkDemandScreen(navController) }
        composable<ParkRoutesScreenDestination> { ParkRoutesScreen(navController) }
    }
}
