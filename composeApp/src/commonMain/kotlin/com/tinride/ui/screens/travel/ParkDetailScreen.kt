package com.tinride.ui.screens.travel

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.tinride.core.util.LightStatusBarIcons
import com.tinride.core.util.naira
import com.tinride.core.util.rememberShareText
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.data.local.model.Departure
import com.tinride.shared.data.local.model.ParkReview
import com.tinride.shared.data.local.model.ParkTrip
import com.tinride.shared.ui.component.AppButton
import com.tinride.shared.ui.component.BackButton
import com.tinride.shared.ui.component.BackButtonOn
import com.tinride.shared.ui.component.at
import com.tinride.shared.ui.component.baselineAt
import com.tinride.shared.ui.component.designBottom
import com.tinride.shared.ui.component.ds
import com.tinride.shared.ui.icon.TinIcons
import com.tinride.shared.ui.theme.CardFill
import com.tinride.shared.ui.theme.Danger
import com.tinride.shared.ui.theme.DisabledFill
import com.tinride.shared.ui.theme.DisabledText
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.InkButton
import com.tinride.shared.ui.theme.InkRaised
import com.tinride.shared.ui.theme.InkTrack
import com.tinride.shared.ui.theme.Line
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.SeatEdge
import com.tinride.shared.ui.theme.SeatTaken
import com.tinride.shared.ui.theme.SuccessBadgeFill
import com.tinride.shared.ui.theme.SuccessBadgeText
import com.tinride.shared.ui.theme.WarningBadgeFill
import com.tinride.shared.ui.theme.WarningBadgeText
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel

@Serializable
object ParkDetailScreenDestination

/**
 * Design 08 Park detail: ink header (park, badges, stats, the on-site check), the route, departure times, the seat
 * map, what you get, reviews, good to know, contact, and a footer to reserve (paid at the park).
 */
