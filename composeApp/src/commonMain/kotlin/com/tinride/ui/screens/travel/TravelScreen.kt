package com.tinride.ui.screens.travel

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.tinride.core.util.naira
import com.tinride.core.util.now
import com.tinride.data.repositories.RideRepository
import com.tinride.data.repositories.TravelRepository
import com.tinride.data.repositories.TravelSearch
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.data.local.model.ParkResult
import com.tinride.shared.data.local.model.TravelRoute
import com.tinride.shared.ui.component.BackButton
import com.tinride.shared.ui.component.BackButtonOn
import com.tinride.shared.ui.component.at
import com.tinride.shared.ui.component.baselineAt
import com.tinride.shared.ui.component.ds
import com.tinride.shared.ui.icon.TinIcons
import com.tinride.shared.ui.theme.CardFill
import com.tinride.shared.ui.theme.Danger
import com.tinride.shared.ui.theme.DisabledFill
import com.tinride.shared.ui.theme.DisabledText
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.Line
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow
import com.tinride.shared.ui.theme.YellowNote
import com.tinride.ui.TopLevelDestination
import com.tinride.ui.navigateToTab
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlinx.serialization.Serializable
import org.koin.android.annotation.KoinViewModel
import org.koin.compose.viewmodel.koinViewModel

/** The Travel tab: My bookings (10) once there are bookings, otherwise the search (07). */
@Serializable
object TravelScreenDestination

/** 07 Travel opened from My bookings' "+"; keeps the bottom bar with Travel selected. */
@Serializable
object TravelSearchScreenDestination

@KoinViewModel
class TravelViewModel(private val travel: TravelRepository, private val rides: RideRepository) : ViewModel() {
    val search = travel.search
    val routes = travel.routes
    val results = travel.results
    val trip = travel.trip
    val book = travel.book
    val bookings = travel.bookings
    val active = rides.active

    fun update(change: (TravelSearch) -> TravelSearch) = travel.update(change)
    fun loadRoutes() { viewModelScope.launch { travel.loadRoutes() } }
    fun findParks() { viewModelScope.launch { travel.findParks() } }
    fun loadTrip(parkId: String) { viewModelScope.launch { travel.loadTrip(parkId) } }
    fun reserve(name: String, phone: String) { viewModelScope.launch { travel.reserve(name, phone) } }
    fun resetBook() = travel.resetBook()
    fun loadBookings() {
        viewModelScope.launch { travel.loadBookings() }
        viewModelScope.launch { rides.loadActive() }
    }
}

@Composable
fun TravelScreen(navController: NavController, viewModel: TravelViewModel = koinViewModel()) {
    val bookings by viewModel.bookings.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.loadBookings() }
    when (val state = bookings) {
        is UIResponse.Success ->
            if (state.data.isNullOrEmpty()) TravelSearchContent(navController, viewModel, root = true)
            else BookingsContent(navController, viewModel)
        is UIResponse.Error -> TravelSearchContent(navController, viewModel, root = true)
        // Blank while the first load decides which screen to show, so the search doesn't flash first
        is UIResponse.Loading -> Box(Modifier.fillMaxSize().background(White))
    }
}

@Composable
fun TravelSearchScreen(navController: NavController, viewModel: TravelViewModel = koinViewModel()) =
    TravelSearchContent(navController, viewModel, root = false)

/**
 * Design 07 Travel: yellow header, the search card (from, to, day, seats, Find parks), then popular routes from the
 * passenger's city, or the parks found for the route.
 */
