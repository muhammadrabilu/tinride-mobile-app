package com.tinride.ui.screens.trip

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.navigation.NavController
import com.tinride.core.util.naira
import com.tinride.data.repositories.ActivityRepository
import com.tinride.data.repositories.DriverWorkRepository
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.data.local.model.TripDetails
import com.tinride.shared.ui.component.AppButton
import com.tinride.shared.ui.component.AppCard
import com.tinride.shared.ui.component.ButtonStyle
import com.tinride.shared.ui.component.PageHeader
import com.tinride.shared.ui.component.designBottom
import com.tinride.shared.ui.component.ds
import com.tinride.shared.ui.theme.Danger
import com.tinride.shared.ui.theme.DangerBadgeFill
import com.tinride.shared.ui.theme.DangerBadgeText
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.Line
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.SuccessBadgeFill
import com.tinride.shared.ui.theme.SuccessBadgeText
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow
import com.tinride.ui.screens.component.MapPlaceholder
import com.tinride.ui.screens.component.MapScene
import com.tinride.ui.screens.component.TinMap
import com.tinride.ui.screens.component.routeContent
import com.tinride.ui.screens.support.ComplaintScreenDestination
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import org.koin.android.annotation.KoinViewModel
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Instant

/** A finished trip, opened from the passenger's Activity or the driver's Trips. [driverSide]: the driver's view. */
@Serializable
data class TripDetailsScreenDestination(val rideId: String, val driverSide: Boolean = false)

@KoinViewModel
class TripDetailsViewModel(private val activity: ActivityRepository, private val work: DriverWorkRepository) : ViewModel() {
    suspend fun load(rideId: String, driverSide: Boolean) = if (driverSide) work.tripDetails(rideId) else activity.tripDetails(rideId)
}

/**
 * Trip details (not in the designs; built from the design system): the route on the map, when, the vehicle and the
 * other person, the fare breakdown (with commission and what was kept for drivers), why it was cancelled, and help.
 */
@Composable
fun TripDetailsScreen(navController: NavController, rideId: String, driverSide: Boolean, viewModel: TripDetailsViewModel = koinViewModel()) {
    var state by remember { mutableStateOf<UIResponse<TripDetails>>(UIResponse.Loading(true)) }
    var attempt by remember { mutableStateOf(0) }
    LaunchedEffect(rideId, attempt) { state = viewModel.load(rideId, driverSide) }

    Column(Modifier.fillMaxSize().background(White).statusBarsPadding()) {
        PageHeader("Trip details", modifier = Modifier.padding(horizontal = 20.dp), onBack = { navController.popBackStack() })
        when (val s = state) {
            is UIResponse.Success -> s.data?.let { trip ->
                Details(trip, driverSide) { navController.navigate(ComplaintScreenDestination(topic = "Trip", rideId = rideId)) }
            }
            is UIResponse.Error -> Column(Modifier.padding(horizontal = 20.dp)) {
                Text(s.error, style = ds(13f, 600), color = Danger, modifier = Modifier.padding(top = 16.dp))
                AppButton("Try again", modifier = Modifier.padding(top = 16.dp).fillMaxWidth()) { attempt++ }
            }
            else -> Text("Loading…", style = ds(13f, 600), color = Muted, modifier = Modifier.padding(20.dp))
        }
    }
}

