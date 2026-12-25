package com.tinride.ui.screens.trip

import com.tinride.ui.screens.component.routeContent
import com.tinride.ui.screens.component.TinMap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.tinride.shared.ui.icon.TinIcons
import com.tinride.ui.screens.support.RideChatScreenDestination
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import com.tinride.shared.ui.component.MapBackButton
import com.tinride.shared.ui.theme.MutedStrong
import com.tinride.ui.screens.component.MapScene
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.tinride.core.util.AppToast
import com.tinride.core.util.naira
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.data.local.model.Ride
import com.tinride.shared.data.local.model.RideDriver
import com.tinride.shared.data.local.model.RideStatus
import com.tinride.shared.ui.component.AppButton
import com.tinride.shared.ui.component.AppCard
import com.tinride.shared.ui.component.BackButton
import com.tinride.shared.ui.component.Badge
import com.tinride.shared.ui.component.BadgeKind
import com.tinride.shared.ui.component.ButtonStyle
import com.tinride.shared.ui.component.InitialsAvatar
import com.tinride.shared.ui.component.ScreenPadding
import com.tinride.shared.ui.theme.CardFill
import com.tinride.shared.ui.theme.Danger
import com.tinride.shared.ui.theme.DisabledFill
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.Line
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.Success
import com.tinride.shared.ui.theme.WarningBadgeFill
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow
import com.tinride.ui.screens.booking.RouteMarkers
import com.tinride.ui.screens.component.MapPlaceholder
import com.tinride.ui.screens.home.HomeScreenDestination
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

@Serializable
data class TripScreenDestination(val rideId: String)

/** How often the trip is fetched while it's going. Realtime updates (STOMP) will replace this. */
private const val POLL_MS = 5_000L

/**
 * Spec 26 Live Trip: status over the map, then the driver, car, plate and trip PIN, Chat / Call / Share, the
 * waiting timer once the driver arrives, the fare so far, "Driver arrived · Scan ID card" and Cancel.
 * Also covers the states around it: finding a driver, on the way, completed, cancelled.
 *
 * Back goes Home; the ride carries on and Home offers it again.
 */
@Composable
fun TripScreen(navController: NavController, rideId: String, viewModel: TripViewModel = koinViewModel()) {
    val state by viewModel.ride.collectAsStateWithLifecycle()
    val cancel by viewModel.cancel.collectAsStateWithLifecycle()
    val retryQuote by viewModel.retryQuote.collectAsStateWithLifecycle()
    val retry by viewModel.retry.collectAsStateWithLifecycle()
    var confirmCancel by remember { mutableStateOf(false) }
    val ride = (state as? UIResponse.Success)?.data?.takeIf { it.id == rideId }
    // No driver could take it: get today's price for the same trip, for Try again
    val noDriver = ride?.rideStatus == RideStatus.CANCELLED && ride.noDriverFound
    LaunchedEffect(noDriver) { if (noDriver && ride != null) viewModel.quoteAgain(ride) }
    LaunchedEffect(retry) {
        when (val r = retry) {
            is UIResponse.Success -> {
                viewModel.resetRetry()
                // The new ride replaces this one, so Back still goes Home
                r.data?.let { booked -> navController.navigate(TripScreenDestination(booked.id)) { popUpTo<TripScreenDestination> { inclusive = true } } }
            }
            is UIResponse.Error -> {
                AppToast.showMessage(r.error, isError = true)
                viewModel.resetRetry()
            }
            else -> Unit
        }
    }
    val goHome = {
        if (!navController.popBackStack(HomeScreenDestination, inclusive = false)) navController.navigate(HomeScreenDestination)
    }

    // Keep the ride fresh while it's going; stop once it has finished
    LaunchedEffect(rideId) {
        while (true) {
            viewModel.refresh(rideId)
            val status = (viewModel.ride.value as? UIResponse.Success)?.data?.rideStatus
            if (status != null && !status.isActive && status != RideStatus.UNKNOWN) break
            delay(POLL_MS)
        }
    }
    LaunchedEffect(cancel) {
        if (cancel is UIResponse.Success) {
            viewModel.resetCancel()
            AppToast.showMessage("Your ride was cancelled.")
        } else if (cancel is UIResponse.Error) {
            AppToast.showMessage((cancel as UIResponse.Error).error, isError = true)
            viewModel.resetCancel()
        }
    }

    when {
        ride != null -> TripContent(
            ride = ride,
            cancelling = (cancel as? UIResponse.Loading)?.isLoading == true,
            onBack = goHome,
            onScan = { navController.navigate(ScanDriverScreenDestination(rideId)) },
            onChat = { navController.navigate(RideChatScreenDestination(rideId)) },
            onCancel = { confirmCancel = true },
            onDone = goHome,
            retryQuote = retryQuote.takeIf { noDriver },
            retrying = (retry as? UIResponse.Loading)?.isLoading == true,
            onRetry = { fare -> viewModel.tryAgain(ride, fare) },
            onRequote = { viewModel.quoteAgain(ride) },
        )
        // The poll loop keeps trying in the background
        state is UIResponse.Error -> TripProblem((state as UIResponse.Error).error, onBack = goHome)
        else -> TripLoading(onBack = goHome)
    }

    if (confirmCancel) {
        AlertDialog(
            onDismissRequest = { confirmCancel = false },
            containerColor = White,
            title = { Text("Cancel this ride?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "Your driver may already be on the way. Cancel only if you no longer need the ride.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmCancel = false
                    viewModel.cancel(rideId)
                }) { Text("Cancel ride", color = Danger, style = MaterialTheme.typography.labelLarge) }
            },
            dismissButton = {
                TextButton(onClick = { confirmCancel = false }) { Text("Keep ride", color = Ink, style = MaterialTheme.typography.labelLarge) }
            },
        )
    }
}

