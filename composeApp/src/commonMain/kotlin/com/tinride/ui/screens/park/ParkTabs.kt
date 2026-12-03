package com.tinride.ui.screens.park

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.tinride.core.util.AppToast
import com.tinride.core.util.naira
import com.tinride.core.util.now
import com.tinride.data.repositories.ParkWorkRepository
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.data.local.model.ApplyFare
import com.tinride.shared.data.local.model.MissedDemand
import com.tinride.shared.data.local.model.NewDeparture
import com.tinride.shared.data.local.model.ParkDemand
import com.tinride.shared.data.local.model.ParkDeparture
import com.tinride.shared.data.local.model.ParkRoute
import com.tinride.shared.ui.component.AppToggle
import com.tinride.shared.ui.component.at
import com.tinride.shared.ui.component.baselineAt
import com.tinride.shared.ui.component.ds
import com.tinride.shared.ui.icon.TinIcons
import com.tinride.shared.ui.theme.CardFill
import com.tinride.shared.ui.theme.Danger
import com.tinride.shared.ui.theme.DisabledFill
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.Line
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.SuccessBadgeFill
import com.tinride.shared.ui.theme.SuccessBadgeText
import com.tinride.shared.ui.theme.WarningBadgeText
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow
import com.tinride.shared.ui.theme.YellowNote
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import org.koin.android.annotation.KoinViewModel
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.roundToLong

@KoinViewModel
class ParkWorkViewModel(private val park: ParkWorkRepository) : ViewModel() {
    val departures = park.departures
    val demand = park.demand
    val routes = park.routes
    val busy = park.busy
    fun loadDepartures(date: String) { viewModelScope.launch { park.loadDepartures(date) } }
    fun loadDemand() { viewModelScope.launch { park.loadDemand() } }
    fun loadRoutes() { viewModelScope.launch { park.loadRoutes() } }
    /** Runs [call] and shows its error, or [done] when it worked. */
    fun run(done: String?, call: suspend ParkWorkRepository.() -> String?) {
        viewModelScope.launch { park.call()?.let { AppToast.showMessage(it, isError = true) } ?: done?.let { AppToast.showMessage(it) } }
    }
}

/** Page title and the yellow + (designs 13, 15). */
@Composable
private fun TitleBar(title: String, addLabel: String, onAdd: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(64.dp)) {
        Text(title, style = ds(22f, 800, -0.5f), modifier = Modifier.baselineAt(baseline = 51.5.dp))
        Box(
            Modifier.align(Alignment.TopEnd).padding(top = 22.dp).size(42.dp).clip(RoundedCornerShape(14.dp)).background(Yellow).clickable(onClick = onAdd),
            contentAlignment = Alignment.Center,
        ) { Icon(TinIcons.Plus, contentDescription = addLabel, tint = Ink, modifier = Modifier.size(20.dp)) }
    }
}

@Composable
private fun Label(text: String, top: Dp, bottom: Dp = 11.dp) {
    Text(text.uppercase(), style = ds(12f, 800, 0.6f), color = Muted, modifier = Modifier.paddingFromBaseline(top = top, bottom = bottom))
}

@Composable
private fun Problem(text: String) = Text(text, style = ds(12f, 600), color = Danger, modifier = Modifier.padding(vertical = 12.dp))

// ── 13 Departures ────────────────────────────────────────────────────────────────────────────────────────────────

