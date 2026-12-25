package com.tinride.ui.screens.home

import com.tinride.core.push.alertRideRequest
import com.tinride.core.push.PushEvents
import com.tinride.ui.screens.component.rememberNotificationPermission
import androidx.compose.runtime.rememberCoroutineScope
import com.tinride.ui.screens.component.rememberLocationPermission
import com.tinride.ui.screens.driver.DriverProgressScreenDestination
import com.tinride.data.repositories.DriverWorkRepository
import com.tinride.shared.data.local.model.DriverTrip
import org.koin.compose.koinInject
import com.tinride.ui.screens.driver.CommissionScreenDestination
import com.tinride.ui.screens.driver.DriverIdScreenDestination
import com.tinride.ui.screens.driver.DriverToolsScreenDestination
import com.tinride.ui.screens.driver.DriverTripScreenDestination
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.tinride.core.util.AppToast
import com.tinride.core.util.LightStatusBarIcons
import com.tinride.core.util.greeting
import com.tinride.core.util.naira
import com.tinride.data.repositories.ACCEPTED
import com.tinride.data.repositories.DriverRepository
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.data.local.model.DriverSummary
import com.tinride.shared.data.local.model.RideRequest
import com.tinride.shared.data.local.model.User
import com.tinride.ui.screens.component.UserAvatar
import com.tinride.shared.ui.icon.TinIcons
import com.tinride.shared.ui.theme.CardFill
import com.tinride.shared.ui.theme.DisabledText
import com.tinride.shared.ui.theme.Danger
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.InkRaised
import com.tinride.shared.ui.theme.Line
import com.tinride.shared.ui.theme.MutedStrong
import com.tinride.shared.ui.theme.OnlineDot
import com.tinride.shared.ui.theme.SkipEdge
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow
import com.tinride.ui.screens.booking.km
import com.tinride.ui.screens.profile.ProfileScreenDestination
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.android.annotation.KoinViewModel
import org.koin.compose.viewmodel.koinViewModel

@KoinViewModel
class DriverHomeViewModel(private val driver: DriverRepository) : ViewModel() {
    val summary = driver.summary
    val request = driver.request
    val action = driver.action

    suspend fun refresh() {
        driver.loadSummary()
        if (driver.summary.value?.online == true) {
            // The position first, so the server can offer the nearest rides
            driver.reportLocation()
            driver.loadNextRequest()
        }
    }

    fun setOnline(online: Boolean) {
        viewModelScope.launch { driver.setOnline(online) }
    }

    fun accept(id: String) {
        viewModelScope.launch { driver.accept(id) }
    }

    fun skip(id: String) {
        viewModelScope.launch { driver.skip(id) }
    }

    fun resetAction() = driver.resetAction()
}

/** How often requests are fetched while online. Realtime updates will replace this. */
private const val POLL_MS = 5_000L

/**
 * Design 35 Driver Home, at the design's coordinates: the ink header (avatar, greeting, Online pill, hours, My ID
 * card, today's numbers), the commission card, the ride request, and Driver tools. Data from GET /driver/summary and
 * GET /driver/requests/next (docs/api/driver.md); "—" where the server sends nothing.
 *
 * When there's no request, the request card's frame says why (offline, or waiting). The avatar opens Profile (the
 * driver bar has no Profile tab).
 */