/** Live Trip's layout from a [Ride], so it can be shown without a server. Measurements from design 26 Trip. */
@Composable
fun TripContent(
    ride: Ride,
    cancelling: Boolean,
    onBack: () -> Unit,
    onScan: () -> Unit,
    onChat: () -> Unit = {},
    onCancel: () -> Unit,
    onDone: () -> Unit,
    /** Set when no driver could take the ride: today's price for booking the same trip again. */
    retryQuote: UIResponse<Long>? = null,
    retrying: Boolean = false,
    onRetry: (Long) -> Unit = {},
    onRequote: () -> Unit = {},
) {
    val status = ride.rideStatus
    val uriHandler = LocalUriHandler.current
    val sheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

    Box(Modifier.fillMaxSize().background(White)) {
        TinMap(routeContent(ride?.pickup, ride?.dropoff, ride?.route, car = ride?.driverLocation, showMyLocation = true),
            Modifier.fillMaxWidth().statusBarsPadding().height(400.dp)) {
            MapPlaceholder(Modifier.fillMaxWidth().statusBarsPadding().height(400.dp), scene = MapScene.Approach)
        }
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(start = 24.dp, end = 24.dp, top = 28.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MapBackButton(onBack)
            Box(Modifier.weight(1f))
            StatusPill(ride)
        }

        // The sheet: starts 322 down, r28, soft shadow upwards; everything below the map scrolls in it
        Column(
            Modifier
                .statusBarsPadding()
                .padding(top = 322.dp)
                .fillMaxSize()
                .shadow(30.dp, sheet, ambientColor = Ink.copy(alpha = 0.12f), spotColor = Ink.copy(alpha = 0.12f))
                .clip(sheet)
                .background(White)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = ScreenPadding, end = ScreenPadding, top = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (status) {
                RideStatus.SEARCHING -> Searching(ride)
                RideStatus.COMPLETED -> Completed(ride)
                RideStatus.CANCELLED -> Cancelled(ride)
                else -> {
                    ride.driver?.let { DriverHeader(it) }
                    VehicleAndPin(ride)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ActionTile("Chat", TinIcons.Chat, primary = true, Modifier.weight(1f)) {
                            onChat()
                        }
                        ActionTile("Call", TinIcons.PhoneBold, primary = false, Modifier.weight(1f)) {
                            val phone = ride.driver?.phoneNumber
                            if (phone.isNullOrBlank()) AppToast.showMessage("Your driver's number isn't available.")
                            else try {
                                uriHandler.openUri("tel:$phone")
                            } catch (e: Exception) {
                                AppToast.showMessage("Couldn't start the call.", isError = true)
                            }
                        }
                        ActionTile("Share trip", TinIcons.Share, primary = false, Modifier.weight(1f)) {
                            AppToast.showMessage("Sharing your trip is coming soon.")
                        }
                    }
                    if (status == RideStatus.ARRIVED) WaitingTimer(ride)
                    if (ride.driverVerified) Badge("Driver ID checked", BadgeKind.Success, icon = TinIcons.Shield)
                }
            }
            if (status != RideStatus.CANCELLED) FareSoFar(ride)

            if (status == RideStatus.ARRIVED && !ride.driverVerified) ScanButton(onScan)
            if (retryQuote != null) {
                // Book the same pickup, drop-off and vehicle again, without choosing them on Home
                when (retryQuote) {
                    is UIResponse.Success -> AppButton(
                        text = retryQuote.data?.let { "Try again · ${naira(it)}" } ?: "Try again",
                        loading = retrying,
                        modifier = Modifier.fillMaxWidth(),
                    ) { retryQuote.data?.let(onRetry) }
                    is UIResponse.Error -> {
                        Text(retryQuote.error, style = MaterialTheme.typography.bodySmall, color = Danger)
                        AppButton("Try again", modifier = Modifier.fillMaxWidth(), onClick = onRequote)
                    }
                    else -> AppButton("Try again", loading = true, modifier = Modifier.fillMaxWidth()) {}
                }
                AppButton("Back to Home", style = ButtonStyle.Outline, modifier = Modifier.fillMaxWidth(), onClick = onDone)
            } else if (status == RideStatus.COMPLETED || status == RideStatus.CANCELLED) {
                AppButton("Back to Home", onClick = onDone)
            }
            if (status.canCancel) CancelButton(cancelling, onCancel)
        }
    }
}

