package com.tinride.ui.screens.home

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.tinride.core.util.AppToast
import com.tinride.core.util.naira
import com.tinride.data.repositories.ParkRepository
import com.tinride.shared.data.local.model.LiveBooking
import com.tinride.shared.data.local.model.NextDeparture
import com.tinride.shared.data.local.model.ParkDashboard
import com.tinride.shared.data.local.model.User
import com.tinride.shared.ui.component.AppToggle
import com.tinride.shared.ui.component.InitialsAvatar
import com.tinride.shared.ui.icon.TinIcons
import com.tinride.shared.ui.theme.CardFill
import com.tinride.shared.ui.theme.Danger
import com.tinride.shared.ui.theme.DangerTint
import com.tinride.shared.ui.theme.DangerTintEdge
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.InkButton
import com.tinride.shared.ui.theme.InkTrack
import com.tinride.shared.ui.theme.Line
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.Success
import com.tinride.shared.ui.theme.SuccessBadgeFill
import com.tinride.shared.ui.theme.SuccessBadgeText
import com.tinride.shared.ui.theme.SuccessTint
import com.tinride.shared.ui.theme.SuccessTintEdge
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow
import com.tinride.shared.ui.theme.YellowTint
import com.tinride.shared.ui.theme.YellowTintEdge
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.android.annotation.KoinViewModel
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

@KoinViewModel
class ParkHomeViewModel(private val parks: ParkRepository) : ViewModel() {
    val dashboard = parks.dashboard
    val error = parks.error

    fun load() {
        viewModelScope.launch { parks.loadDashboard() }
    }

    fun setAccepting(on: Boolean) {
        viewModelScope.launch { parks.setAccepting(on) }
    }

    fun clearError() = parks.clearError()
}

/**
 * Design 12 Park dashboard, at the design's coordinates: header, Accepting bookings, today's four numbers, the next
 * departure (counting down), Demand Radar, quick actions, live bookings and the alert. Data from GET /park/dashboard
 * (docs/api/park.md); "—" and empty sections until it arrives.
 */
