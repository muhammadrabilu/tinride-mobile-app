package com.tinride.ui.screens.booking

import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.tinride.ui.screens.component.rememberNotificationPermission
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
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.tinride.shared.ui.component.LineDivider
import com.tinride.shared.ui.component.MapBackButton
import com.tinride.shared.ui.component.VehicleImage
import com.tinride.shared.ui.component.designBottom
import com.tinride.shared.ui.icon.TinIcons
import com.tinride.shared.ui.theme.MutedStrong
import com.tinride.ui.screens.component.MapScene
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.tinride.core.util.AppToast
import com.tinride.core.util.naira
import com.tinride.data.repositories.RouteDraft
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.data.local.model.RideEstimate
import com.tinride.shared.data.local.model.RideOption
import com.tinride.shared.data.local.model.Vehicle
import com.tinride.shared.ui.component.AppButton
import com.tinride.shared.ui.component.AppCard
import com.tinride.shared.ui.component.Badge
import com.tinride.shared.ui.component.BadgeKind
import com.tinride.shared.ui.component.ScreenPadding
import com.tinride.shared.ui.component.SegmentedTabs
import com.tinride.shared.ui.theme.CardFill
import com.tinride.shared.ui.theme.Danger
import com.tinride.shared.ui.theme.DisabledText
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.Line
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow
import com.tinride.ui.screens.component.MapPlaceholder
import com.tinride.ui.screens.home.HomeScreenDestination
import com.tinride.ui.screens.trip.TripScreenDestination
import com.tinride.ui.screens.passenger.ScheduleScreenDestination
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel

@Serializable
object BookScreenDestination

/** Now / Schedule / Go & Come on Book. Schedule (spec 22) isn't built yet. */
enum class BookMode(val label: String) { Now("Now"), Schedule("Schedule"), GoAndCome("Go & Come") }

/**
 * Spec 20 Book a Ride: the route, Now / Go & Come, a price per vehicle, the fare card and "Book Car · ₦1,432".
 * Prices come from the server (POST /rides/estimate); booking sends the quoted fare so the server can refuse a
 * stale price. Booked → Live Trip, with Book and Places taken off the back stack.
 */
@Composable
fun BookScreen(navController: NavController, viewModel: BookViewModel = koinViewModel()) {
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val estimate by viewModel.estimate.collectAsStateWithLifecycle()
    val booking by viewModel.booking.collectAsStateWithLifecycle()
    val notificationPermission = rememberNotificationPermission()
    val scope = rememberCoroutineScope()
    var mode by rememberSaveable { mutableStateOf(if (draft.goAndCome) BookMode.GoAndCome else BookMode.Now) }
    var chosen by rememberSaveable { mutableStateOf(draft.vehicle ?: Vehicle.CAR) }

    LaunchedEffect(mode, draft.pickup, draft.dropoff) {
        if (draft.complete) viewModel.estimate(goAndCome = mode == BookMode.GoAndCome)
    }
    LaunchedEffect(booking) {
        val ride = (booking as? UIResponse.Success)?.data ?: return@LaunchedEffect
        viewModel.resetBooking()
        navController.navigate(TripScreenDestination(ride.id)) {
            popUpTo<HomeScreenDestination>()
        }
    }

    BookContent(
        draft = draft,
        estimate = estimate,
        mode = mode,
        chosen = chosen,
        booking = (booking as? UIResponse.Loading)?.isLoading == true,
        bookingError = (booking as? UIResponse.Error)?.error,
        onBack = { navController.popBackStack() },
        onEditRoute = { navController.popBackStack() },
        onMode = {
            if (it == BookMode.Schedule) navController.navigate(ScheduleScreenDestination) else mode = it
        },
        onChoose = { chosen = it },
        onRetry = { viewModel.estimate(goAndCome = mode == BookMode.GoAndCome) },
        onBook = { option ->
            // Notifications tell the passenger when the driver accepts, arrives and finishes, also with the app closed
            scope.launch {
                notificationPermission.request()
                viewModel.book(chosen, mode == BookMode.GoAndCome, option.fare)
            }
        },
    )
}

