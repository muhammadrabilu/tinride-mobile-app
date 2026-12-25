package com.tinride.ui.screens.driver

import com.tinride.ui.screens.trip.RateTripCard
import com.tinride.shared.data.local.model.ratingText
import com.tinride.ui.screens.component.routeContent
import com.tinride.ui.screens.component.TinMap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.tinride.core.util.AppToast
import com.tinride.core.util.naira
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.data.local.model.DriverTrip
import com.tinride.shared.ui.component.AppButton
import com.tinride.shared.ui.component.at
import com.tinride.shared.ui.component.baselineAt
import com.tinride.shared.ui.component.designBottom
import com.tinride.shared.ui.component.ds
import com.tinride.shared.ui.icon.TinIcons
import com.tinride.shared.ui.theme.CardFill
import com.tinride.shared.ui.theme.Danger
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.Line
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.NavBar
import com.tinride.shared.ui.theme.NavButton
import com.tinride.shared.ui.theme.NavSubtext
import com.tinride.shared.ui.theme.SosRed
import com.tinride.shared.ui.theme.Success
import com.tinride.shared.ui.theme.UnavailableText
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow
import com.tinride.ui.screens.component.MapPlaceholder
import com.tinride.ui.screens.component.MapScene
import com.tinride.ui.screens.home.HomeScreenDestination
import com.tinride.ui.screens.support.RideChatScreenDestination
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel

@Serializable
object DriverTripScreenDestination

/**
 * Design 36 Driver trip: the map with the route, the next turn, SOS, directions and the pickup pin; then time and
 * distance, the fare, the passenger (call, chat), where to go, and the next step: I've arrived → Start trip (with
 * the passenger's PIN) → End trip. Not yet: live speed and the speed limit (they need GPS and road data).
 */
