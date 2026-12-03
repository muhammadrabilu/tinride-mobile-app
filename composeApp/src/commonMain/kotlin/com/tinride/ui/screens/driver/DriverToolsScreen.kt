package com.tinride.ui.screens.driver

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.tinride.core.util.AppToast
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.data.local.model.DemandZone
import com.tinride.shared.data.local.model.DriverServices
import com.tinride.shared.ui.component.AppToggle
import com.tinride.shared.ui.component.BackButton
import com.tinride.shared.ui.component.at
import com.tinride.shared.ui.component.baselineAt
import com.tinride.shared.ui.component.ds
import com.tinride.shared.ui.icon.TinIcons
import com.tinride.shared.ui.theme.CardFill
import com.tinride.shared.ui.theme.Danger
import com.tinride.shared.ui.theme.HeatBusy
import com.tinride.shared.ui.theme.HeatMapFill
import com.tinride.shared.ui.theme.HeatQuiet
import com.tinride.shared.ui.theme.HeatVeryBusy
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.Line
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.NavBlue
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel

@Serializable
object DriverToolsScreenDestination

private val WINDOWS = listOf("now" to "Now", "1h" to "+1 hr", "2h" to "+2 hr")

/**
 * Design 33 Driver tools: the demand heat map for now, +1 hr or +2 hr; the best zones (tap for directions); and the
 * services the driver takes requests for (PUT /driver/services).
 */
@Composable
fun DriverToolsScreen(navController: NavController, viewModel: DriverWorkViewModel = koinViewModel()) {
    var window by rememberSaveable { mutableStateOf("now") }
    val all by viewModel.tools.collectAsStateWithLifecycle()
    LaunchedEffect(window) { viewModel.loadTools(window) }
    val state = all[window]
    val tools = (state as? UIResponse.Success)?.data ?: all.values.firstNotNullOfOrNull { (it as? UIResponse.Success)?.data }
    val uri = LocalUriHandler.current
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize().background(White).statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Box(Modifier.fillMaxWidth().height(64.dp)) {
            BackButton({ navController.popBackStack() }, modifier = Modifier.at(y = 22.dp))
            Text("Driver tools", style = ds(22f, 800, -0.5f), modifier = Modifier.baselineAt(x = 54.dp, baseline = 51.5.dp))
        }
        Box(Modifier.fillMaxWidth().height(51.dp)) {
            Text("Demand heat map", style = ds(15f, 800), modifier = Modifier.baselineAt(baseline = 34.dp))
            Row(Modifier.align(Alignment.TopEnd).padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                WINDOWS.forEach { (code, label) ->
                    val on = code == window
                    Box(
                        Modifier.height(29.dp).clip(CircleShape).background(if (on) Yellow else White).border(1.dp, if (on) Yellow else Line, CircleShape)
                            .clickable { window = code }.padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text(label, style = ds(12f, 800)) }
                }
            }
        }
        HeatMap(tools?.zones.orEmpty())
        Box(Modifier.fillMaxWidth().height(22.dp)) {
            Text("Quiet", style = ds(11f, 800), color = Muted, modifier = Modifier.baselineAt(x = 2.dp, baseline = 19.dp))
            Box(
                Modifier.at(x = 42.dp, y = 11.dp).width(239.dp).height(8.dp).clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(HeatQuiet, HeatBusy, HeatVeryBusy))),
            )
            Text("Very busy", style = ds(11f, 800), color = Muted, modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = 19.dp))
        }
        (state as? UIResponse.Error)?.let { Text(it.error, style = ds(12f, 600), color = Danger, modifier = Modifier.padding(top = 12.dp)) }

        val zones = tools?.zones.orEmpty().filter { it.level != "QUIET" }.sortedByDescending { it.multiplier }.take(3)
        if (zones.isNotEmpty()) {
            Text("BEST ZONES RIGHT NOW", style = ds(12f, 800, 0.6f), color = Muted, modifier = Modifier.paddingFromBaseline(top = 35.dp, bottom = 10.dp))
            zones.forEach { zone ->
                Box(
                    Modifier.fillMaxWidth().height(52.dp).clickable {
                        uri.openUri("https://www.google.com/maps/dir/?api=1&destination=" + (zone.name + ", Jos").replace(" ", "+"))
                    },
                ) {
                    Box(Modifier.at(y = 20.5.dp).size(12.dp).clip(CircleShape).background(if (zone.level == "VERY_BUSY") HeatVeryBusy else HeatBusy))
                    Text(zone.name, style = ds(12f, 800), modifier = Modifier.baselineAt(x = 22.dp, baseline = 24.dp))
                    Text(
                        listOfNotNull(if (zone.level == "VERY_BUSY") "Very busy" else "Busy", "fares ×${zone.multiplier}", zone.minutesAway?.let { "$it min away" }).joinToString(" · "),
                        style = ds(11f, 400), color = Muted, modifier = Modifier.baselineAt(x = 22.dp, baseline = 38.dp),
                    )
                    Icon(TinIcons.Route, contentDescription = "Directions to ${zone.name}", tint = Ink, modifier = Modifier.align(Alignment.CenterEnd).size(16.dp))
                    Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(1.dp).background(Line))
                }
            }
        }
        tools?.services?.let { s ->
            val on = listOf(s.rides, s.errands, s.deliveries, s.goAndCome, s.scheduled).count { it }
            Text("SERVICES I WANT", style = ds(12f, 800, 0.6f), color = Muted, modifier = Modifier.paddingFromBaseline(top = 33.dp))
            Text("$on of 5 on. You only get requests for the services switched on.", style = ds(11f, 400), color = Muted,
                modifier = Modifier.paddingFromBaseline(top = 18.dp, bottom = 8.dp))
            val save = { new: DriverServices -> scope.launch { viewModel.setServices(window, new)?.let { AppToast.showMessage(it, isError = true) } }; Unit }
            ServiceRow("Ride requests", "Car, keke and motorcycle rides", TinIcons.Route, s.rides) { save(s.copy(rides = it)) }
            ServiceRow("Aika errands", "Buy for me, home service, inspection", TinIcons.Bag, s.errands) { save(s.copy(errands = it)) }
            ServiceRow("Deliveries", "Parcels and documents", TinIcons.Send, s.deliveries) { save(s.copy(deliveries = it)) }
            ServiceRow("Go & Come", "Wait for the passenger and bring them back", TinIcons.SwapVertical, s.goAndCome) { save(s.copy(goAndCome = it)) }
            ServiceRow("Scheduled rides", "Pre-booked pickups", TinIcons.Calendar, s.scheduled) { save(s.copy(scheduled = it)) }
        }
        Spacer(Modifier.height(24.dp))
    }
}