/** Book's layout from plain values, so it can be shown without a server. Measurements from design 20 Book. */
@Composable
fun BookContent(
    draft: RouteDraft,
    estimate: UIResponse<RideEstimate>,
    mode: BookMode,
    chosen: Vehicle,
    booking: Boolean,
    bookingError: String?,
    onBack: () -> Unit,
    onEditRoute: () -> Unit,
    onMode: (BookMode) -> Unit,
    onChoose: (Vehicle) -> Unit,
    onRetry: () -> Unit,
    onBook: (RideOption) -> Unit,
) {
    val quote = (estimate as? UIResponse.Success)?.data
    val option = quote?.options?.firstOrNull { it.vehicleType == chosen }
    val loading = estimate is UIResponse.Loading && estimate.isLoading

    Column(Modifier.fillMaxSize().background(White)) {
        Box(Modifier.fillMaxWidth().weight(1f)) {
            TinMap(routeContent(draft.pickup, draft.dropoff, quote?.route), Modifier.fillMaxWidth().statusBarsPadding().height(190.dp)) {
                MapPlaceholder(Modifier.fillMaxWidth().statusBarsPadding().height(190.dp), scene = MapScene.Route)
            }
            Row(
                Modifier.statusBarsPadding().padding(start = 24.dp, top = 28.dp, end = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MapBackButton(onBack)
                HoursPill()
            }

            // The sheet: starts 160 down, r28, soft shadow upwards
            Column(
                Modifier
                    .statusBarsPadding()
                    .padding(top = 160.dp)
                    .fillMaxSize()
                    .shadow(30.dp, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), ambientColor = Ink.copy(alpha = 0.12f), spotColor = Ink.copy(alpha = 0.12f))
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(White)
                    .verticalScroll(rememberScrollState())
                    .padding(start = ScreenPadding, end = ScreenPadding, top = 19.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RouteSummary(draft, quote, onEditRoute)
                SegmentedTabs(
                    BookMode.entries, mode, onMode,
                    label = { it.label },
                    height = 50.dp,
                    radius = 16.dp,
                    unselectedColor = MutedStrong,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Vehicle.entries.forEach { vehicle ->
                        VehicleOption(
                            vehicle = vehicle,
                            option = quote?.options?.firstOrNull { it.vehicleType == vehicle },
                            loading = loading,
                            selected = vehicle == chosen,
                            modifier = Modifier.weight(1f),
                        ) { onChoose(vehicle) }
                    }
                }
                when {
                    estimate is UIResponse.Error -> AppCard(Modifier.fillMaxWidth()) {
                        Text(estimate.error, style = MaterialTheme.typography.bodyMedium, color = Danger)
                        Text("Try again", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp).clickable(onClick = onRetry))
                    }
                    option != null -> FareCard(option, quote)
                    quote != null -> AppCard(Modifier.fillMaxWidth()) {
                        Text(
                            "No ${chosen.label.lowercase()} is available on this route right now. Try another vehicle.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedStrong,
                        )
                    }
                }
                if (mode == BookMode.GoAndCome) {
                    Text("Go & Come: the driver waits and brings you back. The price covers both ways.", style = MaterialTheme.typography.bodySmall, color = MutedStrong)
                }
                if (quote?.highDemand == true) {
                    Badge("High demand · fares are higher right now", BadgeKind.Warning)
                }
                bookingError?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Danger) }
            }
        }

        // Bottom bar (design: 93 tall, white, line on top): cash note and the book button
        LineDivider()
        Row(
            Modifier.fillMaxWidth().background(White).padding(start = ScreenPadding, end = ScreenPadding, top = 13.dp, bottom = designBottom(24.dp)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.width(82.dp)) {
                Icon(TinIcons.CashBook, contentDescription = null, tint = Ink, modifier = Modifier.size(22.dp))
                Text("Cash to\ndriver", style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold), color = MutedStrong)
            }
            AppButton(
                text = option?.let { "Book ${chosen.label} · ${naira(it.fare)}" } ?: "Book ${chosen.label}",
                enabled = option != null,
                loading = booking,
                height = 56.dp,
                radius = 18.dp,
                modifier = Modifier.weight(1f),
            ) { option?.let(onBook) }
        }
    }
}