@Composable
fun DriverTripScreen(navController: NavController, viewModel: DriverWorkViewModel = koinViewModel()) {
    val state by viewModel.trip.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val trip = (state as? UIResponse.Success)?.data
    val uri = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var showTurn by rememberSaveable { mutableStateOf(true) }
    var askPin by remember { mutableStateOf(false) }
    var confirmCancel by remember { mutableStateOf(false) }
    var confirmSos by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { while (true) { viewModel.reportLocation(); viewModel.loadTrip(); delay(5_000) } }
    val step = { verb: String, pin: String? -> scope.launch { viewModel.step(trip!!.id, verb, pin)?.let { AppToast.showMessage(it, isError = true) } }; Unit }
    val home = { navController.navigate(HomeScreenDestination) { popUpTo<HomeScreenDestination> { inclusive = true } } }
    val target = if (trip?.status == "IN_TRIP") trip.dropoff else trip?.pickup
    val directions = { target?.let { uri.openUri("https://www.google.com/maps/dir/?api=1&destination=" + it.name.replace(" ", "+")) } }

    Box(Modifier.fillMaxSize().background(White)) {
        val inset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        // The driver's own position is the blue dot; the passenger's pickup and drop-off are the pins
        TinMap(routeContent(trip?.pickup, trip?.dropoff, trip?.route, showMyLocation = true), Modifier.fillMaxSize(), topInset = inset) {
            MapPlaceholder(Modifier.fillMaxSize(), MapScene.Drive, topInset = inset)
        }
        Box(Modifier.fillMaxSize().statusBarsPadding()) {
            trip?.instruction?.takeIf { showTurn && trip.status in setOf("TO_PICKUP", "IN_TRIP") }?.let { step ->
                Box(Modifier.padding(12.dp).fillMaxWidth().height(70.dp).shadow(12.dp, RoundedCornerShape(18.dp)).background(NavBar, RoundedCornerShape(18.dp))) {
                    Box(Modifier.at(14.dp, 12.dp).size(46.dp).clip(RoundedCornerShape(12.dp)).background(NavButton), contentAlignment = Alignment.Center) {
                        Icon(if (step.turn == "LEFT") TinIcons.Back else TinIcons.TurnRight, null, tint = White, modifier = Modifier.size(26.dp))
                    }
                    Text(if (step.distanceM >= 1000) "${oneDecimal(step.distanceM / 1000.0)} km" else "${step.distanceM} m", style = ds(24f, 800, -0.5f), color = White,
                        modifier = Modifier.baselineAt(x = 72.dp, baseline = 35.dp))
                    Text(step.text, style = ds(12f, 700), color = NavSubtext, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(end = 60.dp).baselineAt(x = 72.dp, baseline = 53.dp))
                    Box(
                        Modifier.align(Alignment.TopEnd).padding(top = 16.dp, end = 14.dp).size(38.dp).clip(RoundedCornerShape(14.dp)).background(NavButton)
                            .clickable { showTurn = false },
                        contentAlignment = Alignment.Center,
                    ) { Icon(TinIcons.Close, contentDescription = "Hide directions", tint = White, modifier = Modifier.size(18.dp)) }
                }
            }
            // SOS (design: 48, red with a white ring)
            Box(
                Modifier.at(12.dp, 100.dp).size(48.dp).shadow(8.dp, CircleShape).clip(CircleShape).background(SosRed).border(3.dp, White, CircleShape)
                    .clickable { confirmSos = true },
                contentAlignment = Alignment.Center,
            ) { Text("SOS", style = ds(12f, 800), color = White) }
            MapButton(TinIcons.Route, "Directions", Modifier.align(Alignment.TopEnd).padding(top = 100.dp, end = 12.dp)) { directions() }
            MapButton(TinIcons.Pin, "Open the pickup in Maps", Modifier.align(Alignment.TopEnd).padding(top = 156.dp, end = 12.dp)) {
                target?.let { uri.openUri("https://www.google.com/maps/search/?api=1&query=" + it.name.replace(" ", "+")) }
            }
        }
        // Sheet (design: white from y 559, r26)
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().shadow(20.dp, RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                .background(White, RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)).padding(horizontal = 18.dp),
        ) {
            when {
                trip != null -> Sheet(trip, busy, onCall = { trip.passenger.phone?.let { uri.openUri("tel:${it.filter(Char::isDigit)}") } },
                    onChat = { navController.navigate(RideChatScreenDestination(trip.id, driverSide = true)) },
                    onNext = {
                        when (trip.status) {
                            "TO_PICKUP" -> step("arrived", null)
                            "ARRIVED" -> askPin = true
                            "IN_TRIP" -> step("complete", null)
                            else -> home()
                        }
                    },
                    onCancel = { confirmCancel = true })
                state is UIResponse.Error -> Message((state as UIResponse.Error).error, home)
                state is UIResponse.Success -> Message("You have no trip right now. Go online on Home to get requests.", home)
                else -> Box(Modifier.height(200.dp))
            }
        }
    }

    if (askPin && trip != null) {
        var pin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { askPin = false }, containerColor = White,
            title = { Text("Ask ${trip.passenger.name.substringBefore(' ')} for the trip PIN", style = ds(16f, 800)) },
            text = {
                OutlinedTextField(pin, { pin = it.filter(Char::isDigit).take(4) }, singleLine = true, textStyle = ds(20f, 800),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), placeholder = { Text("4 digits", style = ds(16f, 600)) })
            },
            confirmButton = { TextButton(enabled = pin.length == 4, onClick = { askPin = false; step("start", pin) }) { Text("Start trip", style = ds(13f, 800), color = Ink) } },
            dismissButton = { TextButton(onClick = { askPin = false }) { Text("Not yet", style = ds(13f, 800), color = Ink) } },
        )
    }
    if (confirmCancel && trip != null) {
        AlertDialog(
            onDismissRequest = { confirmCancel = false }, containerColor = White,
            title = { Text("Cancel this ride?", style = ds(16f, 800)) },
            text = { Text("The passenger is told at once. Cancelling often lowers your rating.", style = ds(13f, 600), color = Muted) },
            confirmButton = { TextButton(onClick = { confirmCancel = false; step("cancel", null) }) { Text("Cancel ride", style = ds(13f, 800), color = Danger) } },
            dismissButton = { TextButton(onClick = { confirmCancel = false }) { Text("Keep the ride", style = ds(13f, 800), color = Ink) } },
        )
    }
    if (confirmSos) {
        AlertDialog(
            onDismissRequest = { confirmSos = false }, containerColor = White,
            title = { Text("Call for help?", style = ds(16f, 800)) },
            text = { Text("We'll alert Tin Ride with your trip and location, then call 112.", style = ds(13f, 600), color = Muted) },
            confirmButton = {
                TextButton(onClick = {
                    confirmSos = false
                    trip?.let { step("sos", null) }
                    uri.openUri("tel:112")
                }) { Text("Call 112", style = ds(13f, 800), color = Danger) }
            },
            dismissButton = { TextButton(onClick = { confirmSos = false }) { Text("Close", style = ds(13f, 800), color = Ink) } },
        )
    }
}

@Composable
private fun MapButton(icon: ImageVector, description: String, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.size(46.dp).shadow(8.dp, CircleShape).clip(CircleShape).background(White).border(1.dp, Line, CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = description, tint = Ink, modifier = Modifier.size(20.dp)) }
}