@Composable
fun DriverHome(navController: NavController, user: User, viewModel: DriverHomeViewModel = koinViewModel()) {
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val request by viewModel.request.collectAsStateWithLifecycle()
    val action by viewModel.action.collectAsStateWithLifecycle()
    val hello = remember { greeting() }
    val soon: (String) -> Unit = { AppToast.showMessage("$it is coming soon.") }
    val online = summary?.online == true
    val locationPermission = rememberLocationPermission()
    val notificationPermission = rememberNotificationPermission()
    val scope = rememberCoroutineScope()
    // Going online asks for location (offered the nearest rides; the passenger sees the car) and notifications
    // (requests ring with the app closed). Refused, the driver is still online: not ranked by distance, or only
    // getting requests with the app open.
    val goOnline: () -> Unit = {
        // Flagged for unpaid commission: the server would refuse, so take them where they can pay
        val current = summary
        if (current?.flagged == true) {
            current.flagMessage?.let { AppToast.showMessage(it) }
            navController.navigate(CommissionScreenDestination)
        } else scope.launch {
            locationPermission.request()
            if (!notificationPermission.request()) {
                AppToast.showMessage("Notifications are off: you'll only get ride requests while Tin Ride is open.")
            }
            viewModel.setOnline(true)
        }
    }
    // A request pushed while Home is open: fetch it now, not at the next poll; ring when a new one shows
    LaunchedEffect(Unit) {
        PushEvents.received.collect { if (it.type == "ride_request" || it.type == "commission") viewModel.refresh() }
    }
    LaunchedEffect(request?.id) { if (request != null) alertRideRequest() }
    LightStatusBarIcons()

    LaunchedEffect(online) {
        while (true) {
            viewModel.refresh()
            if (viewModel.summary.value?.online != true) break
            delay(POLL_MS)
        }
    }
    LaunchedEffect(action) {
        when (val a = action) {
            is UIResponse.Success -> {
                a.data?.let { AppToast.showMessage(it) }
                viewModel.resetAction()
                if (a.data == ACCEPTED) navController.navigate(DriverTripScreenDestination)
            }
            is UIResponse.Error -> AppToast.showMessage(a.error, isError = true).also { viewModel.resetAction() }
            else -> Unit
        }
    }

    // A trip that's still going: a way back into it (not in the design; styled like the passenger's banner)
    val work = koinInject<DriverWorkRepository>()
    val tripState by work.trip.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { work.loadTrip() }
    val trip = (tripState as? UIResponse.Success)?.data?.takeIf { it.status in setOf("TO_PICKUP", "ARRIVED", "IN_TRIP") }
    // Not approved yet: where registration is (34)
    val onboardingState by work.onboarding.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { work.loadOnboarding() }
    val onboarding = (onboardingState as? UIResponse.Success)?.data

    Column(Modifier.fillMaxSize().background(White).verticalScroll(rememberScrollState())) {
        Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(Ink))
        Box(Modifier.fillMaxWidth()) {
            Header(user, hello, summary, online, onAvatar = { navController.navigate(ProfileScreenDestination) },
                onOnline = { if (online) viewModel.setOnline(false) else goOnline() }, onIdCard = { navController.navigate(DriverIdScreenDestination) })

            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 183.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                CommissionCard(summary) { navController.navigate(CommissionScreenDestination) }
                trip?.let { t -> TripBanner(t) { navController.navigate(DriverTripScreenDestination) } }
                onboarding?.takeIf { !it.approved }?.let { o ->
                    RegistrationBanner(o.step - 1) { navController.navigate(DriverProgressScreenDestination) }
                }
                val r = request
                if (online && r != null) {
                    RequestCard(r, onSkip = { viewModel.skip(r.id) }, onAccept = { viewModel.accept(r.id) })
                } else {
                    IdleCard(online, summary?.takeIf { it.flagged }?.flagMessage, goOnline)
                }
                DriverToolsCard { navController.navigate(DriverToolsScreenDestination) }
            }
        }
    }
}

private val small11
    @Composable get() = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp)