/**
 * The dark pill over the map (30 tall, 11 px ExtraBold yellow). The design printed ride hours here; Tin Ride runs
 * around the clock, so it says so.
 */
@Composable
fun HoursPill(modifier: Modifier = Modifier) {
    Row(
        modifier
            .shadow(10.dp, CircleShape, ambientColor = Ink.copy(alpha = 0.2f), spotColor = Ink.copy(alpha = 0.2f))
            .height(30.dp)
            .clip(CircleShape)
            .background(Ink)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(TinIcons.ClockSmall, contentDescription = null, tint = Yellow, modifier = Modifier.size(14.dp))
        Text(
            "Open · 24 hours, every day",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = Yellow,
            maxLines = 1,
        )
    }
}

@Composable
private fun RouteSummary(draft: RouteDraft, quote: RideEstimate?, onEdit: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onEdit), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        RouteMarkers(Modifier.height(32.dp).padding(top = 2.dp), book = true)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text(draft.pickup?.name ?: "Pickup", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(draft.dropoff?.name ?: "Destination", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (quote != null) {
            Column(horizontalAlignment = Alignment.End) {
                quote.distanceKm?.let { Text(km(it), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MutedStrong) }
                quote.durationMin?.let { Text("$it min", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MutedStrong) }
            }
        }
    }
}

/** A vehicle card (design: 90 tall, r16; selected yellow with a 2 px ink edge, others card fill with a line). */
@Composable
private fun VehicleOption(
    vehicle: Vehicle,
    option: RideOption?,
    loading: Boolean,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .height(90.dp)
            .clip(shape)
            .background(if (selected) Yellow else CardFill)
            .border(if (selected) 2.dp else 1.dp, if (selected) Ink else Line, shape)
            .clickable(onClick = onClick),
    ) {
        VehicleImage(vehicle, Modifier.align(Alignment.TopCenter).padding(top = 10.dp).size(width = 64.dp, height = 37.dp))
        Text(vehicle.label, style = MaterialTheme.typography.labelMedium, color = Ink, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().paddingFromBaseline(top = 61.dp))
        Text(
            when {
                option != null -> listOfNotNull(option.pickupEtaMin?.let { "$it min" }, naira(option.fare)).joinToString("  ·  ")
                loading -> "…"
                else -> "Not available"
            },
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
            color = if (option != null) Ink.copy(alpha = 0.75f) else DisabledText,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.fillMaxWidth().paddingFromBaseline(top = 77.dp),
        )
    }
}

/** The fare card (design: 82 tall, r18; baselines 27 / 60 on the left, 39 / 55 on the right). */
@Composable
private fun FareCard(option: RideOption, quote: RideEstimate) {
    val shape = RoundedCornerShape(18.dp)
    Box(Modifier.fillMaxWidth().height(82.dp).clip(shape).background(CardFill).border(1.dp, Line, shape).padding(horizontal = 17.dp)) {
        Text("Your fare · pay driver in cash", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MutedStrong,
            modifier = Modifier.paddingFromBaseline(top = 27.dp))
        Text(naira(option.fare), style = MaterialTheme.typography.displayLarge.copy(fontSize = 30.sp, letterSpacing = (-1).sp),
            modifier = Modifier.paddingFromBaseline(top = 60.dp))
        option.pickupEtaMin?.let {
            Text("Arrives in $it min", style = MaterialTheme.typography.titleMedium, modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = 39.dp))
        }
        val trip = listOfNotNull(quote.durationMin?.let { "Trip $it min" }, quote.distanceKm?.let(::km)).joinToString(" · ")
        if (trip.isNotEmpty()) {
            Text(trip, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MutedStrong,
                modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = 55.dp))
        }
    }
}

/** 5.2 → "5.2 km", 12.0 → "12 km". */
fun km(distance: Double): String {
    val tenths = kotlin.math.round(distance * 10).toLong()
    return if (tenths % 10 == 0L) "${tenths / 10} km" else "${tenths / 10}.${tenths % 10} km"
}