@Composable
fun ParkDetailScreen(navController: NavController, viewModel: TravelViewModel = koinViewModel()) {
    LightStatusBarIcons()
    val search by viewModel.search.collectAsStateWithLifecycle()
    val state by viewModel.trip.collectAsStateWithLifecycle()
    LaunchedEffect(search.parkId) { search.parkId?.let(viewModel::loadTrip) }
    val trip = (state as? UIResponse.Success)?.data
    val share = rememberShareText()
    val uri = LocalUriHandler.current

    var departureId by remember(trip) { mutableStateOf(trip?.departures?.firstOrNull { it.seatsLeft >= search.seats }?.id ?: trip?.departures?.firstOrNull()?.id) }
    var chosen by remember(departureId) { mutableStateOf(emptyList<Int>()) }
    val departure = trip?.departures?.firstOrNull { it.id == departureId }

    Column(Modifier.fillMaxSize().background(White)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Header(trip, onBack = { navController.popBackStack() }) {
                trip?.let { t -> share("${t.park.name}, ${t.park.address.orEmpty()}. ${t.from} → ${t.to}: book a seat on Tin Ride.") }
            }
            when {
                state is UIResponse.Error -> Text((state as UIResponse.Error).error, style = ds(12f, 600), color = Danger, modifier = Modifier.padding(20.dp))
                trip == null -> Unit
                else -> Column(Modifier.padding(horizontal = 20.dp)) {
                    RouteCard(trip, Modifier.padding(top = 16.dp))
                    Label("Departure time", top = 32.dp)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        trip.departures.forEach { d -> DepartureChip(d, d.id == departureId) { departureId = d.id } }
                    }
                    departure?.let { d ->
                        SeatPicker(d, chosen) { seat ->
                            chosen = when {
                                seat in chosen -> chosen - seat
                                chosen.size >= search.seats -> chosen.drop(1) + seat
                                else -> chosen + seat
                            }
                        }
                    }
                    if (trip.park.amenities.isNotEmpty()) {
                        Label("What you get", top = 33.dp)
                        Amenities(trip.park.amenities)
                    }
                    if (trip.park.reviews.isNotEmpty()) {
                        Label("Rider reviews", top = 32.dp)
                        trip.park.reviews.forEach { ReviewCard(it) }
                    }
                    if (trip.park.goodToKnow.isNotEmpty()) {
                        Label("Good to know", top = 24.dp)
                        GoodToKnow(trip.park.goodToKnow)
                    }
                    ContactCard(trip, onCall = { trip.park.phone?.let { uri.openUri("tel:${it.filter(Char::isDigit)}") } }) {
                        val place = (trip.park.name + ", " + trip.park.address.orEmpty()).replace(" ", "+")
                        uri.openUri("https://www.google.com/maps/search/?api=1&query=$place")
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
        if (trip != null && departure != null) {
            Footer(departure, chosen, search.seats) {
                viewModel.update { it.copy(departureId = departure.id, chosenSeats = chosen.sorted()) }
                navController.navigate(TicketScreenDestination)
            }
        }
    }
}

/** Ink header, r28 at the bottom, 323 tall below the status bar. */
@Composable
private fun Header(trip: ParkTrip?, onBack: () -> Unit, onShare: () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)).background(Ink)) {
        Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
        Box(Modifier.fillMaxWidth().height(323.dp).padding(horizontal = 20.dp)) {
            BackButton(onBack, on = BackButtonOn.InkCard, modifier = Modifier.at(y = 22.dp))
            Box(
                Modifier.align(Alignment.TopEnd).padding(top = 22.dp).size(42.dp).clip(RoundedCornerShape(14.dp)).background(InkButton)
                    .border(1.dp, InkTrack, RoundedCornerShape(14.dp)).clickable(onClick = onShare),
                contentAlignment = Alignment.Center,
            ) { Icon(TinIcons.Upload, contentDescription = "Share", tint = White, modifier = Modifier.size(20.dp)) }
            val park = trip?.park ?: return@Box
            Box(Modifier.at(y = 78.dp).size(52.dp).clip(RoundedCornerShape(16.dp)).background(Yellow), contentAlignment = Alignment.Center) {
                Text(park.initials, style = ds(17f, 800), color = Ink)
            }
            Text(park.name, style = ds(21f, 800, -0.5f), color = White, maxLines = 1, modifier = Modifier.baselineAt(x = 62.dp, baseline = 99.dp))
            park.address?.let { Text(it, style = ds(11f, 400), color = White.copy(alpha = 0.7f), modifier = Modifier.baselineAt(x = 62.dp, baseline = 117.dp)) }
            Row(Modifier.at(y = 142.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                park.badge?.let { HeaderBadge(it, TinIcons.Crown, Yellow) }
                park.rating?.let { HeaderBadge(it.toString(), TinIcons.Star, DisabledFill) }
            }
            Row(Modifier.at(y = 175.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Stat(park.onTimePercent?.let { "$it%" } ?: "—", "On-time", Modifier.weight(1f))
                Stat(park.trips?.let { grouped(it) } ?: "—", "Trips", Modifier.weight(1f))
                Stat(park.yearsOnTinRide?.let { "$it yrs" } ?: "New", "On Tin Ride", Modifier.weight(1f))
            }
            Box(Modifier.at(y = 241.dp).fillMaxWidth().height(62.dp).clip(RoundedCornerShape(14.dp)).background(InkRaised)) {
                Icon(TinIcons.Shield, null, tint = Yellow, modifier = Modifier.at(12.dp, 21.dp).size(20.dp))
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("Verified on-site by Tin Ride") }
                        append(" — papers, park and vehicles checked in person. Look for the Tin Ride plaque at the gate.")
                    },
                    style = ds(11f, 400, lineHeight = 14f), color = White,
                    modifier = Modifier.padding(end = 36.dp).baselineAt(x = 42.dp, baseline = 21.dp),
                )
            }
        }
    }
}

@Composable
private fun HeaderBadge(text: String, icon: ImageVector, fill: androidx.compose.ui.graphics.Color) {
    Row(
        Modifier.height(19.dp).clip(CircleShape).background(fill).padding(start = 9.dp, end = 9.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, null, tint = Ink, modifier = Modifier.size(11.dp))
        Text(text, style = ds(10.5f, 800), color = Ink)
    }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier) {
    Box(modifier.height(54.dp).clip(RoundedCornerShape(14.dp)).background(InkRaised), contentAlignment = Alignment.TopCenter) {
        Text(value, style = ds(16f, 800), color = White, modifier = Modifier.paddingFromBaseline(top = 26.dp))
        Text(label, style = ds(11f, 400), color = White, modifier = Modifier.paddingFromBaseline(top = 41.dp))
    }
}