@Composable
private fun Details(t: TripDetails, driverSide: Boolean, onHelp: () -> Unit) {
    val done = t.status.uppercase() == "COMPLETED"
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        val mapShape = RoundedCornerShape(20.dp)
        Box(Modifier.fillMaxWidth().height(200.dp).clip(mapShape)) {
            TinMap(routeContent(t.pickup, t.dropoff, t.route), Modifier.fillMaxSize()) {
                MapPlaceholder(Modifier.fillMaxSize(), scene = MapScene.Approach)
            }
        }

        Row(Modifier.padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatusBadge(done)
            Text(dateTime(t.endedAt ?: t.requestedAt), style = ds(12f, 600), color = Muted)
        }

        AppCard(Modifier.padding(top = 14.dp).fillMaxWidth()) {
            Stop(Yellow, "Pickup", t.pickup?.name, t.pickup?.address)
            Box(Modifier.padding(start = 4.dp).size(2.dp, 14.dp).background(Line))
            Stop(Ink, "Drop-off", t.dropoff?.name, t.dropoff?.address)
        }

        AppCard(Modifier.padding(top = 12.dp).fillMaxWidth()) {
            InfoLine(if (driverSide) "Passenger" else "Driver", t.person ?: "—")
            if (!driverSide && t.vehicleDetails != null) InfoLine("Vehicle", t.vehicleDetails!!)
            InfoLine("Ride", listOfNotNull(t.vehicleType?.label, "Go & Come".takeIf { t.goAndCome }).joinToString(" · ").ifEmpty { "—" })
            t.distanceKm?.let { InfoLine("Distance", com.tinride.ui.screens.booking.km(it)) }
            t.durationMin?.let { InfoLine(if (done) "Time on the trip" else "Planned time", "$it min") }
            t.startedAt?.let { InfoLine("Started", timeOfDay(it)) }
        }

        if (done && (t.canRate || t.myRating != null)) {
            AppCard(Modifier.padding(top = 12.dp).fillMaxWidth()) {
                RateTripCard(t.id, driverSide, otherName = t.person, given = t.myRating, canRate = t.canRate)
            }
        }

        if (done) {
            AppCard(Modifier.padding(top = 12.dp).fillMaxWidth()) {
                InfoLine("Trip fare", naira(t.tripFare))
                if (t.waitingFee > 0) InfoLine("Waiting", naira(t.waitingFee))
                InfoLine(if (driverSide) "Fare collected (cash)" else "You paid (cash)", t.total?.let(::naira) ?: "—", bold = true)
                if (driverSide) {
                    t.commission?.let { InfoLine("Tin Ride commission", "−${naira(it)}") }
                    t.kept?.let { InfoLine("You kept", naira(it), bold = true) }
                }
            }
        } else {
            AppCard(Modifier.padding(top = 12.dp).fillMaxWidth()) {
                Text("No charge", style = ds(14f, 800))
                Text(t.cancelReason ?: "This trip was cancelled.", style = ds(12f, 600, lineHeight = 17f), color = Muted,
                    modifier = Modifier.padding(top = 4.dp))
            }
        }

        AppButton("Get help with this trip", style = ButtonStyle.Outline,
            modifier = Modifier.padding(top = 20.dp, bottom = designBottom(24.dp)).fillMaxWidth(), onClick = onHelp)
    }
}

@Composable
private fun StatusBadge(done: Boolean) {
    Box(
        Modifier.height(22.dp).clip(CircleShape).background(if (done) SuccessBadgeFill else DangerBadgeFill).padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) { Text(if (done) "Completed" else "Cancelled", style = ds(11f, 800), color = if (done) SuccessBadgeText else DangerBadgeText) }
}

@Composable
private fun Stop(dot: Color, label: String, name: String?, address: String?) {
    Row(verticalAlignment = Alignment.Top) {
        Box(Modifier.padding(top = 4.dp).size(10.dp).clip(CircleShape).background(dot))
        Column(Modifier.padding(start = 12.dp)) {
            Text(label.uppercase(), style = ds(10.5f, 800, 0.5f), color = Muted)
            Text(name ?: "—", style = ds(14f, 800))
            address?.takeIf { it.isNotBlank() && it != name }?.let { Text(it, style = ds(12f, 500), color = Muted) }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String, bold: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = ds(13f, if (bold) 800 else 600), color = if (bold) Ink else Muted)
        Text(value, style = ds(13f, 800), modifier = Modifier.padding(start = 16.dp))
    }
}

private fun dateTime(at: Long): String {
    val t = Instant.fromEpochMilliseconds(at).toLocalDateTime(TimeZone.currentSystemDefault())
    val month = t.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
    val day = t.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
    return "$day ${t.day} $month ${t.year} · ${timeOfDay(at)}"
}

private fun timeOfDay(at: Long): String {
    val t = Instant.fromEpochMilliseconds(at).toLocalDateTime(TimeZone.currentSystemDefault())
    val h = if (t.hour % 12 == 0) 12 else t.hour % 12
    return "$h:${t.minute.toString().padStart(2, '0')} ${if (t.hour < 12) "AM" else "PM"}"
}
