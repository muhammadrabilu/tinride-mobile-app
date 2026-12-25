package com.tinride.ui.screens.driver

import com.tinride.shared.data.local.model.ratingText
import com.tinride.ui.screens.trip.TripDetailsScreenDestination

import com.tinride.data.repositories.DriverRepository
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.tinride.core.util.AppToast
import com.tinride.core.util.LightStatusBarIcons
import com.tinride.core.util.naira
import com.tinride.data.repositories.DriverWorkRepository
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.data.local.model.ActivityItem
import com.tinride.shared.data.local.model.DriverCommission
import com.tinride.shared.data.local.model.DriverEarnings
import com.tinride.shared.data.local.model.Vehicle
import com.tinride.shared.ui.component.AppButton
import com.tinride.shared.ui.component.BackButton
import com.tinride.shared.ui.component.BackButtonOn
import com.tinride.shared.ui.component.SegmentedTabs
import com.tinride.shared.ui.component.VehicleImage
import com.tinride.shared.ui.component.at
import com.tinride.shared.ui.component.baselineAt
import com.tinride.shared.ui.component.designBottom
import com.tinride.shared.ui.component.ds
import com.tinride.shared.ui.icon.TinIcons
import com.tinride.shared.ui.theme.CardFill
import com.tinride.shared.ui.theme.Danger
import com.tinride.shared.ui.theme.DisabledText
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.InkBarTrack
import com.tinride.shared.ui.theme.InkSegment
import com.tinride.shared.ui.theme.Line
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.MutedStrong
import com.tinride.shared.ui.theme.SuccessBadgeFill
import com.tinride.shared.ui.theme.SuccessBadgeText
import com.tinride.shared.ui.theme.UnavailableFill
import com.tinride.shared.ui.theme.UnavailableText
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow
import com.tinride.ui.TopLevelDestination
import com.tinride.ui.navigateToTab
import io.github.alexzhirkevich.qrose.rememberQrCodePainter
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.readBytes
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import org.koin.android.annotation.KoinViewModel
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

@KoinViewModel
class DriverWorkViewModel(private val work: DriverWorkRepository, private val driver: DriverRepository) : ViewModel() {
    /** On the trip screen: the driver's position keeps the passenger's map and ETA live. */
    fun reportLocation() {
        viewModelScope.launch { driver.reportLocation() }
    }

    val trips = work.trips
    val earnings = work.earnings
    val commission = work.commission
    val idCard = work.idCard
    val tools = work.tools
    val trip = work.trip
    val busy = work.busy
    fun loadTrips(filter: String) { viewModelScope.launch { work.loadTrips(filter) } }
    fun loadMoreTrips(filter: String) { viewModelScope.launch { work.loadMoreTrips(filter) } }
    suspend fun refreshTrips(filter: String) = work.loadTrips(filter)
    fun loadEarnings(period: String) { viewModelScope.launch { work.loadEarnings(period) } }
    fun loadCommission() { viewModelScope.launch { work.loadCommission() } }
    fun loadIdCard() { viewModelScope.launch { work.loadIdCard() } }
    fun loadTools(window: String) { viewModelScope.launch { work.loadTools(window) } }
    fun loadTrip() { viewModelScope.launch { work.loadTrip() } }
    suspend fun uploadReceipt(name: String, bytes: ByteArray) = work.uploadReceipt(name, bytes)
    suspend fun setServices(window: String, services: com.tinride.shared.data.local.model.DriverServices) = work.setServices(window, services)
    suspend fun step(id: String, verb: String, pin: String? = null) = work.step(id, verb, pin)
}

// ── 37 Trips ─────────────────────────────────────────────────────────────────────────────────────────────────────

private val TRIP_FILTERS = listOf("all" to "All", "completed" to "Completed", "cancelled" to "Cancelled")