/** Positions follow the design minus the sheet's top (559). */
@Composable
private fun Sheet(trip: DriverTrip, busy: Boolean, onCall: () -> Unit, onChat: () -> Unit, onNext: () -> Unit, onCancel: () -> Unit) {
    val toDropoff = trip.status == "IN_TRIP"
    val done = trip.status == "COMPLETED" || trip.status == "CANCELLED"
    Box(Modifier.fillMaxWidth().height(176.dp)) {
        val (big, small) = when (trip.status) {
            "ARRIVED" -> "Waiting" to "for ${trip.passenger.name.substringBefore(' ')} at the pickup"
            "COMPLETED" -> "Trip done" to "Collect the fare in cash"
            "CANCELLED" -> "Cancelled" to "This ride was cancelled"
            else -> (trip.etaMin?.let { "$it min" } ?: "—") to (trip.distanceKm?.let { "${oneDecimal(it)} km to ${if (toDropoff) "drop-off" else "pickup"}" } ?: "")
        }
        Text(big, style = ds(26f, 800, -0.8f), modifier = Modifier.baselineAt(baseline = 37.dp))
        Text(small, style = ds(11f, 800), color = Muted, modifier = Modifier.baselineAt(baseline = 54.dp))
        Text(naira(trip.fare), style = ds(20f, 800), modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = 36.dp))
        Text("Cash", style = ds(11f, 800), color = Muted, modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = 52.dp))
        Box(Modifier.at(y = 69.dp).size(48.dp).clip(CircleShape).background(Ink), contentAlignment = Alignment.Center) {
            Text(trip.passenger.name.split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }, style = ds(14f, 800), color = Yellow)
        }
        Text(trip.passenger.name, style = ds(16f, 800), modifier = Modifier.padding(end = 110.dp).baselineAt(x = 58.dp, baseline = 92.dp))
        Row(Modifier.at(x = 58.dp, y = 97.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(TinIcons.Star, null, tint = Yellow, modifier = Modifier.size(11.dp))
            Text(listOfNotNull(trip.passenger.rating?.let(::ratingText), trip.passenger.trips?.let { "$it trips" }).joinToString(" · "), style = ds(11f, 400), color = Muted,
                modifier = Modifier.padding(start = 4.dp))
        }
        if (!done) {
            Row(Modifier.align(Alignment.TopEnd).padding(top = 70.dp)) {
                RoundButton(TinIcons.PhoneBold, "Call", onCall)
                Box(Modifier.size(10.dp))
                RoundButton(TinIcons.Chat, "Chat", onChat)
            }
        }
        Row(
            Modifier.at(y = 129.dp).fillMaxWidth().height(35.dp).clip(RoundedCornerShape(14.dp)).background(CardFill).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(10.dp).clip(if (toDropoff) RoundedCornerShape(3.dp) else CircleShape).background(if (toDropoff) Ink else Success))
            Text((if (toDropoff) trip.dropoff else trip.pickup)?.name.orEmpty(), style = ds(12f, 800), maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 10.dp))
        }
    }
    if (trip.status == "COMPLETED") {
        RateTripCard(trip.id, driverSide = true, otherName = trip.passenger.name, given = trip.myRating, canRate = trip.canRate,
            modifier = Modifier.padding(bottom = 14.dp))
    }
    AppButton(
        when (trip.status) {
            "TO_PICKUP" -> "I’ve arrived at pickup"
            "ARRIVED" -> "Start trip"
            "IN_TRIP" -> "End trip · collect ${naira(trip.fare)}"
            else -> "Back to Home"
        },
        height = 58.dp, textStyle = ds(16f, 800), loading = busy, onClick = onNext,
    )
    if (!done && trip.status != "IN_TRIP") {
        Text("Cancel ride", style = ds(12f, 800), color = UnavailableText, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().clickable(onClick = onCancel).paddingFromBaseline(top = 26.dp, bottom = designBottom(21.dp)))
    } else {
        Box(Modifier.height(designBottom(24.dp)))
    }
}

@Composable
private fun RoundButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(Modifier.size(46.dp).clip(CircleShape).background(Ink).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = description, tint = Yellow, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun Message(text: String, home: () -> Unit) {
    Text(text, style = ds(13f, 600), color = Muted, modifier = Modifier.paddingFromBaseline(top = 36.dp, bottom = 16.dp))
    AppButton("Back to Home", height = 58.dp, textStyle = ds(16f, 800), modifier = Modifier.padding(bottom = designBottom(24.dp)).fillMaxWidth(), onClick = home)
}

/** The driver's Chat tab: the current trip's chat with the passenger, or a note when there's no trip. */
@Composable
fun DriverChatTab(navController: NavController, viewModel: DriverWorkViewModel = koinViewModel()) {
    val state by viewModel.trip.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.loadTrip() }
    val trip = (state as? UIResponse.Success)?.data?.takeIf { it.status != "COMPLETED" && it.status != "CANCELLED" }
    when {
        trip != null -> com.tinride.ui.screens.support.RideChatScreen(navController, trip.id, driverSide = true)
        state is UIResponse.Loading && (state as UIResponse.Loading).isLoading -> Box(Modifier.fillMaxSize().background(White))
        else -> Column(Modifier.fillMaxSize().background(White).statusBarsPadding().padding(horizontal = 20.dp)) {
            Text("Chat", style = ds(22f, 800, -0.5f), modifier = Modifier.paddingFromBaseline(top = 48.dp))
            Text("Chat opens when you accept a ride. You and the passenger can message until the trip ends.",
                style = ds(13f, 600, lineHeight = 18f), color = Muted, modifier = Modifier.paddingFromBaseline(top = 32.dp))
        }
    }
}