/** The route (design: 350 × 86, r18): from and to, the day, duration and distance. */
@Composable
private fun RouteCard(trip: ParkTrip, modifier: Modifier) {
    val shape = RoundedCornerShape(18.dp)
    Box(modifier.fillMaxWidth().height(86.dp).clip(shape).background(White).border(1.dp, Line, shape).padding(horizontal = 15.dp)) {
        Text("From", style = ds(11f, 400), color = Muted, modifier = Modifier.baselineAt(baseline = 26.dp))
        Text(trip.from, style = ds(16f, 800), modifier = Modifier.baselineAt(baseline = 45.dp))
        Icon(TinIcons.Bus, null, tint = Ink, modifier = Modifier.align(Alignment.TopCenter).padding(top = 22.dp).size(22.dp))
        Column(Modifier.align(Alignment.TopEnd), horizontalAlignment = Alignment.End) {
            Text("To", style = ds(11f, 400), color = Muted, modifier = Modifier.paddingFromBaseline(top = 26.dp))
            Text(trip.to, style = ds(16f, 800), modifier = Modifier.paddingFromBaseline(top = 19.dp))
        }
        Row(Modifier.at(y = 57.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(TinIcons.Calendar, null, tint = Muted, modifier = Modifier.size(14.dp))
            Text("${trip.day} ·", style = ds(11f, 400), color = Muted, modifier = Modifier.padding(start = 10.dp, end = 16.dp))
            Icon(TinIcons.Clock, null, tint = Muted, modifier = Modifier.size(14.dp))
            Text(listOfNotNull(trip.duration, trip.distanceKm?.let { "$it km" }).joinToString(" · "), style = ds(11f, 400), color = Muted,
                modifier = Modifier.padding(start = 6.dp))
        }
    }
}

/** A departure (design: 48 tall, r14; selected yellow; time and seats left). */
@Composable
private fun DepartureChip(d: Departure, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    val full = d.seatsLeft <= 0
    Column(
        Modifier.height(48.dp).clip(shape).background(if (selected) Yellow else White).border(1.dp, if (selected) Yellow else Line, shape)
            .clickable(enabled = !full, onClick = onClick).padding(horizontal = 14.dp),
    ) {
        Text(d.time, style = ds(12f, 800), modifier = Modifier.paddingFromBaseline(top = 21.dp))
        Text(if (full) "Full" else "${d.seatsLeft} seats left", style = ds(11f, 800), color = if (full) DisabledText else SuccessBadgeText,
            modifier = Modifier.paddingFromBaseline(top = 15.dp))
    }
}

/** "Pick your seat", the legend and the seat map: the driver and seats 1–2 in front, then rows of 2 + 2. */
@Composable
private fun SeatPicker(d: Departure, chosen: List<Int>, onToggle: (Int) -> Unit) {
    Box(Modifier.fillMaxWidth()) {
        Text("Pick your seat", style = ds(16f, 800), modifier = Modifier.paddingFromBaseline(top = 38.dp))
        Box(
            Modifier.align(Alignment.TopEnd).padding(top = 22.5.dp).height(19.dp).clip(CircleShape).background(SuccessBadgeFill).padding(horizontal = 9.dp),
            contentAlignment = Alignment.Center,
        ) { Text("${d.seatsLeft} of ${d.seats} free", style = ds(10.5f, 800), color = SuccessBadgeText) }
    }
    Row(Modifier.fillMaxWidth().padding(top = 11.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        LegendBox(Modifier.size(10.dp).border(2.dp, SeatEdge, RoundedCornerShape(3.dp)))
        LegendText("Free")
        LegendBox(Modifier.size(12.dp).clip(RoundedCornerShape(4.dp)).background(Yellow).border(2.dp, Ink, RoundedCornerShape(4.dp)))
        LegendText("Yours")
        LegendBox(Modifier.size(12.dp).clip(RoundedCornerShape(4.dp)).background(SeatTaken))
        LegendText("Taken")
        if (d.frontRowExtra > 0) Text("Front row +${naira(d.frontRowExtra)}", style = ds(11f, 400), color = Muted)
    }
    val rows = 1 + (d.seats - 2 + 3) / 4
    Box(Modifier.fillMaxWidth().padding(top = 14.dp), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.width(258.dp).height((20 + rows * 48 - 8 + 23).dp).clip(RoundedCornerShape(24.dp)).border(2.dp, Line, RoundedCornerShape(24.dp))) {
            Icon(TinIcons.Wheel, contentDescription = "Driver", tint = Muted, modifier = Modifier.at(29.dp, 29.dp).size(22.dp))
            val columns = listOf(20.dp, 68.dp, 150.dp, 198.dp)
            (1..d.seats).forEach { seat ->
                val (x, y) = if (seat <= 2) columns[seat + 1] to 20.dp else {
                    val i = seat - 3
                    columns[i % 4] to (20 + 48 * (1 + i / 4)).dp
                }
                Seat(seat, taken = seat in d.taken, mine = seat in chosen, Modifier.at(x, y)) { onToggle(seat) }
            }
        }
    }
}

@Composable
private fun LegendBox(modifier: Modifier) = Box(modifier)

@Composable
private fun LegendText(text: String) {
    Text(text, style = ds(11f, 400), color = Muted, modifier = Modifier.padding(start = 4.dp, end = 14.dp))
}

/** A seat (design: 40 × 40, r11): free white with a 2 px edge, taken grey with ×, yours yellow with an ink edge. */
@Composable
private fun Seat(number: Int, taken: Boolean, mine: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(11.dp)
    Box(
        modifier.size(40.dp).clip(shape)
            .background(if (taken) SeatTaken else if (mine) Yellow else White)
            .then(if (taken) Modifier else Modifier.border(2.dp, if (mine) Ink else SeatEdge, shape))
            .clickable(enabled = !taken, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (taken) Icon(TinIcons.Close, contentDescription = "Seat $number taken", tint = DisabledText, modifier = Modifier.size(12.dp))
        else Text("$number", style = ds(13f, 800))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Amenities(items: List<String>) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { item ->
            Row(
                Modifier.height(28.dp).clip(CircleShape).background(DisabledFill).padding(start = 11.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(amenityIcon(item), null, tint = Ink, modifier = Modifier.size(14.dp))
                Text(item, style = ds(11.5f, 800))
            }
        }
    }
}

private fun amenityIcon(item: String): ImageVector {
    val text = item.lowercase()
    return when {
        "air" in text || "ac" == text -> TinIcons.Snow
        "wifi" in text -> TinIcons.Wifi
        "charg" in text -> TinIcons.Plug
        "luggage" in text -> TinIcons.Briefcase
        else -> TinIcons.Bus
    }
}

/** A review (design: 350 wide, r18; 32 avatar with initials; stars on the right; text 12 px, 15 apart). */
@Composable
private fun ReviewCard(review: ParkReview) {
    val shape = RoundedCornerShape(18.dp)
    Box(Modifier.padding(bottom = 8.dp).fillMaxWidth().clip(shape).background(White).border(1.dp, Line, shape).padding(horizontal = 15.dp)) {
        Box(Modifier.at(y = 15.dp).size(32.dp).clip(RoundedCornerShape(10.dp)).background(Ink), contentAlignment = Alignment.Center) {
            Text(review.name.split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }, style = ds(12f, 800), color = Yellow)
        }
        Text(review.name, style = ds(12f, 800), modifier = Modifier.baselineAt(x = 42.dp, baseline = 35.5.dp))
        Text("★".repeat(review.stars.coerceIn(0, 5)), style = ds(11f, 400), modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = 35.dp))
        Text(review.text, style = ds(12f, 400, lineHeight = 15f), color = Muted, modifier = Modifier.paddingFromBaseline(top = 65.dp, bottom = 18.dp))
    }
}

@Composable
private fun GoodToKnow(points: List<String>) {
    val shape = RoundedCornerShape(18.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(White).border(1.dp, Line, shape).padding(start = 15.dp, end = 15.dp, bottom = 21.dp)) {
        points.forEachIndexed { i, point ->
            Text("• $point", style = ds(12f, 400, lineHeight = 20.4f), modifier = Modifier.paddingFromBaseline(top = if (i == 0) 29.dp else 20.4.dp))
        }
    }
}

@Composable
private fun ContactCard(trip: ParkTrip, onCall: () -> Unit, onDirections: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Box(Modifier.padding(top = 12.dp).fillMaxWidth().height(68.dp).clip(shape).background(White).border(1.dp, Line, shape).padding(horizontal = 15.dp)) {
        Icon(TinIcons.Pin, null, tint = Ink, modifier = Modifier.at(y = 24.dp).size(20.dp))
        Text(trip.park.address ?: trip.park.name, style = ds(12f, 800), maxLines = 1, modifier = Modifier.padding(end = 96.dp).baselineAt(x = 28.dp, baseline = 31.5.dp))
        trip.park.phone?.let { Text(it, style = ds(11f, 400), color = Muted, modifier = Modifier.baselineAt(x = 28.dp, baseline = 45.5.dp)) }
        Row(Modifier.align(Alignment.CenterEnd), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SquareButton(TinIcons.Phone, "Call the park", enabled = trip.park.phone != null, onClick = onCall)
            SquareButton(TinIcons.Pin, "Directions", onClick = onDirections)
        }
    }
}

@Composable
internal fun SquareButton(icon: ImageVector, description: String, enabled: Boolean = true, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        Modifier.size(38.dp).clip(shape).background(CardFill).border(1.dp, Line, shape).clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = description, tint = Ink, modifier = Modifier.size(17.dp)) }
}