/** Design 37 Trips (driver tab): this week after the 13 % fee, All / Completed / Cancelled, trips by day. */
@Composable
fun DriverTripsScreen(navController: NavController, viewModel: DriverWorkViewModel = koinViewModel()) {
    var filter by rememberSaveable { mutableStateOf("all") }
    val all by viewModel.trips.collectAsStateWithLifecycle()
    LaunchedEffect(filter) { viewModel.loadTrips(filter) }
    // Back from a trip (or the app): the list may have a new one
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) { viewModel.loadTrips(filter) }
    val state = all[filter]
    val data = (state as? UIResponse.Success)?.data ?: (all["all"] as? UIResponse.Success)?.data
    val scroll = rememberScrollState()
    // Near the end: the next 30
    LaunchedEffect(scroll.value >= scroll.maxValue - 600, filter, data?.items?.size) {
        if (scroll.maxValue > 0 && scroll.value >= scroll.maxValue - 600) viewModel.loadMoreTrips(filter)
    }
    var refreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    androidx.compose.material3.pulltorefresh.PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = { scope.launch { refreshing = true; viewModel.refreshTrips(filter); refreshing = false } },
        modifier = Modifier.fillMaxSize().background(White),
    ) {
    Column(Modifier.fillMaxSize().background(White).statusBarsPadding().verticalScroll(scroll).padding(horizontal = 20.dp)) {
        Box(Modifier.fillMaxWidth().height(65.dp)) {
            Text("Trips", style = ds(22f, 800, -0.5f), modifier = Modifier.baselineAt(baseline = 48.dp))
            Row(
                Modifier.align(Alignment.TopEnd).padding(top = 22.dp).height(35.dp).clip(CircleShape).background(White).border(1.dp, Line, CircleShape)
                    .clickable { navController.navigateToTab(TopLevelDestination.Earnings.route) }.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(TinIcons.Card, null, tint = Ink, modifier = Modifier.size(15.dp))
                Text("Earnings", style = ds(12f, 800))
            }
        }
        // This week (design: ink 350 × 131, r20)
        Box(Modifier.fillMaxWidth().height(131.dp).clip(RoundedCornerShape(20.dp)).background(Ink).padding(horizontal = 16.dp)) {
            Text("THIS WEEK · AFTER 13% FEE", style = ds(11f, 800, 0.5f), color = White, modifier = Modifier.baselineAt(baseline = 27.dp))
            Text(data?.weekKept?.let(::naira) ?: "—", style = ds(30f, 800, -1f), color = Yellow, modifier = Modifier.baselineAt(baseline = 62.dp))
            WeekStat("Trips", data?.weekTrips?.toString(), 0.dp)
            WeekStat("Distance", data?.weekDistanceKm?.let { "${oneDecimal(it)} km" }, 106.dp)
            WeekStat("Rating", data?.rating?.let { "${ratingText(it)} ★" }, 212.dp)
        }
        SegmentedTabs(TRIP_FILTERS.map { it.first }, filter, { filter = it }, label = { c -> TRIP_FILTERS.first { it.first == c }.second },
            modifier = Modifier.padding(top = 14.dp).fillMaxWidth(), height = 46.dp, radius = 14.dp)
        when (state) {
            is UIResponse.Error -> Text(state.error, style = ds(12f, 600), color = Danger, modifier = Modifier.padding(top = 20.dp))
            is UIResponse.Success -> {
                val items = state.data?.items.orEmpty()
                if (items.isEmpty()) Text("No trips here yet. Go online on Home to get requests.", style = ds(12f, 600), color = Muted, modifier = Modifier.padding(top = 20.dp))
                var last: LocalDate? = null
                items.forEach { item ->
                    val day = dayOf(item.at)
                    if (day != last) {
                        Text(dayLabel(day), style = ds(12f, 800, 0.6f), color = Muted,
                            modifier = Modifier.paddingFromBaseline(top = if (last == null) 24.dp else 28.dp, bottom = 11.dp))
                        last = day
                    } else Spacer(Modifier.height(8.dp))
                    TripCard(item) { navController.navigate(TripDetailsScreenDestination(item.id, driverSide = true)) }
                }
                if (state.data?.hasMore == true) Text("Loading more…", style = ds(12f, 600), color = Muted, modifier = Modifier.padding(top = 16.dp))
            }
            else -> Unit
        }
        Spacer(Modifier.height(24.dp))
    }
    }
}

@Composable
private fun WeekStat(label: String, value: String?, x: Dp) {
    Text(label, style = ds(11f, 400), color = White, modifier = Modifier.baselineAt(x = x, baseline = 90.dp))
    Text(value ?: "—", style = ds(18f, 800), color = White, modifier = Modifier.baselineAt(x = x, baseline = 111.dp))
}