/** The 223-tall ink header (design coordinates). */
@Composable
private fun Header(
    user: User,
    hello: String,
    summary: DriverSummary?,
    online: Boolean,
    onAvatar: () -> Unit,
    onOnline: () -> Unit,
    onIdCard: () -> Unit,
) {
    Box(Modifier.fillMaxWidth().height(223.dp).background(Ink).padding(horizontal = 24.dp)) {
        UserAvatar(
            user,
            size = 44.dp,
            corner = 15.dp,
            fill = Yellow,
            textColor = Ink,
            modifier = Modifier.padding(top = 22.dp).clickable(onClick = onAvatar),
        )
        Text(hello, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = DisabledText,
            modifier = Modifier.padding(start = 56.dp).paddingFromBaseline(top = 38.dp))
        Text(user.firstName ?: "Driver", style = MaterialTheme.typography.titleLarge.copy(fontSize = 17.sp), color = White,
            modifier = Modifier.padding(start = 56.dp).paddingFromBaseline(top = 58.dp))
        OnlinePill(online, Modifier.align(Alignment.TopEnd).padding(top = 22.dp), onOnline)

        // Hours outline (the design printed ride hours; rides run 24/7) and My ID card
        Row(
            Modifier.padding(top = 78.5.dp).height(31.dp).clip(CircleShape).border(1.dp, Yellow, CircleShape).padding(start = 12.5.dp, end = 15.6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(TinIcons.ClockSmall, contentDescription = null, tint = Yellow, modifier = Modifier.size(14.dp))
            Text("Rides 24/7 · you choose when", style = small11, color = Yellow, maxLines = 1)
        }
        Box(
            Modifier.align(Alignment.TopEnd).padding(top = 79.dp).height(30.dp).clip(CircleShape).background(Yellow)
                .clickable(onClick = onIdCard).padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("My ID card", style = small11, color = Ink)
        }

        // Today's numbers: columns at x 24, 141.33 and 258.66 (117.33 apart)
        Stat("Today", summary?.todayEarnings?.let(::naira), highlight = true, modifier = Modifier)
        Stat("Trips", summary?.todayTrips?.toString(), modifier = Modifier.padding(start = 117.33.dp))
        Stat("Online", summary?.onlineMinutes?.let { "${it / 60}h ${it % 60}m" }, modifier = Modifier.padding(start = 234.66.dp))
    }
}

@Composable
private fun Stat(label: String, value: String?, modifier: Modifier, highlight: Boolean = false) {
    Box(modifier) {
        Text(label, style = small11.copy(fontWeight = FontWeight.Bold), color = DisabledText, modifier = Modifier.paddingFromBaseline(top = 137.dp))
        Text(
            value ?: "—",
            style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = 0.sp),
            color = if (highlight) Yellow else White,
            modifier = Modifier.paddingFromBaseline(top = 162.dp),
        )
    }
}

/** Online: yellow pill (44 tall) with an ink circle and green dot. Offline: dim pill, grey dot. Tap to switch. */
@Composable
private fun OnlinePill(online: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .height(44.dp)
            .clip(CircleShape)
            .background(if (online) Yellow else White.copy(alpha = 0.12f))
            .clickable(onClick = onClick)
            .padding(start = 14.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(if (online) "Online" else "Offline", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold), color = if (online) Ink else White)
        Box(Modifier.size(32.dp).clip(CircleShape).background(Ink), contentAlignment = Alignment.Center) {
            Box(Modifier.size(12.dp).clip(CircleShape).background(if (online) OnlineDot else DisabledText))
        }
    }
}

/** Commission owed (design: 350 × 87 card, r20, 10 px bar at 39 from its top). */
@Composable
private fun CommissionCard(summary: DriverSummary?, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    val owed = summary?.commissionOwed
    val limit = summary?.commissionLimit ?: 5_000L
    Box(
        Modifier
            .fillMaxWidth()
            .height(87.dp)
            .shadow(18.dp, shape, ambientColor = Ink.copy(alpha = 0.12f), spotColor = Ink.copy(alpha = 0.12f))
            .clip(shape)
            .background(CardFill)
            .clickable(onClick = onClick)
            .border(1.dp, Line, shape)
            .padding(horizontal = 17.dp),
    ) {
        Text("Commission owed (13%)", style = bold13, modifier = Modifier.paddingFromBaseline(top = 28.dp))
        Text("${owed?.let { naira(it) } ?: "—"} / ${naira(limit)}", style = bold13,
            modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = 28.dp))
        Box(Modifier.padding(top = 39.dp).fillMaxWidth().height(10.dp).clip(CircleShape).background(Line)) {
            Box(Modifier.fillMaxWidth(((owed ?: 0L).toFloat() / limit).coerceIn(0f, 1f)).height(10.dp).clip(CircleShape)
                .background(if (summary?.flagged == true) Danger else Yellow))
        }
        Text(
            if (summary?.flagged == true) "Your account is flagged. Tap to pay and upload the receipt." else "Pay before ${naira(limit)} or your account is flagged.",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MutedStrong,
            modifier = Modifier.paddingFromBaseline(top = 69.dp),
        )
    }
}

