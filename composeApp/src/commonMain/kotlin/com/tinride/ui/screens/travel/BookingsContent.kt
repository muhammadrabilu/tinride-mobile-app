package com.tinride.ui.screens.travel

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.tinride.core.util.naira
import com.tinride.core.util.rememberShareText
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.data.local.model.TravelBooking
import com.tinride.shared.ui.component.SegmentedTabs
import com.tinride.shared.ui.component.at
import com.tinride.shared.ui.component.baselineAt
import com.tinride.shared.ui.component.ds
import com.tinride.shared.ui.icon.TinIcons
import com.tinride.shared.ui.theme.CardFill
import com.tinride.shared.ui.theme.DangerBadgeFill
import com.tinride.shared.ui.theme.DangerBadgeText
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.InkButton
import com.tinride.shared.ui.theme.InkTrack
import com.tinride.shared.ui.theme.Line
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.SuccessBadgeFill
import com.tinride.shared.ui.theme.SuccessBadgeText
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow
import com.tinride.ui.screens.trip.TripScreenDestination

/**
 * Design 10 My bookings (the Travel tab once there are bookings): Upcoming / Past, a trip on the road as the live
 * card (share link, call park), the others as tickets with their code, and a way back to a city ride in progress.
 */
@Composable
internal fun BookingsContent(navController: NavController, viewModel: TravelViewModel) {
    val bookings by viewModel.bookings.collectAsStateWithLifecycle()
    val active by viewModel.active.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf("upcoming") }
    val all = (bookings as? UIResponse.Success)?.data.orEmpty()
    val upcoming = all.filter { it.status.uppercase() in setOf("CONFIRMED", "LIVE") }
    val past = all - upcoming.toSet()
    val share = rememberShareText()
    val uri = LocalUriHandler.current

    Column(Modifier.fillMaxSize().background(White).statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Box(Modifier.fillMaxWidth().height(78.dp)) {
            Text("My bookings", style = ds(22f, 800, -0.5f), modifier = Modifier.baselineAt(baseline = 51.5.dp))
            Box(
                Modifier.align(Alignment.TopEnd).padding(top = 22.dp).size(42.dp).clip(RoundedCornerShape(14.dp)).background(Yellow)
                    .clickable { navController.navigate(TravelSearchScreenDestination) },
                contentAlignment = Alignment.Center,
            ) { Icon(TinIcons.Plus, contentDescription = "Book a seat", tint = Ink, modifier = Modifier.size(20.dp)) }
        }
        SegmentedTabs(
            listOf("upcoming", "past"), tab, { tab = it },
            label = { if (it == "upcoming") "Upcoming (${upcoming.size})" else "Past" }, height = 46.dp, radius = 14.dp,
        )
        val list = if (tab == "upcoming") upcoming else past
        if (list.isEmpty()) {
            Text(if (tab == "upcoming") "No trips coming up. Tap + to book a seat." else "Trips you've taken will show here.",
                style = ds(12f, 600), color = Muted, modifier = Modifier.padding(top = 24.dp))
        }
        Spacer(Modifier.height(14.dp))
        list.forEach { booking ->
            if (booking.status.uppercase() == "LIVE") {
                LiveCard(
                    booking,
                    onShare = { share(booking.live?.shareUrl ?: "I'm on my way from ${booking.from} to ${booking.to} with ${booking.park.name}.") },
                    onCall = { booking.park.phone?.let { uri.openUri("tel:${it.filter(Char::isDigit)}") } },
                )
            } else {
                BookingCard(booking)
            }
        }
        active?.let { ride ->
            val shape = RoundedCornerShape(18.dp)
            Box(
                Modifier.fillMaxWidth().height(59.dp).clip(shape).background(White).border(1.dp, Line, shape)
                    .clickable { navController.navigate(TripScreenDestination(ride.id)) }.padding(horizontal = 15.dp),
            ) {
                Icon(TinIcons.Pin, null, tint = Ink, modifier = Modifier.align(Alignment.CenterStart).size(20.dp))
                Text("City ride in progress?", style = ds(12f, 800), modifier = Modifier.baselineAt(x = 30.dp, baseline = 27.dp))
                Text("Open your live trip", style = ds(11f, 400), color = Muted, modifier = Modifier.baselineAt(x = 30.dp, baseline = 41.dp))
                Icon(TinIcons.ChevronRight, null, tint = Ink, modifier = Modifier.align(Alignment.CenterEnd).size(18.dp))
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

/** A trip on the road (design: ink 350 × 239, r20; progress with the bus; arrives in / covered; two buttons). */
@Composable
private fun LiveCard(b: TravelBooking, onShare: () -> Unit, onCall: () -> Unit) {
    Box(Modifier.padding(bottom = 14.dp).fillMaxWidth().height(239.dp).clip(RoundedCornerShape(20.dp)).background(Ink).padding(horizontal = 16.dp)) {
        Row(
            Modifier.at(y = 21.5.dp).height(19.dp).clip(CircleShape).background(Yellow).padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(Ink))
            Text("LIVE", style = ds(10.5f, 800), color = Ink)
        }
        // Park on the first line, destination on the second, as on the design
        Text("${b.park.name} →\n${b.to}", style = ds(12f, 800, lineHeight = 15f), color = White, maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.baselineAt(x = 62.9.dp, baseline = 28.dp).width(160.dp))
        b.vehicle?.let { Text(it, style = ds(11f, 400), color = White, modifier = Modifier.align(Alignment.TopEnd).offset(x = 4.dp).paddingFromBaseline(top = 28.dp)) }

        val progress = (b.live?.progress ?: 0f).coerceIn(0f, 1f)
        BoxWithConstraints(Modifier.at(y = 62.dp).padding(horizontal = 4.dp).fillMaxWidth().height(56.dp)) {
            Box(Modifier.align(Alignment.CenterStart).fillMaxWidth().height(6.dp).clip(CircleShape).background(InkTrack))
            Box(Modifier.align(Alignment.CenterStart).fillMaxWidth(progress).height(6.dp).clip(CircleShape).background(Yellow))
            Box(
                Modifier.offset(x = maxWidth * progress - 28.dp).size(56.dp).clip(CircleShape).background(Yellow.copy(alpha = 0.3f)),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(44.dp).clip(CircleShape).background(Yellow), contentAlignment = Alignment.Center) {
                    Icon(TinIcons.Bus, null, tint = Ink, modifier = Modifier.size(22.dp))
                }
            }
        }
        Text(b.from, style = ds(10f, 700), color = White, modifier = Modifier.baselineAt(x = 4.dp, baseline = 112.dp))
        Text(b.to, style = ds(10f, 700), color = White, modifier = Modifier.align(Alignment.TopEnd).padding(end = 4.dp).paddingFromBaseline(top = 112.dp))
        Text("Arrives in", style = ds(11f, 400), color = White.copy(alpha = 0.6f), modifier = Modifier.baselineAt(baseline = 141.dp))
        Text(b.live?.arrivesInMin?.let(::hoursMinutes) ?: "—", style = ds(22f, 800), color = White, modifier = Modifier.baselineAt(baseline = 166.dp))
        Column(Modifier.align(Alignment.TopEnd), horizontalAlignment = Alignment.End) {
            Text("Covered", style = ds(11f, 400), color = White.copy(alpha = 0.6f), modifier = Modifier.paddingFromBaseline(top = 141.dp))
            Text(b.live?.coveredKm?.let { "$it km" } ?: "—", style = ds(22f, 800), color = White, modifier = Modifier.paddingFromBaseline(top = 25.dp))
        }
        Row(Modifier.at(y = 183.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CardButton("Share live link", TinIcons.Upload, Yellow, Ink, Modifier.weight(1f), onShare)
            CardButton("Call park", TinIcons.Phone, InkButton, White, Modifier.weight(1f), onCall)
        }
    }
}

@Composable
private fun CardButton(text: String, icon: ImageVector, fill: androidx.compose.ui.graphics.Color, color: androidx.compose.ui.graphics.Color, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.height(40.dp).clip(RoundedCornerShape(12.dp)).background(fill).clickable(onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(16.dp))
        Text(text, style = ds(13f, 800), color = color)
    }
}

/** A booked trip (design: 350 × 143, r18; park, status, Jos – – bus – – Abuja; seats, pay at park and the code). */
@Composable
private fun BookingCard(b: TravelBooking) {
    val shape = RoundedCornerShape(18.dp)
    Box(Modifier.padding(bottom = 14.dp).fillMaxWidth().height(143.dp).clip(shape).background(White).border(1.dp, Line, shape)) {
        Box(Modifier.at(15.dp, 15.dp)) { Tile(Ink) { Text(b.park.initials, style = ds(14f, 800), color = Yellow) } }
        Text(b.park.name, style = ds(14f, 800), maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(end = 100.dp).baselineAt(x = 65.dp, baseline = 33.5.dp))
        Text(b.departs, style = ds(11f, 400), color = Muted, modifier = Modifier.baselineAt(x = 65.dp, baseline = 47.5.dp))
        val (label, fill, color) = when (b.status.uppercase()) {
            "COMPLETED" -> Triple("Completed", SuccessBadgeFill, SuccessBadgeText)
            "CANCELLED" -> Triple("Cancelled", DangerBadgeFill, DangerBadgeText)
            else -> Triple("Confirmed", SuccessBadgeFill, SuccessBadgeText)
        }
        Box(
            Modifier.align(Alignment.TopEnd).padding(top = 25.5.dp, end = 15.dp).height(19.dp).clip(CircleShape).background(fill).padding(horizontal = 9.dp),
            contentAlignment = Alignment.Center,
        ) { Text(label, style = ds(10.5f, 800), color = color) }
        Text(b.from, style = ds(20f, 800), modifier = Modifier.baselineAt(x = 15.dp, baseline = 87.dp))
        Text(b.to, style = ds(20f, 800), modifier = Modifier.align(Alignment.TopEnd).padding(end = 15.dp).paddingFromBaseline(top = 87.dp))
        // Dashed route with the bus in the middle
        Row(Modifier.at(y = 70.dp).padding(start = 90.dp, end = 105.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Dashes(Modifier.weight(1f))
            Icon(TinIcons.Bus, null, tint = Ink, modifier = Modifier.padding(horizontal = 8.dp).size(20.dp))
            Dashes(Modifier.weight(1f))
        }
        Box(Modifier.at(1.dp, 106.dp).fillMaxWidth().padding(end = 1.dp).height(36.dp).background(CardFill).padding(horizontal = 14.dp)) {
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = Muted)) { append("Seats ") }
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(b.seats.joinToString(", ")) }
                    append(" · ")
                    withStyle(SpanStyle(color = Muted)) { append("Pay at park ") }
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(naira(b.total)) }
                },
                style = ds(11f, 400), color = Ink, modifier = Modifier.paddingFromBaseline(top = 22.5.dp),
            )
            Row(Modifier.align(Alignment.CenterEnd), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(TinIcons.Qr, null, tint = Ink, modifier = Modifier.size(13.dp))
                Text(b.code, style = ds(11f, 800))
            }
        }
    }
}

@Composable
private fun Dashes(modifier: Modifier) {
    Canvas(modifier.height(2.dp)) {
        drawLine(Line, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), strokeWidth = size.height,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())))
    }
}

/** 103 → "1h 43m". */
private fun hoursMinutes(min: Int) = if (min >= 60) "${min / 60}h ${min % 60}m" else "${min}m"