/** A trip (design: 350 × 74, r18; 52 × 44 vehicle tile; fare and status on the right). */
@Composable
private fun TripCard(item: ActivityItem, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Box(Modifier.fillMaxWidth().height(74.dp).clip(shape).background(White).border(1.dp, Line, shape).clickable(onClick = onClick).padding(horizontal = 15.dp)) {
        Box(Modifier.at(y = 15.dp).size(52.dp, 44.dp).clip(RoundedCornerShape(13.dp)).background(CardFill), contentAlignment = Alignment.Center) {
            VehicleImage(item.vehicleType ?: Vehicle.KEKE, Modifier.size(42.dp, 25.dp), dark = false)
        }
        Text(item.title, style = ds(12f, 800), maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(end = 90.dp).baselineAt(x = 64.dp, baseline = 33.5.dp))
        Text(listOfNotNull(time(item.at), item.person, item.distanceKm?.let { "${oneDecimal(it)} km" }).joinToString(" · "),
            style = ds(11f, 400), color = Muted, maxLines = 1, modifier = Modifier.padding(end = 90.dp).baselineAt(x = 64.dp, baseline = 49.5.dp))
        Text(item.amount?.let(::naira) ?: "—", style = ds(14f, 800), modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = 32.5.dp))
        val cancelled = item.status?.uppercase() == "CANCELLED"
        Box(
            Modifier.align(Alignment.TopEnd).padding(top = 36.5.dp).height(19.dp).clip(CircleShape)
                .background(if (cancelled) UnavailableFill else SuccessBadgeFill).padding(horizontal = 9.dp),
            contentAlignment = Alignment.Center,
        ) { Text(if (cancelled) "Cancelled" else "Completed", style = ds(10.5f, 800), color = if (cancelled) UnavailableText else SuccessBadgeText) }
    }
}

// ── 39 Earnings ──────────────────────────────────────────────────────────────────────────────────────────────────

private val PERIODS = listOf("today" to "Today", "week" to "This week", "month" to "This month")