/** The status pill over the map (design: 44 tall, yellow, 14 px ExtraBold). */
@Composable
private fun StatusPill(ride: Ride) {
    val text = when (ride.rideStatus) {
        RideStatus.SEARCHING -> "Finding a driver"
        RideStatus.ACCEPTED -> ride.driverEtaMin?.let { "Arriving in $it min" } ?: "Driver on the way"
        RideStatus.ARRIVED -> "Driver has arrived"
        RideStatus.IN_PROGRESS -> ride.durationMin?.let { "On the way · $it min" } ?: "On the way"
        RideStatus.COMPLETED -> "Trip complete"
        RideStatus.CANCELLED -> "Cancelled"
        RideStatus.UNKNOWN -> "Updating…"
    }
    val (fill, color) = when (ride.rideStatus) {
        RideStatus.CANCELLED -> Ink to White
        RideStatus.COMPLETED -> Success to White
        else -> Yellow to Ink
    }
    Box(
        Modifier
            .shadow(10.dp, CircleShape, ambientColor = Ink.copy(alpha = 0.2f), spotColor = Ink.copy(alpha = 0.2f))
            .height(44.dp)
            .clip(CircleShape)
            .background(fill)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.titleSmall, color = color)
    }
}

/** Driver row (design: 60 avatar r20, name 17 px ExtraBold, facts 13 px SemiBold). */
@Composable
private fun DriverHeader(driver: RideDriver) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        InitialsAvatar(driver.name, size = 60.dp, corner = 20.dp)
        Column {
            Text(
                driver.name ?: "Your driver",
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 17.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val facts = listOfNotNull(
                driver.rating?.let { "★ ${oneDecimal(it)}" },
                driver.trips?.let { "${thousands(it)} trips" },
                "Verified (NIN)".takeIf { driver.ninVerified },
            ).joinToString(" · ")
            if (facts.isNotEmpty()) {
                Text(facts, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = MutedStrong)
            }
        }
    }
}