@Composable
private fun TravelSearchContent(navController: NavController, viewModel: TravelViewModel, root: Boolean) {
    val search by viewModel.search.collectAsStateWithLifecycle()
    val routes by viewModel.routes.collectAsStateWithLifecycle()
    val results by viewModel.results.collectAsStateWithLifecycle()
    val focus = LocalFocusManager.current
    LaunchedEffect(Unit) { viewModel.loadRoutes() }
    val today = remember { now().date }
    val date = search.date ?: today
    val canSearch = !search.to.isNullOrBlank()
    val find = { focus.clearFocus(); if (canSearch) viewModel.findParks() }

    Column(Modifier.fillMaxSize().background(White).verticalScroll(rememberScrollState())) {
        Box(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)).background(Yellow)) {
                Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
                Spacer(Modifier.height(163.dp))
            }
            Column(Modifier.statusBarsPadding().padding(horizontal = 20.dp)) {
                Box(Modifier.fillMaxWidth().height(153.dp)) {
                    BackButton(
                        { if (root) navController.navigateToTab(TopLevelDestination.Home.route) else navController.popBackStack() },
                        on = BackButtonOn.White, modifier = Modifier.at(y = 22.dp),
                    )
                    Box(
                        Modifier.align(Alignment.TopEnd).padding(top = 33.5.dp).height(19.dp).clip(CircleShape).background(Ink).padding(horizontal = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text("NEW", style = ds(10.5f, 800), color = Yellow) }
                    Text("Travel by park", style = ds(28f, 800, -0.8f), modifier = Modifier.baselineAt(baseline = 104.dp))
                    Text(
                        "Book a seat with verified motor parks. You pay the park directly — nothing is charged here.",
                        style = ds(13f, 600, lineHeight = 16f), modifier = Modifier.padding(end = 40.dp).baselineAt(baseline = 126.dp),
                    )
                }
                SearchCard(search, date, today, canSearch, viewModel, find)
            }
        }
        Column(Modifier.padding(horizontal = 20.dp)) {
            when {
                results !is UIResponse.Loading || (results as UIResponse.Loading).isLoading -> ParkResults(search, results) { park ->
                    viewModel.update { it.copy(parkId = park.park.id, departureId = null, chosenSeats = emptyList()) }
                    navController.navigate(ParkDetailScreenDestination)
                }
                else -> PopularRoutes(search.from, routes) { route ->
                    viewModel.update { it.copy(to = route.to) }
                    viewModel.findParks()
                }
            }
            // Every park is verified in person (design: ink, 65 tall, r20)
            Box(Modifier.padding(top = 8.dp).fillMaxWidth().height(65.dp).clip(RoundedCornerShape(20.dp)).background(Ink)) {
                Icon(TinIcons.Shield, null, tint = Yellow, modifier = Modifier.at(x = 18.dp, y = 21.dp).size(22.dp))
                Text("Every park is verified in person", style = ds(14f, 800), color = White, modifier = Modifier.baselineAt(x = 48.dp, baseline = 30.dp))
                Text("Tin Ride visits each park on-site before it goes live.", style = ds(11f, 400), color = White,
                    modifier = Modifier.baselineAt(x = 48.dp, baseline = 46.dp))
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** The search card (design: 350 × 282 at y 153, r18, white with a line). Positions are the design's minus 153. */
@Composable
private fun SearchCard(search: TravelSearch, date: LocalDate, today: LocalDate, canSearch: Boolean, viewModel: TravelViewModel, find: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Box(Modifier.fillMaxWidth().height(282.dp).clip(shape).background(White).border(1.dp, Line, shape)) {
        Box(Modifier.at(15.dp, 33.dp).size(10.dp).clip(CircleShape).background(Ink))
        Text("From", style = ds(11f, 400), color = Muted, modifier = Modifier.baselineAt(x = 35.dp, baseline = 33.5.dp))
        Text(search.from, style = ds(14f, 800), modifier = Modifier.baselineAt(x = 35.dp, baseline = 50.5.dp))
        Box(Modifier.at(35.dp, 63.dp).width(248.dp).height(1.dp).background(Line))
        Box(Modifier.at(15.dp, 84.dp).size(10.dp).clip(RoundedCornerShape(3.dp)).background(Yellow).border(2.dp, Ink, RoundedCornerShape(3.dp)))
        Text("To", style = ds(11f, 400), color = Muted, modifier = Modifier.baselineAt(x = 35.dp, baseline = 84.5.dp))
        BasicTextField(
            value = search.to.orEmpty(),
            onValueChange = { text -> viewModel.update { it.copy(to = text.ifEmpty { null }) } },
            singleLine = true,
            textStyle = ds(14f, 800),
            cursorBrush = SolidColor(Ink),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { find() }),
            modifier = Modifier.padding(start = 35.dp, end = 70.dp).fillMaxWidth().baselineAt(baseline = 101.5.dp),
            decorationBox = { field ->
                Box {
                    if (search.to.isNullOrEmpty()) Text("Where are you travelling to?", style = ds(14f, 800), color = DisabledText)
                    field()
                }
            },
        )
        // Swap: travel back to where you are
        Box(
            Modifier.at(293.dp, 42.5.dp).size(42.dp).clip(RoundedCornerShape(14.dp)).background(Ink).border(1.dp, Line, RoundedCornerShape(14.dp))
                .clickable(enabled = !search.to.isNullOrBlank()) { viewModel.update { it.copy(from = it.to.orEmpty(), to = it.from) } },
            contentAlignment = Alignment.Center,
        ) { Icon(TinIcons.SwapVertical, contentDescription = "Swap", tint = Yellow, modifier = Modifier.size(18.dp)) }

        Row(Modifier.at(y = 122.dp).horizontalScroll(rememberScrollState()).padding(horizontal = 15.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (0..6).forEach { offset ->
                val day = today.plus(DatePeriod(days = offset))
                val label = when (offset) { 0 -> "Today"; 1 -> "Tomorrow"; else -> shortDay(day) }
                val selected = day == date
                Box(
                    Modifier.height(33.dp).clip(CircleShape).background(if (selected) Yellow else White)
                        .border(1.dp, if (selected) Yellow else Line, CircleShape).clickable { viewModel.update { it.copy(date = day) } }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(label, style = ds(12f, 800)) }
            }
        }

        Text("Seats", style = ds(12f, 800), color = Muted, modifier = Modifier.baselineAt(x = 15.dp, baseline = 187.5.dp))
        Stepper("−", Modifier.at(221.dp, 165.dp), enabled = search.seats > 1) { viewModel.update { it.copy(seats = it.seats - 1) } }
        Box(Modifier.at(257.dp).width(42.dp), contentAlignment = Alignment.TopCenter) {
            Text("${search.seats}", style = ds(16f, 800), modifier = Modifier.paddingFromBaseline(top = 189.dp))
        }
        Stepper("+", Modifier.at(299.dp, 165.dp), enabled = search.seats < 6) { viewModel.update { it.copy(seats = it.seats + 1) } }

        Row(
            Modifier.at(15.dp, 213.dp).width(320.dp).height(54.dp).clip(RoundedCornerShape(16.dp)).background(if (canSearch) Yellow else DisabledFill)
                .clickable(enabled = canSearch, onClick = find),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val color = if (canSearch) Ink else DisabledText
            Icon(TinIcons.Search, null, tint = color, modifier = Modifier.size(18.dp))
            Text("Find parks", style = ds(15f, 800), color = color)
        }
    }
}

@Composable
private fun Stepper(sign: String, modifier: Modifier, enabled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier.size(36.dp).clip(shape).background(CardFill).border(1.dp, Line, shape).clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(sign, style = ds(14f, 400), color = if (enabled) Ink else DisabledText) }
}

/** "POPULAR ROUTES FROM JOS": 70-tall rows, 8 apart; the label's baseline 32 below the card. */
@Composable
private fun PopularRoutes(from: String, state: UIResponse<List<TravelRoute>>, onPick: (TravelRoute) -> Unit) {
    SectionLabel("Popular routes from $from")
    when (state) {
        is UIResponse.Error -> Message(state.error, error = true)
        is UIResponse.Success -> state.data.orEmpty().forEach { route ->
            ListCard(
                title = "${route.from} → ${route.to}",
                detail = listOfNotNull(route.distanceKm?.let { "$it km" }, route.duration, "${route.parks} parks").joinToString(" · "),
                price = route.fromPrice,
                onClick = { onPick(route) },
            ) { Tile(YellowNote) { Icon(TinIcons.Bus, null, tint = Ink, modifier = Modifier.size(20.dp)) } }
        }
        else -> Unit
    }
}

/** The parks found for the route and day, in the same rows as the popular routes. */
@Composable
private fun ParkResults(search: TravelSearch, state: UIResponse<List<ParkResult>>, onPick: (ParkResult) -> Unit) {
    SectionLabel("Parks · ${search.from} → ${search.to.orEmpty()}")
    when (state) {
        is UIResponse.Loading -> Message("Finding parks…")
        is UIResponse.Error -> Message(state.error, error = true)
        is UIResponse.Success -> {
            val list = state.data.orEmpty()
            if (list.isEmpty()) Message("No park runs this route that day with ${search.seats} free seat${if (search.seats > 1) "s" else ""}. Try another day.")
            list.forEach { result ->
                ListCard(
                    title = result.park.name,
                    detail = listOfNotNull(
                        result.nextDeparture?.let { "Next $it" },
                        result.seatsLeft?.let { "$it seats left" },
                        result.park.rating?.let { "★ $it" },
                    ).joinToString(" · "),
                    price = result.price,
                    onClick = { onPick(result) },
                ) { Tile(Ink) { Text(result.park.initials, style = ds(14f, 800), color = Yellow) } }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text.uppercase(), style = ds(12f, 800, 0.6f), color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
        modifier = Modifier.paddingFromBaseline(top = 32.dp, bottom = 11.dp))
}

@Composable
private fun Message(text: String, error: Boolean = false) {
    Text(text, style = ds(12f, 600), color = if (error) Danger else Muted, modifier = Modifier.padding(vertical = 12.dp))
}

/** A route or park row (design: 350 × 70, r18, white with a line; 40 tile; "from" and price on the right). */
@Composable
private fun ListCard(title: String, detail: String, price: Long?, onClick: () -> Unit, tile: @Composable () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Box(Modifier.padding(bottom = 8.dp).fillMaxWidth().height(70.dp).clip(shape).background(White).border(1.dp, Line, shape).clickable(onClick = onClick)) {
        Box(Modifier.at(15.dp, 15.dp)) { tile() }
        Text(title, style = ds(14f, 800), maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(end = 90.dp).baselineAt(x = 65.dp, baseline = 33.5.dp))
        Text(detail, style = ds(11f, 400), color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(end = 90.dp).baselineAt(x = 65.dp, baseline = 47.5.dp))
        price?.let {
            Text("from", style = ds(11f, 400), color = Muted, modifier = Modifier.align(Alignment.TopEnd).padding(end = 15.dp).paddingFromBaseline(top = 30.5.dp))
            Text(naira(it), style = ds(14f, 800), modifier = Modifier.align(Alignment.TopEnd).padding(end = 15.dp).paddingFromBaseline(top = 47.5.dp))
        }
    }
}

@Composable
internal fun Tile(fill: androidx.compose.ui.graphics.Color, size: Dp = 40.dp, content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.size(size).clip(RoundedCornerShape(13.dp)).background(fill), contentAlignment = Alignment.Center, content = content)
}

/** 2026-12-02 → "Wed 2 Dec". */
internal fun shortDay(d: LocalDate) =
    "${d.dayOfWeek.name.take(1)}${d.dayOfWeek.name.substring(1, 3).lowercase()} ${d.day} ${d.month.name.take(1)}${d.month.name.substring(1, 3).lowercase()}"