/** Design 39 My earnings (driver tab): ink header with Today / This week / month and what you kept; the sums; kept per day; unpaid commission. */
@Composable
fun DriverEarningsScreen(navController: NavController, viewModel: DriverWorkViewModel = koinViewModel()) {
    LightStatusBarIcons()
    var period by rememberSaveable { mutableStateOf("week") }
    val all by viewModel.earnings.collectAsStateWithLifecycle()
    LaunchedEffect(period) { viewModel.loadEarnings(period) }
    val state = all[period]
    val e = (state as? UIResponse.Success)?.data
    val month = monthName()

    Column(Modifier.fillMaxSize().background(White).verticalScroll(rememberScrollState())) {
        InkHeader(251.dp, "My earnings", onBack = { navController.navigateToTab(TopLevelDestination.Home.route) }) {
            Row(Modifier.at(y = 84.dp).fillMaxWidth().height(50.dp).clip(RoundedCornerShape(16.dp)).background(InkSegment).padding(5.dp)) {
                PERIODS.forEach { (code, label) ->
                    val on = code == period
                    Box(
                        Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(12.dp)).background(if (on) Yellow else Color.Transparent).clickable { period = code },
                        contentAlignment = Alignment.Center,
                    ) { Text(if (code == "month") month else label, style = ds(12f, 800), color = if (on) Ink else DisabledText) }
                }
            }
            Text(e?.label?.let { "You kept ($it)" } ?: "You kept", style = ds(12f, 700), color = DisabledText, modifier = Modifier.baselineAt(baseline = 158.dp))
            Text(e?.kept?.let(::naira) ?: "—", style = ds(42f, 800, -1.5f), color = Yellow, modifier = Modifier.baselineAt(baseline = 215.dp))
        }
        Column(Modifier.padding(horizontal = 24.dp)) {
            (state as? UIResponse.Error)?.let { Text(it.error, style = ds(12f, 600), color = Danger, modifier = Modifier.padding(top = 16.dp)) }
            e?.let { Sums(it) }
            if (!e?.days.isNullOrEmpty()) {
                Text("THIS WEEK · KEPT PER DAY", style = ds(12f, 800, 0.5f), color = MutedStrong, modifier = Modifier.paddingFromBaseline(top = 24.dp))
                DayBars(e!!.days)
            }
            e?.commissionOwed?.let { owed ->
                Row(
                    Modifier.padding(top = if (e.days.isEmpty()) 16.dp else 15.dp).fillMaxWidth().height(46.dp).clip(RoundedCornerShape(16.dp))
                        .background(Yellow).clickable { navController.navigate(CommissionScreenDestination) }.padding(horizontal = 15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Unpaid commission: ${naira(owed)} of ${naira(e.commissionLimit)}", style = ds(13f, 800), modifier = Modifier.weight(1f))
                    Text("›", style = ds(13f, 800))
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun monthName(): String {
    val m = com.tinride.core.util.now().month.name
    return m.take(1) + m.drop(1).lowercase()
}

/** Fares, commission, what you keep, jobs (design: card fill 342 × 118, r18). */
@Composable
private fun Sums(e: DriverEarnings) {
    val shape = RoundedCornerShape(18.dp)
    Box(Modifier.padding(top = 16.dp).fillMaxWidth().height(118.dp).clip(shape).background(CardFill).border(1.dp, Line, shape).padding(horizontal = 15.dp)) {
        SumRow("Total fares collected (cash)", naira(e.faresCollected), 26.dp)
        SumRow("Tin Ride commission 13%", "-" + naira(e.commission), 48.dp)
        Box(Modifier.at(y = 57.dp).fillMaxWidth().height(1.dp).background(Line))
        SumRow("You keep", naira(e.kept), 79.dp, big = true)
        SumRow("Trips and errands", e.jobs.toString(), 102.dp)
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.SumRow(label: String, value: String, baseline: Dp, big: Boolean = false) {
    Text(label, style = if (big) ds(15f, 800) else ds(13f, 600), color = if (big) Ink else MutedStrong, modifier = Modifier.baselineAt(baseline = baseline))
    Text(value, style = ds(if (big) 15f else 13f, 800), modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = baseline))
}

/** Bars 41 wide, 8 apart, up to 93 tall (top corners 8, bottom 4); today yellow, the rest ink at 85 %. */
@Composable
private fun DayBars(days: List<com.tinride.shared.data.local.model.DayKept>) {
    val max = days.maxOf { it.kept }.coerceAtLeast(1)
    Row(Modifier.padding(top = 22.dp).fillMaxWidth().height(118.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        days.forEach { day ->
            Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                Box(
                    Modifier.fillMaxWidth().height((93f * day.kept / max).coerceAtLeast(4f).dp)
                        .clip(RoundedCornerShape(8.dp, 8.dp, 4.dp, 4.dp)).background(if (day.today) Yellow else Ink.copy(alpha = 0.85f)),
                )
                Text(day.label, style = ds(11f, 700), color = MutedStrong, modifier = Modifier.paddingFromBaseline(top = 15.dp))
            }
        }
    }
}

// ── 40 Commission ────────────────────────────────────────────────────────────────────────────────────────────────

@Serializable
object CommissionScreenDestination

/**
 * Design 40 Commission: what's unpaid against the ₦5,000 flag limit, a warning, recent commission, how to pay
 * (bank transfer to the company), Upload payment receipt (an image or PDF, checked by Tin HQ).
 */
@Composable
fun CommissionScreen(navController: NavController, viewModel: DriverWorkViewModel = koinViewModel()) {
    LightStatusBarIcons()
    val state by viewModel.commission.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { viewModel.loadCommission() }
    val c = (state as? UIResponse.Success)?.data
    val picker = rememberFilePickerLauncher(type = FileKitType.File(listOf("jpg", "jpeg", "png", "pdf"))) { file ->
        file?.let {
            scope.launch {
                val bytes = it.readBytes()
                if (bytes.size > 10 * 1024 * 1024) { AppToast.showMessage("That file is over 10 MB. Choose a smaller one."); return@launch }
                viewModel.uploadReceipt(it.name, bytes)?.let { error -> AppToast.showMessage(error, isError = true) }
                    ?: AppToast.showMessage("Receipt sent. Tin HQ will check it and you'll get a notification.")
            }
        }
    }

    Column(Modifier.fillMaxSize().background(White)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            InkHeader(250.dp, "Commission", onBack = { navController.popBackStack() }) {
                Text("Unpaid commission (13% of fares)", style = ds(12f, 700), color = DisabledText, modifier = Modifier.baselineAt(baseline = 98.dp))
                Text(c?.owed?.let(::naira) ?: "—", style = ds(42f, 800, -1.5f), color = Yellow, modifier = Modifier.baselineAt(baseline = 157.dp))
                val fraction = c?.let { (it.owed.toFloat() / it.limit).coerceIn(0f, 1f) } ?: 0f
                Box(Modifier.at(y = 181.dp).fillMaxWidth().height(12.dp).clip(CircleShape).background(InkBarTrack)) {
                    Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().clip(CircleShape).background(if (fraction >= 1f) Danger else Yellow))
                }
                Text("₦0", style = ds(12f, 700), color = DisabledText, modifier = Modifier.baselineAt(baseline = 219.dp))
                Text("Flag limit ${naira(c?.limit ?: 5_000)}", style = ds(12f, 700), color = DisabledText,
                    modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = 219.dp))
            }
            Column(Modifier.padding(horizontal = 24.dp)) {
                (state as? UIResponse.Error)?.let { Text(it.error, style = ds(12f, 600), color = Danger, modifier = Modifier.padding(top = 16.dp)) }
                c?.let {
                    Commission(it)
                    // One receipt at a time: while Tin HQ checks it, there's nothing to upload
                    AppButton(
                        if (it.receiptPending) "Receipt sent" else "Upload payment receipt", height = 56.dp, radius = 18.dp,
                        textStyle = ds(16f, 800), loading = busy, enabled = !it.receiptPending,
                        modifier = Modifier.padding(top = 33.dp, bottom = if (it.receipts.isEmpty()) designBottom(28.dp) else 0.dp).fillMaxWidth(),
                    ) { picker.launch() }
                    if (it.receipts.isNotEmpty()) Receipts(it.receipts)
                }
            }
        }
    }
}

@Composable
private fun Commission(c: DriverCommission) {
    val flagged = c.flagged
    val shape = RoundedCornerShape(16.dp)
    val tint = if (flagged) Danger else Yellow
    Row(
        Modifier.padding(top = 16.dp).fillMaxWidth().clip(shape).background(tint.copy(alpha = 0.16f)).border(1.dp, tint, shape)
            .padding(start = 15.dp, end = 15.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(TinIcons.Warning, null, tint = Ink, modifier = Modifier.size(18.dp))
        Text(
            when {
                flagged && c.flaggedManually -> "Tin HQ flagged your account: ${c.flagReason ?: "call Tin HQ"}. Call Tin HQ to sort it out."
                flagged -> "Your account is flagged: you owe ${naira(c.owed)}. Pay and upload the receipt to get requests again."
                c.credit > 0 -> "You paid ${naira(c.credit)} ahead. It covers the commission of your next trips."
                else -> "You will be flagged when unpaid commission reaches ${naira(c.limit)}. ${naira((c.limit - c.owed).coerceAtLeast(0))} left."
            },
            style = ds(13f, 700, lineHeight = 17.6f), modifier = Modifier.padding(start = 14.dp, end = 30.dp),
        )
    }
    if (c.recent.isNotEmpty()) {
        Text("RECENT COMMISSION", style = ds(12f, 800, 0.5f), color = MutedStrong, modifier = Modifier.paddingFromBaseline(top = 24.dp))
        c.recent.forEachIndexed { i, line ->
            Box(Modifier.fillMaxWidth().height(if (i == 0) 67.dp else 53.dp)) {
                val top = if (i == 0) 39.5.dp else 25.5.dp
                Text(line.title, style = ds(14f, 700), modifier = Modifier.baselineAt(baseline = top))
                Text("Fare ${naira(line.fare)}", style = ds(11f, 600), color = MutedStrong, modifier = Modifier.baselineAt(baseline = top + 14.dp))
                Text(naira(line.commission), style = ds(14f, 700), modifier = Modifier.align(Alignment.TopEnd).padding(end = 4.dp).paddingFromBaseline(top = top + 7.dp))
                if (i < c.recent.lastIndex) Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(1.dp).background(Line))
            }
        }
    }
    val shape2 = RoundedCornerShape(16.dp)
    Column(Modifier.padding(top = 12.dp).fillMaxWidth().clip(shape2).background(CardFill).border(1.dp, Line, shape2).padding(start = 15.dp, end = 15.dp, bottom = 18.dp)) {
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Black, color = Ink)) { append("How to pay: ") }
                append("bank transfer to the company account, then upload your receipt. No in-app payments.")
            },
            style = ds(12f, 600, lineHeight = 18f), color = MutedStrong, modifier = Modifier.paddingFromBaseline(top = 26.dp),
        )
        Text(listOfNotNull(c.bankName, c.accountNumber).joinToString(" · ").ifEmpty { "Ask Tin HQ for the account" }, style = ds(13f, 800),
            modifier = Modifier.paddingFromBaseline(top = 25.dp))
        c.accountName?.let { Text(it, style = ds(12f, 600), color = MutedStrong, modifier = Modifier.paddingFromBaseline(top = 18.dp)) }
    }
    c.rejectedReason?.takeIf { !c.receiptPending }?.let {
        Text("Tin HQ couldn't accept your last receipt: $it Send it again.", style = ds(12f, 700, lineHeight = 17f), color = Danger,
            modifier = Modifier.fillMaxWidth().paddingFromBaseline(top = 28.dp))
    }
    if (c.receiptPending) {
        Text("Receipt sent · waiting for Tin HQ to check it", style = ds(12f, 700), color = MutedStrong, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().paddingFromBaseline(top = 28.dp, bottom = 0.dp))
    }
}