/** Car, plate and trip PIN (design: 66 tall card, r16; baselines 26 / 47 left, 24 right; PIN pill 26 tall at 27). */
@Composable
private fun VehicleAndPin(ride: Ride) {
    val driver = ride.driver
    val shape = RoundedCornerShape(16.dp)
    Box(Modifier.fillMaxWidth().height(66.dp).clip(shape).background(CardFill).border(1.dp, Line, shape).padding(horizontal = 15.dp)) {
        val car = listOfNotNull(driver?.vehicleModel, driver?.vehicleColor).joinToString(" · ")
        Text(car.ifEmpty { ride.vehicleType?.label ?: "Your ride" }, style = smallBold, color = MutedStrong, modifier = Modifier.paddingFromBaseline(top = 26.dp))
        Text(driver?.plateNumber ?: "—", style = MaterialTheme.typography.headlineSmall.copy(letterSpacing = 1.sp), modifier = Modifier.paddingFromBaseline(top = 47.dp))
        ride.pin?.let { pin ->
            Text("Trip PIN", style = smallBold, color = MutedStrong, modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = 24.dp))
            Box(
                Modifier.align(Alignment.TopEnd).padding(top = 27.dp).size(96.73.dp, 26.dp).clip(RoundedCornerShape(8.dp)).background(Yellow).padding(end = 10.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Text(pin.toList().joinToString(" "), style = MaterialTheme.typography.headlineSmall.copy(letterSpacing = 3.sp, lineHeight = 20.sp))
            }
        }
    }
}

private val smallBold: androidx.compose.ui.text.TextStyle
    @Composable get() = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold)

/** Chat / Call / Share (design: 66 tall, r18, icon 14 from the top, label baseline 49; Chat yellow, the others card fill with a line). */
@Composable
private fun ActionTile(label: String, icon: ImageVector, primary: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier
            .height(66.dp)
            .clip(shape)
            .background(if (primary) Yellow else CardFill)
            .then(if (primary) Modifier else Modifier.border(1.dp, Line, shape))
            .clickable(onClick = onClick),
    ) {
        Icon(icon, contentDescription = null, tint = Ink, modifier = Modifier.align(Alignment.TopCenter).padding(top = 14.dp).size(20.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().paddingFromBaseline(top = 49.dp))
    }
}

/** Counts up from when the driver arrived (design: yellow card, 66 tall, r16, ink timer tile). */
@OptIn(ExperimentalTime::class)
@Composable
private fun WaitingTimer(ride: Ride) {
    var now by remember { mutableLongStateOf(Clock.System.now().toEpochMilliseconds()) }
    LaunchedEffect(ride.arrivedAt) {
        while (true) {
            now = Clock.System.now().toEpochMilliseconds()
            delay(1_000)
        }
    }
    val seconds = ride.arrivedAt?.let { ((now - it) / 1000).coerceAtLeast(0) }
    Row(
        Modifier.fillMaxWidth().height(66.dp).clip(RoundedCornerShape(16.dp)).background(Yellow).padding(horizontal = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Ink), contentAlignment = Alignment.Center) {
            Icon(TinIcons.Timer, contentDescription = null, tint = Yellow, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f)) {
            Text("Waiting timer", style = MaterialTheme.typography.bodyMedium)
            Text(
                "${naira(ride.waitingFeePerMin)} per min after driver arrives",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MutedStrong,
            )
        }
        Text(seconds?.let(::clock) ?: "—", style = MaterialTheme.typography.headlineSmall)
    }
}

@Composable
private fun FareSoFar(ride: Ride) {
    val done = ride.rideStatus == RideStatus.COMPLETED
    // Design: a 39-tall row; label baseline 17.5, amount baseline 20
    Box(Modifier.fillMaxWidth().height(39.dp)) {
        Text(
            if (done) "Total · pay driver in cash" else "Fare so far · pay driver in cash",
            style = MaterialTheme.typography.bodyMedium,
            color = MutedStrong,
            modifier = Modifier.paddingFromBaseline(top = 17.5.dp),
        )
        Text(naira(ride.fareSoFar ?: ride.fare), style = MaterialTheme.typography.headlineSmall.copy(fontSize = 20.sp),
            modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = 20.dp))
    }
}