/** Design 13 Departures (park tab): days, then each departure with its seats, money expected and boarded. */
@Composable
fun ParkDeparturesScreen(navController: NavController, viewModel: ParkWorkViewModel = koinViewModel()) {
    val today = remember { now().date }
    var date by rememberSaveable { mutableStateOf(today.toString()) }
    val all by viewModel.departures.collectAsStateWithLifecycle()
    val routes by viewModel.routes.collectAsStateWithLifecycle()
    var adding by remember { mutableStateOf(false) }
    LaunchedEffect(date) { viewModel.loadDepartures(date) }
    LaunchedEffect(Unit) { viewModel.loadRoutes() }

    Column(Modifier.fillMaxSize().background(White).statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        TitleBar("Departures", "Add a departure") { adding = true }
        Row(Modifier.padding(top = 8.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (0..6).forEach { offset ->
                val day = today.plus(DatePeriod(days = offset))
                val on = day.toString() == date
                Box(
                    Modifier.height(33.dp).clip(CircleShape).background(if (on) Yellow else White).border(1.dp, if (on) Yellow else Line, CircleShape)
                        .clickable { date = day.toString() }.padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(when (offset) { 0 -> "Today"; 1 -> "Tomorrow"; else -> shortDay(day) }, style = ds(12f, 800)) }
            }
        }
        Spacer(Modifier.height(16.dp))
        when (val state = all[date]) {
            is UIResponse.Error -> Problem(state.error)
            is UIResponse.Success -> {
                val list = state.data.orEmpty()
                if (list.isEmpty()) Text("No departures this day. Tap + to add one.", style = ds(12f, 600), color = Muted, modifier = Modifier.padding(vertical = 12.dp))
                list.forEach { DepartureCard(it) }
            }
            else -> Unit
        }
        Spacer(Modifier.height(24.dp))
    }

    if (adding) {
        val list = (routes as? UIResponse.Success)?.data.orEmpty().filter { it.active }
        AddDepartureDialog(list, onDismiss = { adding = false }) { routeId, time, plate, driver, seats ->
            adding = false
            viewModel.run("Departure added.") { addDeparture(NewDeparture(routeId, date, time, plate, driver, seats)) }
        }
    }
}

/** A departure (design: 350 × 105, r18): time, route, plate and driver, status; seats bar; expected and boarded. */
@Composable
private fun DepartureCard(d: ParkDeparture) {
    val shape = RoundedCornerShape(18.dp)
    Box(Modifier.padding(bottom = 10.dp).fillMaxWidth().height(105.dp).clip(shape).background(White).border(1.dp, Line, shape).padding(horizontal = 15.dp)) {
        Row(Modifier.paddingFromBaseline(top = 36.5.dp)) {
            Text(d.time, style = ds(16f, 800), modifier = Modifier.alignByBaseline())
            Text(" ${d.period}", style = ds(11f, 800), modifier = Modifier.alignByBaseline())
        }
        Text(d.route, style = ds(14f, 800), maxLines = 1, modifier = Modifier.padding(end = 90.dp).baselineAt(x = 84.dp, baseline = 29.dp))
        Text(listOfNotNull(d.plate, d.driver).joinToString(" · "), style = ds(11f, 400), color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(end = 90.dp).baselineAt(x = 84.dp, baseline = 43.dp))
        val (label, fill, color) = when (d.status.uppercase()) {
            "DEPARTED" -> Triple("Departed", DisabledFill, Ink)
            "BOARDING" -> Triple("Boarding", Yellow, Ink)
            else -> Triple("Scheduled", SuccessBadgeFill, SuccessBadgeText)
        }
        Box(Modifier.align(Alignment.TopEnd).padding(top = 21.dp).height(19.dp).clip(CircleShape).background(fill).padding(horizontal = 9.dp), contentAlignment = Alignment.Center) {
            Text(label, style = ds(10.5f, 800), color = color)
        }
        val fraction = if (d.seats > 0) d.seatsBooked.toFloat() / d.seats else 0f
        Box(Modifier.at(y = 59.dp).width(232.dp).height(8.dp).clip(CircleShape).background(Line)) {
            Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().clip(CircleShape).background(Yellow))
        }
        Text("${d.seatsBooked}/${d.seats} seats", style = ds(11f, 800), modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = 67.dp))
        Text("${naira(d.expected)} expected", style = ds(11f, 400), color = Muted, modifier = Modifier.baselineAt(baseline = 87.dp))
        Text("${d.boarded} boarded", style = ds(11f, 400), color = Muted, modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = 87.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddDepartureDialog(routes: List<ParkRoute>, onDismiss: () -> Unit, onAdd: (String, String, String, String, Int) -> Unit) {
    var routeId by remember { mutableStateOf(routes.firstOrNull()?.id) }
    var plate by remember { mutableStateOf("") }
    var driver by remember { mutableStateOf("") }
    var seats by remember { mutableStateOf("18") }
    val time = rememberTimePickerState(initialHour = 8, initialMinute = 0, is24Hour = false)
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = White,
        title = { Text("Add a departure", style = ds(16f, 800)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (routes.isEmpty()) Text("Add a route in Routes first.", style = ds(13f, 600), color = Muted)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    routes.forEach { r ->
                        val on = r.id == routeId
                        Box(Modifier.height(33.dp).clip(CircleShape).background(if (on) Yellow else White).border(1.dp, if (on) Yellow else Line, CircleShape)
                            .clickable { routeId = r.id }.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) { Text(r.name, style = ds(12f, 800)) }
                    }
                }
                TimePicker(state = time)
                OutlinedTextField(plate, { plate = it.uppercase().take(12) }, label = { Text("Plate", style = ds(12f, 600)) }, singleLine = true)
                OutlinedTextField(driver, { driver = it.take(40) }, label = { Text("Driver", style = ds(12f, 600)) }, singleLine = true)
                OutlinedTextField(seats, { seats = it.filter(Char::isDigit).take(2) }, label = { Text("Seats", style = ds(12f, 600)) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
        },
        confirmButton = {
            TextButton(
                enabled = routeId != null && plate.isNotBlank() && driver.isNotBlank() && (seats.toIntOrNull() ?: 0) > 0,
                onClick = { onAdd(routeId!!, clock(time.hour, time.minute), plate.trim(), driver.trim(), seats.toInt()) },
            ) { Text("Add", style = ds(13f, 800), color = Ink) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", style = ds(13f, 800), color = Ink) } },
    )
}

// ── 14 Demand radar ──────────────────────────────────────────────────────────────────────────────────────────────

/** Design 14 Demand radar (park tab): searches per day, demand you're missing, smart pricing, how you compare, peak season. */
@Composable
fun ParkDemandScreen(navController: NavController, viewModel: ParkWorkViewModel = koinViewModel()) {
    val state by viewModel.demand.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.loadDemand() }
    val d = (state as? UIResponse.Success)?.data

    Column(Modifier.fillMaxSize().background(White).statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Box(Modifier.fillMaxWidth()) {
            Text("Demand radar", style = ds(22f, 800, -0.5f), modifier = Modifier.baselineAt(baseline = 44.dp))
            Row(
                Modifier.align(Alignment.TopEnd).padding(top = 26.dp).height(19.dp).clip(CircleShape).background(Ink).padding(start = 9.dp, end = 10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(TinIcons.Trend, null, tint = Yellow, modifier = Modifier.size(12.dp))
                Text("LIVE", style = ds(10.5f, 800), color = Yellow)
            }
        }
        Text("See what passengers are searching for — before you lose them to another park.", style = ds(12f, 400, lineHeight = 15f), color = Muted,
            modifier = Modifier.padding(end = 30.dp).paddingFromBaseline(top = 16.dp, bottom = 15.dp))
        (state as? UIResponse.Error)?.let { Problem(it.error) }
        d?.let { Demand(it, viewModel) }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun Demand(d: ParkDemand, viewModel: ParkWorkViewModel) {
    val card = RoundedCornerShape(18.dp)
    // Searches per day (design: 350 × 171; bars 38.8 wide, 8 apart, up to 70 tall; the busiest yellow)
    Box(Modifier.fillMaxWidth().height(171.dp).clip(card).background(White).border(1.dp, Line, card).padding(horizontal = 15.dp)) {
        Text("Searches · ${d.route}", style = ds(14f, 800), modifier = Modifier.baselineAt(baseline = 30.dp))
        d.growthPercent?.let {
            Box(Modifier.align(Alignment.TopEnd).padding(top = 15.dp).height(19.dp).clip(CircleShape).background(SuccessBadgeFill).padding(horizontal = 9.dp),
                contentAlignment = Alignment.Center) { Text("${if (it >= 0) "+" else ""}$it% vs last week", style = ds(10.5f, 800), color = SuccessBadgeText) }
        }
        val max = d.days.maxOfOrNull { it.searches }?.coerceAtLeast(1) ?: 1
        Row(Modifier.at(y = 45.dp).fillMaxWidth().height(126.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            d.days.forEach { day ->
                Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                    val h = 70f * day.searches / max
                    Text("${day.searches}", style = ds(11f, 800), modifier = Modifier.paddingFromBaseline(bottom = 6.dp))
                    Box(Modifier.fillMaxWidth().height(h.coerceAtLeast(4f).dp).clip(RoundedCornerShape(8.dp, 8.dp, 4.dp, 4.dp))
                        .background(if (day.searches == max) Yellow else Line))
                    Text(day.label, style = ds(11f, 400), color = Muted, modifier = Modifier.paddingFromBaseline(top = 15.dp, bottom = 21.dp))
                }
            }
        }
    }
    if (d.missing.isNotEmpty()) {
        Label("Demand you are missing", top = 32.dp)
        d.missing.forEach { m -> MissedCard(m) { viewModel.run("Sent. Tin Ride will help you set it up.") { demandAction(m.id, m.action) } } }
    }
    d.pricing?.let { p ->
        Label("Smart pricing", top = 22.dp)
        var price by rememberSaveable(p.suggested) { mutableLongStateOf(p.suggested) }
        Box(Modifier.fillMaxWidth().height(313.dp).clip(card).background(White).border(1.dp, Line, card).padding(horizontal = 15.dp)) {
            Text("${p.day} · ${p.route}", style = ds(11f, 400), color = Muted, modifier = Modifier.baselineAt(baseline = 26.dp))
            // As on the design: "per" beside the price, "seat" on the line below
            Row(Modifier.paddingFromBaseline(top = 55.dp)) {
                Text(naira(price), style = ds(26f, 800), modifier = Modifier.alignByBaseline())
                Text("   per", style = ds(12f, 600), color = Muted, modifier = Modifier.alignByBaseline())
            }
            Text("seat", style = ds(12f, 600), color = Muted, modifier = Modifier.baselineAt(baseline = 87.dp))
            Row(
                Modifier.align(Alignment.TopEnd).padding(top = 38.dp).width(137.dp).height(32.dp).clip(CircleShape).background(Yellow).clickable { price = p.suggested }
                    .padding(start = 10.dp, end = 14.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(TinIcons.Bolt, null, tint = Ink, modifier = Modifier.size(13.dp))
                Column {
                    Text("Suggested", style = ds(10.5f, 800, lineHeight = 13f))
                    Text(naira(p.suggested), style = ds(10.5f, 800, lineHeight = 13f))
                }
            }
            PriceSlider(price, p.min, p.max, Modifier.at(y = 107.dp)) { price = it }
            Text(naira(p.min), style = ds(11f, 400), color = Muted, modifier = Modifier.baselineAt(baseline = 138.dp))
            Text(naira(p.max), style = ds(11f, 400), color = Muted, modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = 138.dp))
            Row(Modifier.at(y = 151.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Stat("Expected full", p.expectedFullPercent?.let { "$it%" } ?: "—", WarningBadgeText)
                Stat("Revenue" + (p.revenueNote?.let { " ($it)" } ?: ""), p.revenue?.let(::naira) ?: "—", Ink)
            }
            p.why?.let {
                Text("Why: $it", style = ds(11f, 400, lineHeight = 14f), color = Muted, maxLines = 2, modifier = Modifier.baselineAt(baseline = 231.dp))
            }
            DarkButton("Apply ${naira(price)} to ${p.day}", Modifier.at(y = 258.dp)) {
                viewModel.run("${naira(price)} now shows on ${p.day}.") { applyFare(ApplyFare(p.route, p.day, price)) }
            }
        }
    }
    d.compare?.let { c ->
        Label("How you compare on ${d.route}", top = 32.dp)
        Box(Modifier.fillMaxWidth().height(193.dp).clip(card).background(White).border(1.dp, Line, card).padding(horizontal = 15.dp)) {
            listOf("Cheapest park" to c.cheapest, "Average fare" to c.average, "Your fare" to c.yours, "Most expensive" to c.highest).forEachIndexed { i, (label, value) ->
                val base = (35 + 32 * i).dp
                Text(label, style = ds(12f, if (label == "Your fare") 800 else 400), color = if (label == "Your fare") Ink else Muted, modifier = Modifier.baselineAt(baseline = base))
                Text(naira(value), style = ds(14f, 800), modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = base + 1.dp))
                if (i < 3) Box(Modifier.at(y = (46 + 32 * i).dp).fillMaxWidth().height(1.dp).background(Line))
            }
            c.rankTitle?.let { title ->
                Icon(TinIcons.Crown, null, tint = Yellow, modifier = Modifier.at(y = 151.dp).size(14.dp))
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(title) }
                        c.rankDetail?.let { append(" · $it") }
                    },
                    style = ds(11f, 400, lineHeight = 14f), modifier = Modifier.padding(end = 10.dp).baselineAt(x = 26.dp, baseline = 161.dp),
                )
            }
        }
    }
    d.alert?.let { a ->
        Label("Peak season alert", top = 32.dp)
        Box(Modifier.fillMaxWidth().height(131.dp).clip(RoundedCornerShape(20.dp)).background(Ink).padding(horizontal = 16.dp)) {
            Icon(TinIcons.Calendar, null, tint = Yellow, modifier = Modifier.at(y = 18.dp).size(22.dp))
            Text(a.title, style = ds(14f, 800), color = White, modifier = Modifier.baselineAt(x = 34.dp, baseline = 30.dp))
            Text(a.detail, style = ds(11f, 400, lineHeight = 14f), color = White, maxLines = 2, modifier = Modifier.baselineAt(x = 34.dp, baseline = 46.dp))
            Box(
                Modifier.at(y = 75.dp).fillMaxWidth().height(40.dp).clip(RoundedCornerShape(12.dp)).background(Yellow)
                    .clickable { viewModel.run("Sent. Tin Ride will open early sales with you.") { demandAction("peak", "EARLY_SALES") } },
                contentAlignment = Alignment.Center,
            ) { Text(a.action, style = ds(13f, 800)) }
        }
    }
}

/** Missed demand (design: 350 × 111, r18): what, how many searched, potential, and the action. */
@Composable
private fun MissedCard(m: MissedDemand, onAction: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Box(Modifier.padding(bottom = 10.dp).fillMaxWidth().height(111.dp).clip(shape).background(White).border(1.dp, Line, shape).padding(horizontal = 15.dp)) {
        Text(m.title, style = ds(14f, 800), modifier = Modifier.baselineAt(baseline = 29.dp))
        Text(m.detail, style = ds(11f, 400), color = Muted, modifier = Modifier.baselineAt(baseline = 43.dp))
        Text("Potential", style = ds(11f, 400), color = Muted, modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = 26.dp))
        Text("+${naira(m.potential)}", style = ds(14f, 800), color = SuccessBadgeText, modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = 43.dp))
        DarkButton(m.actionLabel, Modifier.at(y = 56.dp), onClick = onAction)
    }
}

@Composable
private fun DarkButton(text: String, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.fillMaxWidth().height(40.dp).clip(RoundedCornerShape(12.dp)).background(Ink).clickable(onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(TinIcons.Bolt, null, tint = Yellow, modifier = Modifier.size(14.dp))
        Text(text, style = ds(13f, 800), color = Yellow)
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.Stat(label: String, value: String, color: Color) {
    Column(Modifier.weight(1f).height(61.dp).clip(RoundedCornerShape(18.dp)).background(CardFill), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = ds(11f, 400), color = Muted, modifier = Modifier.paddingFromBaseline(top = 22.dp))
        Text(value, style = ds(20f, 800), color = color, modifier = Modifier.paddingFromBaseline(top = 19.dp))
    }
}

/** The fare slider (design: track 6 tall, ink fill, 16 knob), in ₦500 steps between [min] and [max]. */
@Composable
private fun PriceSlider(value: Long, min: Long, max: Long, modifier: Modifier, onChange: (Long) -> Unit) {
    BoxWithConstraints(modifier.fillMaxWidth().height(16.dp)) {
        val width = constraints.maxWidth.toFloat()
        val span = (max - min).coerceAtLeast(1)
        fun valueAt(x: Float) = (min + (x / width).coerceIn(0f, 1f) * span).let { (it / 500.0).roundToLong() * 500 }.coerceIn(min, max)
        val fraction = ((value - min).toFloat() / span).coerceIn(0f, 1f)
        val knob = maxWidth * fraction - 8.dp
        Box(
            Modifier.fillMaxSize()
                .pointerInput(min, max, width) { detectTapGestures { onChange(valueAt(it.x)) } }
                .pointerInput(min, max, width) { detectHorizontalDragGestures { change, _ -> onChange(valueAt(change.position.x)) } },
        ) {
            Box(Modifier.align(Alignment.CenterStart).fillMaxWidth().height(6.dp).clip(CircleShape).background(Line))
            Box(Modifier.align(Alignment.CenterStart).fillMaxWidth(fraction).height(6.dp).clip(CircleShape).background(Ink))
            Box(Modifier.offset(x = knob).size(16.dp).clip(CircleShape).background(Ink))
        }
    }
}

// ── 15 Routes & fares ────────────────────────────────────────────────────────────────────────────────────────────

/** Design 15 Routes & fares (park tab): each route on or off, its fare per seat (± ₦500), and its times. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ParkRoutesScreen(navController: NavController, viewModel: ParkWorkViewModel = koinViewModel()) {
    val state by viewModel.routes.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.loadRoutes() }
    var timeFor by remember { mutableStateOf<ParkRoute?>(null) }
    var adding by remember { mutableStateOf(false) }
    val save = { r: ParkRoute -> viewModel.run(null) { saveRoute(r) } }

    Column(Modifier.fillMaxSize().background(White).statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        TitleBar("Routes & fares", "Add a route") { adding = true }
        Text("What passengers see when they search. Changes go live instantly.", style = ds(12f, 400, lineHeight = 15f), color = Muted,
            modifier = Modifier.padding(end = 20.dp).paddingFromBaseline(top = 18.dp, bottom = 11.dp))
        when (val s = state) {
            is UIResponse.Error -> Problem(s.error)
            is UIResponse.Success -> s.data.orEmpty().forEach { r -> RouteCard(r, save, onAddTime = { timeFor = r }) }
            else -> Unit
        }
        Spacer(Modifier.height(24.dp))
    }

    timeFor?.let { r -> TimeDialog(onDismiss = { timeFor = null }) { t -> timeFor = null; if (t !in r.times) save(r.copy(times = (r.times + t).sortedBy(::minutesOf))) } }
    if (adding) AddRouteDialog(onDismiss = { adding = false }) { name, fare ->
        adding = false
        viewModel.run("Route added. Add its times below.") { addRoute(ParkRoute(name = name, fare = fare)) }
    }
}

/** A route (design: 350 wide, r18): bus tile, route, distance and time, switch; fare with − and +; time chips and "+ Time". */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RouteCard(r: ParkRoute, save: (ParkRoute) -> Unit, onAddTime: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(Modifier.padding(bottom = 10.dp).fillMaxWidth().clip(shape).background(White).border(1.dp, Line, shape).padding(start = 15.dp, end = 15.dp, bottom = 15.dp)) {
        Box(Modifier.fillMaxWidth().height(52.dp)) {
            Box(Modifier.at(y = 15.dp).size(40.dp).clip(RoundedCornerShape(13.dp)).background(YellowNote), contentAlignment = Alignment.Center) {
                Icon(TinIcons.Bus, null, tint = Ink, modifier = Modifier.size(20.dp))
            }
            Text(r.name, style = ds(14f, 800), modifier = Modifier.baselineAt(x = 50.dp, baseline = 33.5.dp))
            Text(listOfNotNull(r.distanceKm?.let { "$it km" }, r.duration).joinToString(" · "), style = ds(11f, 400), color = Muted,
                modifier = Modifier.baselineAt(x = 50.dp, baseline = 47.5.dp))
            AppToggle(r.active, { save(r.copy(active = it)) }, modifier = Modifier.align(Alignment.TopEnd).padding(top = 21.dp))
        }
        Box(Modifier.alpha(if (r.active) 1f else 0.45f)) {
            Box(Modifier.fillMaxWidth().height(57.dp)) {
                Text("Fare per seat", style = ds(12f, 800), color = Muted, modifier = Modifier.baselineAt(baseline = 36.5.dp))
                Stepper("−", Modifier.at(x = 148.dp, y = 15.dp), enabled = r.fare > 500) { save(r.copy(fare = r.fare - 500)) }
                Box(Modifier.at(x = 182.dp).width(104.dp), contentAlignment = Alignment.TopCenter) {
                    Text(naira(r.fare), style = ds(16f, 800), modifier = Modifier.paddingFromBaseline(top = 38.dp))
                }
                Stepper("+", Modifier.align(Alignment.TopEnd).padding(top = 15.dp)) { save(r.copy(fare = r.fare + 500)) }
            }
        }
        FlowRow(Modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            r.times.forEach { t ->
                TimeChip(t, TinIcons.ClockSmall, DisabledFill) { save(r.copy(times = r.times - t)) }
            }
            TimeChip("Time", TinIcons.Plus, Yellow, onClick = onAddTime)
        }
    }
}

@Composable
private fun Stepper(sign: String, modifier: Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Box(modifier.size(34.dp).clip(RoundedCornerShape(14.dp)).background(CardFill).border(1.dp, Line, RoundedCornerShape(14.dp)).clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center) { Text(sign, style = ds(14f, 400)) }
}

/** A departure time (tap to remove it) or "+ Time" (design: 23 tall, r11.5). */
@Composable
private fun TimeChip(text: String, icon: ImageVector, fill: Color, onClick: () -> Unit) {
    Row(
        Modifier.height(23.dp).clip(CircleShape).background(fill).clickable(onClick = onClick).padding(start = 8.dp, end = 11.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(icon, contentDescription = if (fill == Yellow) "Add a time" else null, tint = Ink, modifier = Modifier.size(12.dp))
        Text(text, style = ds(10.5f, 800))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val state = rememberTimePickerState(initialHour = 8, initialMinute = 0, is24Hour = false)
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = White,
        title = { Text("Add a departure time", style = ds(16f, 800)) },
        text = { TimePicker(state = state) },
        confirmButton = { TextButton(onClick = { onPick(clock(state.hour, state.minute)) }) { Text("Add", style = ds(13f, 800), color = Ink) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", style = ds(13f, 800), color = Ink) } },
    )
}

@Composable
private fun AddRouteDialog(onDismiss: () -> Unit, onAdd: (String, Long) -> Unit) {
    var to by remember { mutableStateOf("") }
    var fare by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = White,
        title = { Text("Add a route", style = ds(16f, 800)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(to, { to = it.take(30) }, label = { Text("To (city)", style = ds(12f, 600)) }, singleLine = true)
                OutlinedTextField(fare, { fare = it.filter(Char::isDigit).take(6) }, label = { Text("Fare per seat (₦)", style = ds(12f, 600)) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
        },
        confirmButton = {
            TextButton(enabled = to.isNotBlank() && (fare.toLongOrNull() ?: 0) > 0, onClick = { onAdd("Jos → ${to.trim()}", fare.toLong()) }) {
                Text("Add", style = ds(13f, 800), color = Ink)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", style = ds(13f, 800), color = Ink) } },
    )
}

/** 8, 0 → "8:00 AM" */
private fun clock(hour: Int, minute: Int) = "${if (hour % 12 == 0) 12 else hour % 12}:${minute.toString().padStart(2, '0')} ${if (hour < 12) "AM" else "PM"}"

/** "2:00 PM" → 840, for sorting times. */
private fun minutesOf(t: String): Int {
    val (hm, ap) = t.split(' ').let { it[0] to it.getOrElse(1) { "AM" } }
    val (h, m) = hm.split(':').map { it.toIntOrNull() ?: 0 }
    return (h % 12 + if (ap == "PM") 12 else 0) * 60 + m
}

private fun shortDay(d: LocalDate) =
    "${d.dayOfWeek.name.take(1)}${d.dayOfWeek.name.substring(1, 3).lowercase()} ${d.day} ${d.month.name.take(1)}${d.month.name.substring(1, 3).lowercase()}"