/** Tin Ride receipts for approved payments (not in the design): tap one to open its PDF, to keep or share. */
@Composable
private fun Receipts(receipts: List<com.tinride.shared.data.local.model.CommissionReceipt>) {
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    Text("YOUR RECEIPTS", style = ds(12f, 800, 0.5f), color = MutedStrong, modifier = Modifier.paddingFromBaseline(top = 32.dp))
    receipts.forEachIndexed { i, r ->
        Box(Modifier.fillMaxWidth().height(53.dp).clickable(enabled = r.url != null) { r.url?.let { runCatching { uri.openUri(it) } } }) {
            Text(r.number, style = ds(14f, 700), modifier = Modifier.baselineAt(baseline = 25.5.dp))
            Text(listOfNotNull(r.method, r.issuedAt?.let(::receiptDate)).joinToString(" · "), style = ds(11f, 600), color = MutedStrong,
                modifier = Modifier.baselineAt(baseline = 39.5.dp))
            Text(naira(r.amount), style = ds(14f, 700), color = if (r.amount < 0) Danger else Ink,
                modifier = Modifier.align(Alignment.TopEnd).padding(end = 4.dp).paddingFromBaseline(top = 32.5.dp))
            if (i < receipts.lastIndex) Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(1.dp).background(Line))
        }
    }
    Box(Modifier.padding(bottom = designBottom(28.dp)))
}

