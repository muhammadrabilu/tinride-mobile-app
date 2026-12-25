package com.tinride.ui.screens.passenger

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.tinride.core.util.naira
import com.tinride.data.repositories.ActivityRepository
import com.tinride.data.repositories.RideRepository
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.data.local.model.ActivityItem
import com.tinride.shared.data.local.model.Ride
import com.tinride.shared.data.local.model.Vehicle
import com.tinride.shared.ui.component.SegmentedTabs
import com.tinride.shared.ui.component.VehicleImage
import com.tinride.shared.ui.component.baselineAt
import com.tinride.shared.ui.component.ds
import com.tinride.shared.ui.icon.TinIcons
import com.tinride.shared.ui.theme.CardFill
import com.tinride.shared.ui.theme.Danger
import com.tinride.shared.ui.theme.DangerBadgeFill
import com.tinride.shared.ui.theme.DangerBadgeText
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.Line
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.SuccessBadgeFill
import com.tinride.shared.ui.theme.SuccessBadgeText
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.WarningBadgeFill
import com.tinride.shared.ui.theme.WarningBadgeText
import com.tinride.shared.ui.theme.Yellow
import com.tinride.ui.TopLevelDestination
import com.tinride.ui.navigateToTab
import com.tinride.ui.screens.trip.TripScreenDestination
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.koin.android.annotation.KoinViewModel
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

@KoinViewModel
class ActivityViewModel(private val activity: ActivityRepository, private val rides: RideRepository) : ViewModel() {
    val items = activity.items
    val active = rides.active

    fun load(tab: String) {
        viewModelScope.launch { activity.load(tab) }
        viewModelScope.launch { rides.loadActive() }
    }

    fun loadMore(tab: String) {
        viewModelScope.launch { activity.loadMore(tab) }
    }

    suspend fun refresh(tab: String) {
        activity.load(tab)
        rides.loadActive()
    }
}

private val TABS = listOf("trips" to "Trips", "aika" to "Aika", "scheduled" to "Scheduled", "receipts" to "Receipts")

/**
 * Design 18 Activity (a passenger tab): title and "Book a park", Trips / Aika / Scheduled / Receipts, the ride in
 * progress, then the list grouped by day. Data: GET /activity?tab= (docs/api/activity.md).
 */
@Composable
fun ActivityScreen(navController: NavController, viewModel: ActivityViewModel = koinViewModel()) {
    var tab by rememberSaveable { mutableStateOf("trips") }
    val items by viewModel.items.collectAsStateWithLifecycle()
    val active by viewModel.active.collectAsStateWithLifecycle()
    LaunchedEffect(tab) { viewModel.load(tab) }
    // Back from a trip (or the app): the ride that just ended moves from "In progress" to the list
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) { viewModel.load(tab) }
    val state = items[tab]
    val scroll = rememberScrollState()
    val count = (state as? UIResponse.Success)?.data?.size
    // Near the end: the next 30
    LaunchedEffect(scroll.value >= scroll.maxValue - 600, tab, count) {
        if (scroll.maxValue > 0 && scroll.value >= scroll.maxValue - 600) viewModel.loadMore(tab)
    }
    var refreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    androidx.compose.material3.pulltorefresh.PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = { scope.launch { refreshing = true; viewModel.refresh(tab); refreshing = false } },
        modifier = Modifier.fillMaxSize().background(White),
    ) {
    Column(Modifier.fillMaxSize().background(White).statusBarsPadding().verticalScroll(scroll).padding(horizontal = 20.dp)) {
        Box(Modifier.fillMaxWidth().height(66.dp)) {
            Text("Activity", style = ds(22f, 800, -0.5f), modifier = Modifier.baselineAt(baseline = 48.5.dp))
            Row(
                Modifier.align(Alignment.TopEnd).padding(top = 22.dp).height(36.dp).clip(CircleShape).background(Yellow)
                    .clickable { navController.navigateToTab(TopLevelDestination.Travel.route) }.padding(horizontal = 15.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(TinIcons.Bus, contentDescription = null, tint = Ink, modifier = Modifier.size(16.dp))
                Text("Book a park", style = ds(12f, 800))
            }
        }
        SegmentedTabs(TABS.map { it.first }, tab, { tab = it }, label = { code -> TABS.first { it.first == code }.second }, height = 46.dp, radius = 14.dp)

        var top = 14.dp
        val ride = active
        if (tab == "trips" && ride != null) {
            InProgressCard(ride, Modifier.padding(top = 14.dp)) { navController.navigate(TripScreenDestination(ride.id)) }
            top = 0.dp
        }
        when (state) {
            is UIResponse.Error -> Text(state.error, style = ds(12f, 600), color = Danger, modifier = Modifier.padding(top = 24.dp))
            is UIResponse.Success -> {
                val list = state.data.orEmpty()
                if (list.isEmpty()) {
                    Text(EMPTY[tab] ?: "Nothing here yet.", style = ds(12f, 600), color = Muted, modifier = Modifier.padding(top = 24.dp))
                }
                var lastDay: LocalDate? = null
                list.forEach { item ->
                    val day = dayOf(item.at)
                    if (day != lastDay) {
                        // Design: the day label's baseline 26 below the card above (30 after the first), 11 above its card
                        Text(dayLabel(day), style = ds(12f, 800, 0.6f), color = Muted,
                            modifier = Modifier.paddingFromBaseline(top = if (lastDay == null) 26.dp + top else 30.dp, bottom = 11.dp))
                        lastDay = day
                    } else {
                        Spacer(Modifier.height(10.dp))
                    }
                    ActivityCard(item) {
                        if (tab == "trips") navController.navigate(com.tinride.ui.screens.trip.TripDetailsScreenDestination(item.id))
                    }
                }
            }
            else -> Unit
        }
        Spacer(Modifier.height(24.dp))
    }
    }
}

