package com.tinride.ui.screens.placeholder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tinride.shared.ui.component.AppCard
import com.tinride.shared.ui.component.Badge
import com.tinride.shared.ui.component.BadgeKind
import com.tinride.shared.ui.component.PageHeader
import com.tinride.shared.ui.component.ScreenPadding
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.White
import androidx.compose.foundation.background
import kotlinx.serialization.Serializable

// Bottom-bar tabs whose screens aren't built yet. Each keeps its own route so the bar can tell them apart; when a
// screen is built, move its destination next to the real screen and point AppNavigation at it.
// Numbers are the screen numbers in docs/details/Tin-Ride-Design-Spec.pdf.

@Serializable object ActivityScreenDestination // 18 Activity (passenger)
@Serializable object HelpScreenDestination // 31 Support (everyone)
@Serializable object DriverTripsScreenDestination // 37 DriverTrips
@Serializable object DriverEarningsScreenDestination // 39 DriverEarnings
@Serializable object ChatScreenDestination // 28 Chat (driver tab)
@Serializable object ParkDeparturesScreenDestination // 13 ParkDepartures
@Serializable object ParkDemandScreenDestination // 14 ParkDemand
@Serializable object ParkRoutesScreenDestination // 15 ParkRoutes

/** Stands in for a tab that isn't built yet, naming the spec screen it will become. */
@Composable
fun ComingSoonScreen(title: String, specScreen: String) {
    Column(Modifier.fillMaxSize().background(White)) {
        PageHeader(title)
        AppCard(Modifier.fillMaxWidth().padding(horizontal = ScreenPadding)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Badge("Coming soon", BadgeKind.Warning)
                Text("$title is on its way", style = MaterialTheme.typography.titleLarge)
                Text("This tab will follow spec screen $specScreen.", style = MaterialTheme.typography.bodySmall, color = Muted)
            }
        }
    }
}