@Composable
fun ParkHome(navController: NavController, user: User, viewModel: ParkHomeViewModel = koinViewModel()) {
    val data by viewModel.dashboard.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val soon: (String) -> Unit = { AppToast.showMessage("$it is coming soon.") }
    LaunchedEffect(Unit) { viewModel.load() }
    LaunchedEffect(error) { error?.let { AppToast.showMessage(it, isError = true); viewModel.clearError() } }
    val d = data
    val accepting = d?.acceptingBookings ?: true
    val parkName = d?.park?.name?.ifBlank { null } ?: user.name ?: "Your park"

    Column(Modifier.fillMaxSize().background(White).statusBarsPadding().verticalScroll(rememberScrollState())) {
        Box(Modifier.fillMaxWidth().height(804.dp).padding(horizontal = 20.dp)) {
            // Header
            InitialsAvatar(parkName, size = 46.dp, corner = 15.dp, fill = Yellow, textColor = Ink, modifier = Modifier.padding(top = 22.dp))
            Text(parkName, style = MaterialTheme.typography.titleLarge.copy(fontSize = 17.sp), maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 56.dp, end = 60.dp).paddingFromBaseline(top = 40.5.dp))
            d?.park?.badge?.let { badge ->
                Row(
                    Modifier.padding(start = 56.dp, top = 47.5.dp).height(19.dp).clip(CircleShape).background(Yellow).padding(start = 9.dp, end = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(TinIcons.Crown, contentDescription = null, tint = Ink, modifier = Modifier.size(11.dp))
                    Text(badge, style = badgeStyle, color = Ink)
                }
            }
            Box(
                Modifier.align(Alignment.TopEnd).padding(top = 24.dp).size(42.dp).clip(RoundedCornerShape(14.dp)).background(CardFill)
                    .border(1.dp, Line, RoundedCornerShape(14.dp)).clickable { soon("Notifications") },
                contentAlignment = Alignment.Center,
            ) {
                Icon(TinIcons.Bell, contentDescription = "Notifications", tint = Ink, modifier = Modifier.size(20.dp))
            }
            if ((d?.unreadNotifications ?: 0) > 0) {
                Box(Modifier.align(Alignment.TopEnd).padding(top = 31.5.dp, end = 8.5.dp).size(9.dp).clip(CircleShape).background(Danger))
            }

            // Accepting bookings (59 tall at y 82)
            Box(
                Modifier.padding(top = 82.dp).fillMaxWidth().height(59.dp).clip(RoundedCornerShape(18.dp))
                    .background(if (accepting) SuccessTint else CardFill)
                    .border(1.dp, if (accepting) SuccessTintEdge else Line, RoundedCornerShape(18.dp)).padding(horizontal = 15.dp),
            ) {
                Text(if (accepting) "Accepting bookings" else "Sales paused", style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.paddingFromBaseline(top = 27.dp))
                Text(if (accepting) "Passengers can reserve seats now" else "Passengers can't book until you turn this on",
                    style = small11, color = Muted, modifier = Modifier.paddingFromBaseline(top = 41.dp))
                AppToggle(accepting, { viewModel.setAccepting(it) }, modifier = Modifier.align(Alignment.CenterEnd))
            }

            // Today's numbers (170 × 81 cards at y 153 and 244)
            StatCard("Bookings today", d?.bookingsToday?.toString(), d?.bookingsThisHour?.let { "+$it this hour" }, 0.dp, 153.dp)
            StatCard("Seats filled", d?.seatsFilledPercent?.let { "$it%" }, d?.seatsTotal?.let { "of $it seats" }, 180.dp, 153.dp)
            StatCard("To collect at park", d?.toCollect?.let(::naira), "cash & transfer", 0.dp, 244.dp)
            StatCard(
                "Boarded",
                if (d?.boarded != null && d.boardingTotal != null) "${d.boarded} / ${d.boardingTotal}" else null,
                d?.departuresLeft?.let { "$it departures left" },
                180.dp,
                244.dp,
            )

            NextDepartureCard(d?.nextDeparture, Modifier.padding(top = 339.dp), onManifest = { soon("The manifest") }, onScan = { soon("Scanning tickets") })
            DemandCard(d, Modifier.padding(top = 548.dp)) { soon("Demand Radar") }

            SectionLabel("Quick actions", 669.dp)
            QuickAction("Add trip", TinIcons.Plus, 0.dp) { soon("Adding a trip") }
            QuickAction("Broadcast", TinIcons.Send, 89.5.dp) { soon("Broadcast") }
            QuickAction("Waitlist", TinIcons.Users, 179.dp) { soon("Waitlist") }
            QuickAction(if (accepting) "Pause sales" else "Resume sales", TinIcons.Lock, 268.5.dp) { viewModel.setAccepting(!accepting) }

            SectionLabel("Live bookings", 781.dp)
            Row(
                Modifier.align(Alignment.TopEnd).padding(top = 767.dp).height(19.dp).clip(CircleShape).background(SuccessBadgeFill).padding(start = 9.dp, end = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(Success))
                Text("Live", style = badgeStyle, color = SuccessBadgeText)
            }
        }

        Column(Modifier.padding(horizontal = 20.dp)) {
            val bookings = d?.liveBookings.orEmpty()
            if (bookings.isEmpty()) {
                Text("Bookings show here as passengers reserve seats.", style = small11, color = Muted, modifier = Modifier.padding(bottom = 16.dp))
            }
            bookings.forEachIndexed { i, booking -> LiveBookingRow(booking, first = i == 0) }
            d?.alert?.let { alert ->
                Box(
                    Modifier.padding(top = 13.dp, bottom = 24.dp).fillMaxWidth().height(59.dp).clip(RoundedCornerShape(18.dp)).background(DangerTint)
                        .border(1.dp, DangerTintEdge, RoundedCornerShape(18.dp)),
                ) {
                    Icon(TinIcons.Bell, contentDescription = null, tint = Danger, modifier = Modifier.padding(start = 15.dp, top = 19.5.dp).size(20.dp))
                    Text(alert.title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(start = 45.dp).paddingFromBaseline(top = 27.dp))
                    alert.detail?.let {
                        Text(it, style = small11, color = Muted, modifier = Modifier.padding(start = 45.dp).paddingFromBaseline(top = 41.dp))
                    }
                }
            }
        }
    }
}

private val small11: TextStyle
    @Composable get() = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Normal)