/** The heat map (design: 350 × 250, r20): streets, a soft red-to-yellow spot per zone with its label, and you (blue). */
@Composable
private fun HeatMap(zones: List<DemandZone>) {
    BoxWithConstraints(Modifier.fillMaxWidth().height(250.dp).clip(RoundedCornerShape(20.dp)).background(HeatMapFill)) {
        val w = maxWidth
        Canvas(Modifier.fillMaxSize()) {
            val sx = size.width / 350f
            val sy = size.height / 250f
            fun p(x: Float, y: Float) = Offset(x * sx, y * sy)
            listOf(listOf(-5f, 110f, 355f, 70f), listOf(50f, -5f, 110f, 255f), listOf(-5f, 190f, 355f, 165f), listOf(230f, -5f, 280f, 255f))
                .forEach { (x1, y1, x2, y2) -> drawLine(White, p(x1, y1), p(x2, y2), 8f * sx, cap = StrokeCap.Round) }
            zones.forEach { z ->
                val c = Offset(z.x * size.width, z.y * size.height)
                val radius = (40f + 40f * z.heat) * sx
                drawCircle(
                    Brush.radialGradient(
                        0f to HeatVeryBusy.copy(alpha = 0.85f), 0.45f to HeatBusy.copy(alpha = 0.55f), 1f to HeatQuiet.copy(alpha = 0f),
                        center = c, radius = radius,
                    ),
                    radius, c,
                )
            }
            // You: the driver's position is the middle of the map
            val me = p(190f, 165f)
            drawCircle(NavBlue.copy(alpha = 0.25f), 16f * sx, me)
            drawCircle(White, 9f * sx, me)
            drawCircle(NavBlue, 7f * sx, me)
        }
        zones.forEach { z ->
            Box(
                Modifier.offset(x = w * z.x - 36.dp, y = 250.dp * z.y - 10.dp).width(72.dp).height(20.dp).clip(RoundedCornerShape(10.dp)).background(Ink),
                contentAlignment = Alignment.Center,
            ) { Text("${z.short ?: z.name} ×${z.multiplier}", style = ds(9f, 800), color = Yellow, maxLines = 1, textAlign = TextAlign.Center) }
        }
    }
}

/** A service (design: 58 tall; 38 tile, yellow when on; green toggle). */
@Composable
private fun ServiceRow(title: String, subtitle: String, icon: ImageVector, on: Boolean, onChange: (Boolean) -> Unit) {
    Box(Modifier.fillMaxWidth().height(58.dp).clickable { onChange(!on) }) {
        Box(Modifier.at(y = 10.5.dp).size(38.dp).clip(RoundedCornerShape(12.dp)).background(if (on) Yellow else CardFill), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Ink, modifier = Modifier.size(17.dp))
        }
        Text(title, style = ds(14f, 800), modifier = Modifier.baselineAt(x = 48.dp, baseline = 28.dp))
        Text(subtitle, style = ds(11f, 400), color = Muted, modifier = Modifier.baselineAt(x = 48.dp, baseline = 42.dp))
        AppToggle(on, onChange, modifier = Modifier.align(Alignment.TopEnd).padding(top = 15.5.dp))
        Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(1.dp).background(Line))
    }
}