/** Dark button with the yellow edge and glow (design: 54 tall, r18). */
@Composable
private fun ScanButton(onClick: () -> Unit) {
    AppButton(
        "Driver arrived · Scan ID card",
        style = ButtonStyle.Dark,
        icon = TinIcons.ScanBold,
        radius = 18.dp,
        outline = Yellow,
        modifier = Modifier.fillMaxWidth().shadow(18.dp, RoundedCornerShape(18.dp), ambientColor = Yellow.copy(alpha = 0.55f), spotColor = Yellow.copy(alpha = 0.55f)),
        onClick = onClick,
    )
}

/** Cancel (design: 42 tall, r15, 2 px line, 14 px ExtraBold muted). */
@Composable
private fun CancelButton(cancelling: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(42.dp).clip(RoundedCornerShape(15.dp)).border(2.dp, Line, RoundedCornerShape(15.dp))
            .clickable(enabled = !cancelling, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(if (cancelling) "Cancelling…" else "Cancel ride", style = MaterialTheme.typography.titleSmall, color = MutedStrong)
    }
}

@Composable
private fun Searching(ride: Ride) {
    Text("Finding you a driver", style = MaterialTheme.typography.headlineSmall)
    LinearProgressIndicator(
        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
        color = Yellow,
        trackColor = DisabledFill,
    )
    Text(
        "We're asking ${ride.vehicleType?.label?.lowercase() ?: "driver"}s near you. This usually takes a minute or two.",
        style = MaterialTheme.typography.bodySmall,
        color = Muted,
    )
    RouteRows(ride)
}

@Composable
private fun Completed(ride: Ride) {
    var skipped by remember(ride.id) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(TinIcons.Check, contentDescription = null, tint = Success, modifier = Modifier.size(56.dp))
        val first = ride.driver?.name?.trim()?.split(" ")?.firstOrNull()
        Text(
            "Pay ${first ?: "your driver"} ${naira(ride.fareSoFar ?: ride.fare)} cash",
            style = MaterialTheme.typography.headlineSmall,
        )
        Text("Thanks for riding with Tin Ride.", style = MaterialTheme.typography.bodySmall, color = Muted)
    }
    if (!skipped) {
        RateTripCard(ride.id, driverSide = false, otherName = ride.driver?.name, given = ride.myRating, canRate = ride.canRate,
            modifier = Modifier.padding(vertical = 4.dp), onSkip = { skipped = true })
    }
    RouteRows(ride)
}

@Composable
private fun Cancelled(ride: Ride) {
    Text(if (ride.noDriverFound) "No driver found" else "This ride was cancelled", style = MaterialTheme.typography.headlineSmall)
    ride.cancelReason?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Muted) }
    RouteRows(ride)
}

@Composable
private fun RouteRows(ride: Ride) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        RouteMarkers(Modifier.height(44.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(ride.pickup?.name ?: "Pickup", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(ride.dropoff?.name ?: "Destination", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun TripLoading(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(White).statusBarsPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        BackButton(onBack)
        Text("Loading your ride…", style = MaterialTheme.typography.titleLarge)
        LinearProgressIndicator(Modifier.fillMaxWidth().clip(CircleShape), color = Yellow, trackColor = DisabledFill)
    }
}

@Composable
private fun TripProblem(message: String, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(White).statusBarsPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        BackButton(onBack)
        AppCard(Modifier.fillMaxWidth()) {
            Text(message, style = MaterialTheme.typography.bodyMedium, color = Danger)
            Text("We'll keep trying.", style = MaterialTheme.typography.bodySmall, color = Muted, modifier = Modifier.padding(top = 6.dp))
        }
    }
}

/** 161 → "02:41". */
fun clock(seconds: Long): String {
    val m = seconds / 60
    val s = seconds % 60
    return "${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
}

/** 4.94 → "4.9". */
fun oneDecimal(value: Double): String {
    val tenths = kotlin.math.round(value * 10).toLong()
    return "${tenths / 10}.${tenths % 10}"
}

/** 1240 → "1,240". */
fun thousands(value: Int): String = value.toString().reversed().chunked(3).joinToString(",").reversed()