private val badgeStyle: TextStyle
    @Composable get() = MaterialTheme.typography.labelSmall

@Composable
private fun SectionLabel(text: String, baseline: Dp) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.6.sp), color = Muted,
        modifier = Modifier.paddingFromBaseline(top = baseline))
}

/** A number card at ([x], [y]) in the design (white, 170 × 81, r18, line). "—" until the API sends it. */
@Composable
private fun StatCard(label: String, value: String?, note: String?, x: Dp, y: Dp) {
    val shape = RoundedCornerShape(18.dp)
    Box(Modifier.padding(start = x, top = y).size(170.dp, 81.dp).clip(shape).background(White).border(1.dp, Line, shape).padding(horizontal = 13.dp)) {
        Text(label, style = small11, color = Muted, modifier = Modifier.paddingFromBaseline(top = 24.dp))
        Text(value ?: "—", style = MaterialTheme.typography.headlineSmall.copy(fontSize = 20.sp), modifier = Modifier.paddingFromBaseline(top = 49.dp))
        note?.let { Text(it, style = small11, color = Muted, modifier = Modifier.paddingFromBaseline(top = 65.dp)) }
    }
}

/** The next departure (design: ink 350 × 197, r20; coordinates from its top-left). */
@OptIn(ExperimentalTime::class)
@Composable
private fun NextDepartureCard(next: NextDeparture?, modifier: Modifier, onManifest: () -> Unit, onScan: () -> Unit) {
    var now by remember { mutableLongStateOf(Clock.System.now().toEpochMilliseconds()) }
    LaunchedEffect(next?.leavesAt) {
        while (next?.leavesAt != null) {
            now = Clock.System.now().toEpochMilliseconds()
            delay(1_000)
        }
    }
    val white11 = small11.copy(color = White)
    Box(modifier.fillMaxWidth().height(197.dp).clip(RoundedCornerShape(20.dp)).background(Ink).padding(horizontal = 16.dp)) {
        Box(Modifier.padding(top = 16.dp).height(19.dp).clip(CircleShape).background(Yellow).padding(horizontal = 9.dp), contentAlignment = Alignment.Center) {
            Text("NEXT DEPARTURE", style = badgeStyle, color = Ink)
        }
        if (next == null) {
            Text("No departures yet", style = MaterialTheme.typography.headlineSmall.copy(fontSize = 20.sp), color = White,
                modifier = Modifier.paddingFromBaseline(top = 67.5.dp))
            Text("Add your routes and times; the next bus out shows here.", style = white11, modifier = Modifier.paddingFromBaseline(top = 83.5.dp))
            return@Box
        }
        Text(listOfNotNull(next.bay, next.plate?.let { "Plate $it" }).joinToString(" · "), style = white11,
            modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = 29.5.dp))
        Text(next.route, style = MaterialTheme.typography.headlineSmall.copy(fontSize = 20.sp), color = White,
            modifier = Modifier.paddingFromBaseline(top = 67.5.dp))
        Text(listOfNotNull(next.time, next.vehicle).joinToString(" · "), style = white11, modifier = Modifier.paddingFromBaseline(top = 83.5.dp))
        Text("Leaves in", style = white11, modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = 56.dp))
        val left = next.leavesAt?.let { ((it - now) / 1000).coerceAtLeast(0) }
        Text(left?.let { "${(it / 60).toString().padStart(2, '0')}:${(it % 60).toString().padStart(2, '0')}" } ?: "—",
            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 24.sp, letterSpacing = 0.sp), color = Yellow,
            modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = 83.dp))
        Box(Modifier.padding(top = 101.dp).fillMaxWidth().height(8.dp).clip(CircleShape).background(InkTrack)) {
            val fraction = if (next.seats > 0) next.seatsBooked.toFloat() / next.seats else 0f
            Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(8.dp).clip(CircleShape).background(Yellow))
        }
        Text("${next.seatsBooked} of ${next.seats} seats booked", style = white11, modifier = Modifier.paddingFromBaseline(top = 126.dp))
        if (next.waitlist > 0) {
            Text("Waitlist: ${next.waitlist}", style = white11, modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = 126.dp))
        }
        Row(Modifier.padding(top = 141.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(12.dp)).background(Yellow).clickable(onClick = onManifest),
                contentAlignment = Alignment.Center,
            ) { Text("Open manifest", style = MaterialTheme.typography.labelLarge, color = Ink) }
            Row(
                Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(12.dp)).background(InkButton).clickable(onClick = onScan),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(TinIcons.Scan, contentDescription = null, tint = White, modifier = Modifier.size(16.dp))
                Text("Scan ticket", style = MaterialTheme.typography.labelLarge, color = White)
            }
        }
    }
}