private fun receiptDate(iso: String): String? = runCatching {
    val d = Instant.parse(iso).toLocalDateTime(TimeZone.currentSystemDefault()).date
    "${d.day} ${d.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() }} ${d.year}"
}.getOrNull()

// ── 38 Driver ID ─────────────────────────────────────────────────────────────────────────────────────────────────

@Serializable
object DriverIdScreenDestination

/** Design 38 My Tin Ride ID: the yellow card with photo initials, ID number, the QR passengers scan, vehicle and plate. */
@Composable
fun DriverIdScreen(navController: NavController, viewModel: DriverWorkViewModel = koinViewModel()) {
    LightStatusBarIcons()
    val state by viewModel.idCard.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.loadIdCard() }
    val card = (state as? UIResponse.Success)?.data

    Column(Modifier.fillMaxSize().background(White).verticalScroll(rememberScrollState())) {
        Column(Modifier.fillMaxWidth().background(Ink)) {
            Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
            Box(Modifier.fillMaxWidth().height(92.dp).padding(horizontal = 24.dp)) {
                BackButton({ navController.popBackStack() }, on = BackButtonOn.Yellow, size = 44.dp, modifier = Modifier.at(y = 28.dp))
                Text("MY TIN RIDE ID", style = ds(13f, 800, 0.4f), color = Yellow, modifier = Modifier.baselineAt(x = 56.dp, baseline = 47.5.dp))
                Text("Show this to passengers when you arrive", style = ds(12f, 600), color = DisabledText, modifier = Modifier.baselineAt(x = 56.dp, baseline = 62.5.dp))
            }
        }
        (state as? UIResponse.Error)?.let { Text(it.error, style = ds(12f, 600), color = Danger, modifier = Modifier.padding(24.dp)) }
        card?.let { c ->
            Box(
                Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp).fillMaxWidth().height(436.dp)
                    .shadow(24.dp, RoundedCornerShape(28.dp), ambientColor = Yellow, spotColor = Yellow)
                    .clip(RoundedCornerShape(28.dp)).background(Yellow),
            ) {
              Box(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                Text("Tin", style = ds(18f, 800, -0.5f), modifier = Modifier.baselineAt(baseline = 38.dp))
                Box(Modifier.at(31.8.dp, 20.dp).height(22.dp).clip(RoundedCornerShape(6.dp)).background(Ink).padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
                    Text("Ride", style = ds(18f, 800, -0.5f), color = Yellow)
                }
                if (c.approved) {
                    Box(Modifier.align(Alignment.TopEnd).padding(top = 20.dp).height(22.dp).clip(RoundedCornerShape(10.dp)).background(Ink).padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center) { Text("APPROVED ✓", style = ds(11f, 800), color = Yellow) }
                }
                Box(Modifier.at(y = 54.dp).size(72.dp).clip(RoundedCornerShape(24.dp)).background(Ink), contentAlignment = Alignment.Center) {
                    Text(c.name.split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }, style = ds(30f, 800), color = Yellow)
                }
                Text(c.name, style = ds(21f, 800, -0.5f), maxLines = 1, modifier = Modifier.baselineAt(x = 86.dp, baseline = 90.dp))
                Text("ID ${c.idNumber}", style = ds(13f, 800), modifier = Modifier.baselineAt(x = 86.dp, baseline = 108.dp))
                Box(Modifier.align(Alignment.TopCenter).padding(top = 138.dp).size(186.dp).clip(RoundedCornerShape(14.dp)).background(White), contentAlignment = Alignment.Center) {
                    Image(rememberQrCodePainter(c.qr), contentDescription = "Your ID QR code", modifier = Modifier.size(170.dp))
                }
              }
                // The vehicle bar is wider than the rest: 8 from the card's edges
                Row(
                    Modifier.at(y = 336.dp).padding(horizontal = 8.dp).fillMaxWidth().height(54.dp).clip(RoundedCornerShape(16.dp)).background(Ink)
                        .padding(start = 12.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VehicleImage(Vehicle.from(c.vehicleType) ?: Vehicle.KEKE, Modifier.size(58.dp, 34.dp), dark = false)
                    Text(listOfNotNull(c.vehicle, c.plate?.let { "PLT $it" }).joinToString(" · "), style = ds(13f, 800), color = Yellow, modifier = Modifier.padding(start = 10.dp))
                }
                c.validUntil?.let {
                    Text("Valid until $it · Checked by Tin HQ", style = ds(11f, 700), textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().paddingFromBaseline(top = 413.dp))
                }
            }
            Text(
                "Passengers scan this QR in the Tin Ride app to confirm you are a real, approved driver before the ride starts.",
                style = ds(13f, 700, lineHeight = 18.2f), color = MutedStrong, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 50.dp).paddingFromBaseline(top = 28.dp, bottom = 24.dp),
            )
        }
    }
}

// ── shared ───────────────────────────────────────────────────────────────────────────────────────────────────────

/** Ink header with rounded bottom (r32) behind the status bar: back (yellow) and the yellow eyebrow, then [content]. */
@Composable
internal fun InkHeader(height: Dp, eyebrow: String, onBack: () -> Unit, content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)).background(Ink)) {
        Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
        Box(Modifier.fillMaxWidth().height(height).padding(horizontal = 24.dp)) {
            BackButton(onBack, on = BackButtonOn.Dark, size = 44.dp, modifier = Modifier.at(y = 28.dp))
            Text(eyebrow.uppercase(), style = ds(13f, 800, 0.4f), color = Yellow, modifier = Modifier.baselineAt(x = 56.dp, baseline = 55.dp))
            content()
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

private fun dayLabel(day: LocalDate): String =
    if (day == com.tinride.core.util.now().date) "TODAY" else "${day.dayOfWeek.name.take(3)} ${day.day} ${day.month.name.take(3)}"

internal fun oneDecimal(v: Double): String {
    val tenths = kotlin.math.round(v * 10).toLong()
    return "${tenths / 10}.${tenths % 10}"
}