private val bold13: TextStyle
    @Composable get() = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold)

/** "NEW RIDE REQUEST" (design: ink 350 × 309, r24, 2 px yellow edge; coordinates from the card's top-left). */
@Composable
private fun RequestCard(request: RideRequest, onSkip: () -> Unit, onAccept: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Box(Modifier.fillMaxWidth().height(309.dp).clip(shape).background(Ink).border(2.dp, Yellow, shape).padding(horizontal = 18.dp)) {
        Text("NEW RIDE REQUEST", style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.5.sp), color = Yellow,
            modifier = Modifier.paddingFromBaseline(top = 42.5.dp))
        request.expiresInSec?.let { secs ->
            Box(
                Modifier.align(Alignment.TopEnd).padding(top = 19.5.dp).size(37.dp).clip(RoundedCornerShape(15.5.dp))
                    .border(3.dp, Yellow, RoundedCornerShape(15.5.dp)),
                contentAlignment = Alignment.Center,
            ) { Text("$secs", style = MaterialTheme.typography.labelMedium, color = White) }
        }
        // Route: yellow dot (pickup), a line, white square (destination)
        Box(Modifier.padding(start = 4.dp, top = 86.dp).size(2.dp, 40.dp).background(SkipEdge))
        Box(Modifier.padding(top = 76.dp).size(10.dp).clip(CircleShape).background(Yellow))
        Box(Modifier.padding(top = 126.dp).size(10.dp).clip(RoundedCornerShape(2.dp)).background(White))
        RouteLine(request.pickup?.name, listOfNotNull(request.pickupDistanceKm?.let { "${km(it)} away" }, request.pickupEtaMin?.let { "$it min" }), 84.dp)
        RouteLine(request.dropoff?.name, listOfNotNull(request.tripDistanceKm?.let { "${km(it)} trip" }, request.tripDurationMin?.let { "$it min" }), 125.dp)

        // Fare box
        Box(Modifier.padding(top = 154.dp).fillMaxWidth().height(67.dp).clip(RoundedCornerShape(14.dp)).background(InkRaised).padding(horizontal = 12.dp)) {
            Text("Fare (cash)", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = DisabledText,
                modifier = Modifier.paddingFromBaseline(top = 22.dp))
            Text(naira(request.fare), style = MaterialTheme.typography.headlineLarge.copy(fontSize = 26.sp, letterSpacing = 0.sp), color = White,
                modifier = Modifier.paddingFromBaseline(top = 51.dp))
            Text("Commission 13% · ${naira(request.commission)}", style = small11.copy(fontWeight = FontWeight.Bold), color = DisabledText,
                modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = 35.dp))
            Text("You keep ${naira(request.driverKeeps)}", style = MaterialTheme.typography.titleMedium, color = Yellow,
                modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = 53.dp))
        }

        // Skip / Accept ride
        Box(
            Modifier.padding(start = 1.dp, top = 234.dp).size(88.dp, 56.dp).clip(RoundedCornerShape(15.dp))
                .border(2.dp, SkipEdge, RoundedCornerShape(15.dp)).clickable(onClick = onSkip),
            contentAlignment = Alignment.Center,
        ) { Text("Skip", style = MaterialTheme.typography.titleSmall, color = White) }
        Box(
            Modifier.align(Alignment.TopEnd).padding(top = 233.dp).size(214.dp, 54.dp).clip(RoundedCornerShape(16.dp)).background(Yellow)
                .clickable(onClick = onAccept),
            contentAlignment = Alignment.Center,
        ) { Text("Accept ride", style = MaterialTheme.typography.titleLarge, color = Ink) }
    }
}