/** Demand Radar (design: 350 × 89, r18, light yellow with a yellow edge; the figures in bold). */
@Composable
private fun DemandCard(d: ParkDashboard?, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Box(modifier.fillMaxWidth().height(89.dp).clip(shape).background(YellowTint).border(1.dp, YellowTintEdge, shape).clickable(onClick = onClick)) {
        Icon(TinIcons.Trend, contentDescription = null, tint = Ink, modifier = Modifier.padding(start = 15.dp, top = 15.dp).size(24.dp))
        Text("Demand Radar", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(start = 49.dp).paddingFromBaseline(top = 27.dp))
        val demand = d?.demand
        val body = buildAnnotatedString {
            if (demand == null) {
                append("See what passengers are searching for, and add trips where seats are short.")
            } else {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("${demand.searches} people") }
                append(" searched ${demand.route} for ${demand.day}. You only have ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("${demand.seatsLeft} seats") }
                append(" left. Add a bus and earn up to ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(naira(demand.potential)) }
                append(" more.")
            }
        }
        Text(body, style = small11.copy(lineHeight = 14.sp), color = Ink,
            modifier = Modifier.padding(start = 49.dp, end = 50.dp).paddingFromBaseline(top = 43.dp))
        Icon(TinIcons.ChevronRight, contentDescription = null, tint = Ink,
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 15.dp, end = 15.dp).size(18.dp))
    }
}

/** A quick action at x in the design (white 81.5 × 67, r18, line; 20 px icon; 11 px label). */
@Composable
private fun QuickAction(label: String, icon: ImageVector, x: Dp, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        Modifier.padding(start = x, top = 680.dp).size(81.5.dp, 67.dp).clip(shape).background(White).border(1.dp, Line, shape).clickable(onClick = onClick),
    ) {
        Icon(icon, contentDescription = null, tint = Ink, modifier = Modifier.align(Alignment.TopCenter).padding(top = 13.dp).size(20.dp))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp), color = Ink, textAlign = TextAlign.Center, maxLines = 1,
            modifier = Modifier.fillMaxWidth().paddingFromBaseline(top = 51.dp))
    }
}

/** A live booking (design: 57 pitch; 36 avatar r12 — the newest yellow, the rest ink; divider 46 below the top). */
@OptIn(ExperimentalTime::class)
@Composable
private fun LiveBookingRow(booking: LiveBooking, first: Boolean) {
    val now = remember { Clock.System.now().toEpochMilliseconds() }
    Box(Modifier.fillMaxWidth().height(57.dp)) {
        InitialsAvatar(booking.passengerName, size = 36.dp, corner = 12.dp, fill = if (first) Yellow else Ink, textColor = if (first) Ink else Yellow)
        Text(
            buildAnnotatedString {
                append(booking.passengerName)
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = Muted)) {
                    append("  booked ${booking.seats} seat${if (booking.seats == 1) "" else "s"}")
                }
            },
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            modifier = Modifier.padding(start = 46.dp, end = 70.dp).paddingFromBaseline(top = 15.5.dp),
        )
        Text(booking.trip, style = small11, color = Muted, maxLines = 1, modifier = Modifier.padding(start = 46.dp).paddingFromBaseline(top = 29.5.dp))
        booking.bookedAt?.let { at ->
            Text(ago(now - at), style = small11, color = Muted, modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = 22.dp))
        }
        Box(Modifier.padding(top = 46.dp).fillMaxWidth().height(1.dp).background(Line))
    }
}

/** 30_000 → "just now", 120_000 → "2 min ago", 7_200_000 → "2 h ago". */
fun ago(ms: Long): String {
    val min = ms / 60_000
    return when {
        min < 1 -> "just now"
        min < 60 -> "$min min ago"
        else -> "${min / 60} h ago"
    }
}