private val EMPTY = mapOf(
    "trips" to "Your rides will show here.",
    "aika" to "Errands run by an Aika will show here.",
    "scheduled" to "Rides you book for later will show here.",
    "receipts" to "Receipts for your rides will show here.",
)

/** The ride in progress (design: ink 350 × 94, r20). */
@Composable
private fun InProgressCard(ride: Ride, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.fillMaxWidth().height(94.dp).clip(RoundedCornerShape(20.dp)).background(Ink).clickable(onClick = onClick).padding(horizontal = 16.dp)) {
        Row(
            Modifier.padding(top = 16.dp).height(19.dp).clip(CircleShape).background(Yellow).padding(start = 9.dp, end = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(Ink))
            Text("IN PROGRESS", style = ds(10.5f, 800), color = Ink)
        }
        Text("Live trip", style = ds(11f, 400), color = White, modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = 29.5.dp))
        Text(listOfNotNull(ride.pickup?.name, ride.dropoff?.name).joinToString(" → "), style = ds(14f, 800), color = White, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(end = 30.dp).baselineAt(baseline = 59.dp))
        Text(
            listOfNotNull(ride.driver?.name, ride.vehicleType?.label, ride.driver?.plateNumber).joinToString(" · "),
            style = ds(11f, 400), color = White, modifier = Modifier.baselineAt(baseline = 75.dp),
        )
        Icon(TinIcons.ChevronRight, contentDescription = null, tint = Yellow, modifier = Modifier.align(Alignment.CenterEnd).size(18.dp))
    }
}

/** One activity (design: white 350 × 74, r18, line; 52 × 44 vehicle tile; amount and status on the right). */
@Composable
private fun ActivityCard(item: ActivityItem, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Box(Modifier.fillMaxWidth().height(74.dp).clip(shape).background(White).border(1.dp, Line, shape).clickable(onClick = onClick).padding(horizontal = 15.dp)) {
        Box(Modifier.padding(top = 15.dp).size(52.dp, 44.dp).clip(RoundedCornerShape(13.dp)).background(CardFill), contentAlignment = Alignment.Center) {
            VehicleImage(item.vehicleType ?: Vehicle.CAR, Modifier.size(width = 42.dp, height = 25.dp), dark = false)
        }
        Text(item.title, style = ds(12f, 800), maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 62.dp, end = 90.dp).baselineAt(baseline = 34.5.dp))
        Text(
            listOfNotNull(time(item.at), item.vehicleType?.label, item.distanceKm?.let { com.tinride.ui.screens.booking.km(it) }).joinToString(" · "),
            style = ds(11f, 400), color = Muted, maxLines = 1, modifier = Modifier.padding(start = 62.dp).baselineAt(baseline = 48.5.dp),
        )
        Text(item.amount?.let(::naira) ?: "—", style = ds(14f, 800), modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = 32.5.dp))
        val (label, fill, color) = when (item.status?.uppercase()) {
            "COMPLETED" -> Triple("Completed", SuccessBadgeFill, SuccessBadgeText)
            "CANCELLED" -> Triple("Cancelled", DangerBadgeFill, DangerBadgeText)
            "SCHEDULED" -> Triple("Scheduled", WarningBadgeFill, WarningBadgeText)
            "IN_PROGRESS" -> Triple("In progress", WarningBadgeFill, WarningBadgeText)
            else -> Triple(item.status?.lowercase()?.replaceFirstChar(Char::uppercase) ?: "", SuccessBadgeFill, SuccessBadgeText)
        }
        if (label.isNotEmpty()) {
            Box(Modifier.align(Alignment.TopEnd).padding(top = 36.5.dp).height(19.dp).clip(CircleShape).background(fill).padding(horizontal = 9.dp),
                contentAlignment = Alignment.Center) { Text(label, style = ds(10.5f, 800), color = color) }
        }
    }
}

@OptIn(ExperimentalTime::class)
private fun dayOf(at: Long): LocalDate = Instant.fromEpochMilliseconds(at).toLocalDateTime(TimeZone.currentSystemDefault()).date

@OptIn(ExperimentalTime::class)
private fun time(at: Long): String {
    val t = Instant.fromEpochMilliseconds(at).toLocalDateTime(TimeZone.currentSystemDefault())
    val h = if (t.hour % 12 == 0) 12 else t.hour % 12
    return "$h:${t.minute.toString().padStart(2, '0')} ${if (t.hour < 12) "AM" else "PM"}"
}

/** "TODAY", or "SUN 29 NOV". */
private fun dayLabel(day: LocalDate): String {
    if (day == com.tinride.core.util.now().date) return "TODAY"
    val dow = day.dayOfWeek.name.take(3)
    val month = day.month.name.take(3)
    return "$dow ${day.day} $month"
}