/** One stop of the request: 14 px Bold name (baseline [baseline]) and an 11 px detail 14 below it. */
@Composable
private fun RouteLine(name: String?, detail: List<String>, baseline: androidx.compose.ui.unit.Dp) {
    Text(name ?: "—", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = White, maxLines = 1,
        overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 22.dp).paddingFromBaseline(top = baseline))
    if (detail.isNotEmpty()) {
        Text(detail.joinToString(" · "), style = small11.copy(fontWeight = FontWeight.SemiBold), color = DisabledText,
            modifier = Modifier.padding(start = 22.dp).paddingFromBaseline(top = baseline + 14.dp))
    }
}

/** No request to show: the same ink frame says why (offline: Go online; online: waiting). Not drawn in the design. */
@Composable
private fun IdleCard(online: Boolean, flagMessage: String?, onGoOnline: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(Ink).border(2.dp, if (flagMessage != null) Danger else Yellow, shape).padding(18.dp)) {
        Text(
            when {
                flagMessage != null -> "YOU CAN'T TAKE RIDES"
                online -> "RIDE REQUESTS"
                else -> "YOU'RE OFFLINE"
            },
            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.5.sp), color = if (flagMessage != null) Danger else Yellow,
        )
        Text(
            flagMessage ?: if (online) "Waiting for ride requests near you." else "Go online whenever you want to get ride requests.",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = White,
            modifier = Modifier.padding(top = 12.dp),
        )
        if (!online) {
            Box(
                Modifier.padding(top = 16.dp).fillMaxWidth().height(54.dp).clip(RoundedCornerShape(16.dp)).background(Yellow).clickable(onClick = onGoOnline),
                contentAlignment = Alignment.Center,
            ) { Text(if (flagMessage != null) "Pay commission" else "Go online", style = MaterialTheme.typography.titleLarge, color = Ink) }
        }
    }
}

/** Driver tools (design: 350 × 68, r18, ink 42 tile with the flame, "›"). */
@Composable
private fun DriverToolsCard(onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Box(Modifier.fillMaxWidth().height(68.dp).clip(shape).background(CardFill).border(1.dp, Line, shape).clickable(onClick = onClick)) {
        Box(Modifier.padding(start = 15.dp, top = 13.dp).size(42.dp).clip(RoundedCornerShape(14.dp)).background(Ink), contentAlignment = Alignment.Center) {
            Icon(TinIcons.Flame, contentDescription = null, tint = Yellow, modifier = Modifier.size(22.dp))
        }
        Text("Driver tools", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(start = 69.dp).paddingFromBaseline(top = 32.5.dp))
        Text("Demand heat map · choose your services", style = small11.copy(fontWeight = FontWeight.SemiBold), color = MutedStrong,
            modifier = Modifier.padding(start = 69.dp).paddingFromBaseline(top = 46.5.dp))
        Text("›", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Normal), color = MutedStrong, textAlign = TextAlign.End,
            modifier = Modifier.align(Alignment.TopEnd).padding(end = 15.dp).paddingFromBaseline(top = 40.dp))
    }
}

/** "Trip in progress": back into the driver's trip (36). */
@Composable
private fun TripBanner(trip: DriverTrip, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(16.dp)).background(Yellow).clickable(onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(Ink), contentAlignment = Alignment.Center) {
            Icon(TinIcons.Wheel, contentDescription = null, tint = Yellow, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(if (trip.status == "IN_TRIP") "Trip in progress" else "Head to the pickup", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold))
            Text(listOfNotNull(trip.pickup?.name, trip.dropoff?.name).joinToString(" → "),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(TinIcons.ChevronRight, contentDescription = "Open your trip", tint = Ink, modifier = Modifier.size(18.dp))
    }
}

/** "Finish registration": until Tin Ride approves the driver, a way to the steps (34). Not in the design. */
@Composable
private fun RegistrationBanner(done: Int, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(16.dp)).background(Ink).clickable(onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(Yellow), contentAlignment = Alignment.Center) {
            Icon(TinIcons.Shield, contentDescription = null, tint = Ink, modifier = Modifier.size(18.dp))
        }
        Column(Modifier.weight(1f)) {
            Text("Finish your registration", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold), color = White)
            Text("$done of 6 steps done · you get requests once approved", style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                color = Yellow, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(TinIcons.ChevronRight, contentDescription = "See your registration", tint = Yellow, modifier = Modifier.size(18.dp))
    }
}