/** The footer: price per seat, how many seats are still to choose, and Reserve (design: line on top, button 54, r16). */
@Composable
private fun Footer(d: Departure, chosen: List<Int>, wanted: Int, onReserve: () -> Unit) {
    val left = wanted - chosen.size
    Column(Modifier.fillMaxWidth().background(White)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Line))
        Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Text("Pay at park, not now", style = ds(11f, 400), color = Muted, modifier = Modifier.paddingFromBaseline(top = 22.dp))
            Text("${naira(d.price)} / seat", style = ds(20f, 800), modifier = Modifier.paddingFromBaseline(top = 45.dp))
            val (text, fill, color) = when {
                left > 0 && chosen.isEmpty() -> Triple("Choose $wanted seat${if (wanted > 1) "s" else ""}", WarningBadgeFill, WarningBadgeText)
                left > 0 -> Triple("Choose $left more seat${if (left > 1) "s" else ""}", WarningBadgeFill, WarningBadgeText)
                else -> Triple("Total ${naira(total(d, chosen))}", SuccessBadgeFill, SuccessBadgeText)
            }
            Box(
                Modifier.align(Alignment.TopEnd).padding(top = 21.dp).height(19.dp).clip(CircleShape).background(fill).padding(horizontal = 9.dp),
                contentAlignment = Alignment.Center,
            ) { Text(text, style = ds(10.5f, 800), color = color) }
        }
        AppButton(
            if (wanted > 1) "Reserve $wanted seats · pay at park" else "Reserve seat · pay at park",
            enabled = left == 0,
            textStyle = ds(15f, 800),
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 13.dp, bottom = designBottom(18.dp)).fillMaxWidth(),
            onClick = onReserve,
        )
    }
}

/** Seats 1 and 2 (the front row) cost [Departure.frontRowExtra] more. */
internal fun total(d: Departure, seats: List<Int>) = seats.sumOf { d.price + if (it <= 2) d.frontRowExtra else 0 }

/** 2140 → "2,140". */
internal fun grouped(n: Int) = n.toString().reversed().chunked(3).joinToString(",").reversed()

@Composable
private fun Label(text: String, top: androidx.compose.ui.unit.Dp) {
    Text(text.uppercase(), style = ds(12f, 800, 0.6f), color = Muted, modifier = Modifier.paddingFromBaseline(top = top, bottom = 11.dp))
}
