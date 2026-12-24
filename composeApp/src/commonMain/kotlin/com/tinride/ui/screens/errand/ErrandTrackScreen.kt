package com.tinride.ui.screens.errand

import com.tinride.ui.screens.component.MapContent
import com.tinride.ui.screens.component.TinMap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.tinride.core.util.AppToast
import com.tinride.core.util.naira
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.data.local.model.Errand
import com.tinride.shared.data.local.model.ErrandNeed
import com.tinride.shared.ui.component.AppButton
import com.tinride.shared.ui.component.BackButton
import com.tinride.shared.ui.component.BackButtonOn
import com.tinride.shared.ui.component.ButtonStyle
import com.tinride.shared.ui.component.at
import com.tinride.shared.ui.component.baselineAt
import com.tinride.shared.ui.component.designBottom
import com.tinride.shared.ui.component.ds
import com.tinride.shared.ui.icon.TinIcons
import com.tinride.shared.ui.theme.CardFill
import com.tinride.shared.ui.theme.Danger
import com.tinride.shared.ui.theme.DoneGreen
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.Line
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.SeatEdge
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow
import com.tinride.ui.TopLevelDestination
import com.tinride.ui.navigateToTab
import com.tinride.ui.screens.component.MapPlaceholder
import com.tinride.ui.screens.component.MapScene
import com.tinride.ui.screens.home.HomeScreenDestination
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel

@Serializable
data class ErrandTrackScreenDestination(val id: String)

private val STEPS = listOf(
    "REQUESTED" to ("Request sent" to "Tin Ride confirms your Aika"),
    "ON_THE_WAY" to ("On his way" to "Heading to the pickup point"),
    "ARRIVED" to ("Arrived" to "Show your code, check the ID card"),
    "IN_PROGRESS" to ("Job in progress" to "Photo proof sent at each step"),
    "COMPLETED" to ("Completed" to "Pay cash, rate your Aika"),
)

/**
 * Design 25 Aika tracking: map with the Aika on the route and the status pill; the Aika; progress; the errand; once
 * completed, pay in cash and rate. Refreshes every 10 seconds until the errand ends.
 */
@Composable
fun ErrandTrackScreen(navController: NavController, id: String, viewModel: ErrandViewModel = koinViewModel()) {
    val state by viewModel.errand.collectAsStateWithLifecycle()
    val errand = (state as? UIResponse.Success)?.data?.takeIf { it.id == id }
    LaunchedEffect(id) {
        while (true) {
            viewModel.load(id)
            delay(10_000)
            val status = (viewModel.errand.value as? UIResponse.Success)?.data?.status
            if (status == "COMPLETED" || status == "CANCELLED") break
        }
    }
    val back = { navController.navigate(HomeScreenDestination) { popUpTo<HomeScreenDestination> { inclusive = true } } }

    Box(Modifier.fillMaxSize().background(White)) {
        val inset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        // Errands don't carry positions yet: the map shows the area and where you are
        TinMap(MapContent(showMyLocation = true), Modifier.fillMaxWidth().height(inset + 300.dp), topInset = inset) {
            MapPlaceholder(
                Modifier.fillMaxWidth().height(inset + 300.dp), MapScene.Errand,
                progress = errand?.progress ?: progressOf(errand?.status), topInset = inset,
            )
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Box(Modifier.fillMaxWidth().statusBarsPadding().height(274.dp)) {
                BackButton({ back() }, on = BackButtonOn.White, modifier = Modifier.at(20.dp, 22.dp))
                errand?.let { StatusPill(it.status, Modifier.align(Alignment.TopEnd).padding(top = 30.dp, end = 20.dp)) }
            }
            Column(
                Modifier.fillMaxWidth().shadow(24.dp, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(White, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).padding(horizontal = 20.dp),
            ) {
                when {
                    errand != null -> Body(errand, viewModel, navController)
                    state is UIResponse.Error -> Text((state as UIResponse.Error).error, style = ds(12f, 600), color = Danger, modifier = Modifier.padding(vertical = 24.dp))
                    else -> Spacer(Modifier.height(400.dp))
                }
            }
        }
    }
}

@Composable
private fun Body(errand: Errand, viewModel: ErrandViewModel, navController: NavController) {
    val aika = errand.aika
    // The Aika (design: 60 photo at y 290, name baseline 308, pill 315, details 347; positions minus the sheet's 274)
    Box(Modifier.fillMaxWidth().height(88.dp)) {
        AikaPhoto(aika, 60.dp, 18.dp, Modifier.at(y = 16.dp))
        Text(aika.name, style = ds(18f, 800), modifier = Modifier.baselineAt(x = 72.dp, baseline = 34.dp))
        VerifiedPill(Modifier.at(72.dp, 41.dp))
        Text(
            listOfNotNull(aika.rating?.let { "★ $it" }, aika.jobs?.let { "$it jobs" }, aika.aikaId?.let { "Aika ID $it" }).joinToString(" · "),
            style = ds(11f, 400), color = Muted, modifier = Modifier.baselineAt(x = 72.dp, baseline = 73.dp),
        )
    }
    Progress(errand.status)
    OrderCard(errand)
    if (errand.status == "COMPLETED") {
        PayAndRate(errand) { stars -> viewModel.rate(errand.id, stars) { AppToast.showMessage(it, isError = true) } }
        Spacer(Modifier.height(82.dp))
        AppButton("Order another errand", textStyle = ds(15f, 800)) {
            viewModel.reset()
            navController.navigate(ErrandScreenDestination) { popUpTo<HomeScreenDestination>() }
        }
        AppButton(
            "View in Activity", style = ButtonStyle.Outline, textStyle = ds(15f, 800),
            modifier = Modifier.padding(top = 12.dp, bottom = designBottom(16.dp)).fillMaxWidth(),
        ) { navController.navigateToTab(TopLevelDestination.Activity.route) }
    } else {
        Spacer(Modifier.height(designBottom(24.dp)))
    }
}

/** Status pill (design: ink, 33 tall, yellow dot and text). */
@Composable
private fun StatusPill(status: String, modifier: Modifier) {
    val text = STEPS.firstOrNull { it.first == status }?.second?.first ?: if (status == "CANCELLED") "Cancelled" else status
    Row(
        modifier.height(33.dp).clip(CircleShape).background(Ink).padding(start = 14.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(if (status == "CANCELLED") Danger else Yellow))
        Text(text, style = ds(12f, 800), color = Yellow)
    }
}

/** Five steps, 39 apart: done ink with a tick, the current one yellow, the rest outlined (design: 350 × 247, r18). */
@Composable
private fun Progress(status: String) {
    val current = STEPS.indexOfFirst { it.first == status }
    val shape = RoundedCornerShape(18.dp)
    Box(Modifier.fillMaxWidth().height(247.dp).clip(shape).background(White).border(1.dp, Line, shape).padding(horizontal = 15.dp)) {
        Text("PROGRESS", style = ds(11f, 800, 0.5f), color = Muted, modifier = Modifier.baselineAt(baseline = 26.dp))
        STEPS.forEachIndexed { i, (_, step) ->
            val done = current >= 0 && (i < current || (i == current && status == "COMPLETED"))
            val now = i == current && status != "COMPLETED"
            Box(
                Modifier.at(y = (43 + 39 * i).dp).size(20.dp).clip(CircleShape)
                    .background(if (done) Ink else if (now) Yellow else White)
                    .then(if (!done && !now) Modifier.border(2.dp, Line, CircleShape) else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                if (done) Icon(TinIcons.Check, null, tint = White, modifier = Modifier.size(11.dp))
                if (now) Box(Modifier.size(6.dp).clip(CircleShape).background(Ink))
            }
            Text(step.first, style = ds(12f, 800), color = if (done || now) Ink else Muted, modifier = Modifier.baselineAt(x = 30.dp, baseline = (54 + 39 * i).dp))
            Text(step.second, style = ds(11f, 400), color = Muted, modifier = Modifier.baselineAt(x = 30.dp, baseline = (68 + 39 * i).dp))
        }
    }
}

/** The errand (design: card fill 350 × 174, r18): what, size, code and fare; the note; buy at → deliver to. */
@Composable
private fun OrderCard(errand: Errand) {
    val r = errand.request
    val shape = RoundedCornerShape(18.dp)
    Box(Modifier.padding(top = 12.dp).fillMaxWidth().clip(shape).background(CardFill).border(1.dp, Line, shape).padding(horizontal = 15.dp)) {
        Box(Modifier.at(y = 15.dp).size(36.dp).clip(RoundedCornerShape(12.dp)).background(Yellow), contentAlignment = Alignment.Center) {
            Icon(TinIcons.Bag, null, tint = Ink, modifier = Modifier.size(18.dp))
        }
        Text(listOfNotNull(r.need.label, r.shopping.takeIf { r.need == ErrandNeed.BUY_FOR_ME }).joinToString(" · "), style = ds(12f, 800),
            modifier = Modifier.padding(end = 70.dp).baselineAt(x = 46.dp, baseline = 30.5.dp))
        Text(listOfNotNull(r.size.label, errand.distanceKm?.let { "${oneDecimal(it)} km" }, "${r.weightKg} kg", errand.code.ifEmpty { null }).joinToString(" · "),
            style = ds(11f, 400), color = Muted, modifier = Modifier.baselineAt(x = 46.dp, baseline = 44.5.dp))
        Text(naira(errand.total), style = ds(14f, 800), modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = 38.5.dp))
        Column(Modifier.padding(bottom = 18.dp)) {
            r.note?.let { Text("“$it”", style = ds(12f, 600, lineHeight = 15f), modifier = Modifier.paddingFromBaseline(top = 72.dp)) }
            val from = r.shop?.takeIf { it.isNotBlank() } ?: if (r.need == ErrandNeed.BUY_FOR_ME) "Best shop (Aika picks)" else null
            from?.let {
                Box(Modifier.padding(top = 4.dp)) {
                    Box(Modifier.at(y = 7.dp).size(10.dp).clip(CircleShape).background(Yellow).border(2.dp, Ink, CircleShape))
                    Column(Modifier.padding(start = 20.dp)) {
                        Text("Buy at", style = ds(11f, 400), color = Muted, modifier = Modifier.paddingFromBaseline(top = 16.dp))
                        Text(it, style = ds(12f, 800), modifier = Modifier.paddingFromBaseline(top = 14.dp))
                    }
                }
                Box(Modifier.padding(start = 4.dp).width(2.dp).height(12.dp).background(SeatEdge))
            }
            r.deliverTo?.let {
                Box {
                    Box(Modifier.at(y = 3.dp).size(10.dp).clip(RoundedCornerShape(3.dp)).background(Ink))
                    Column(Modifier.padding(start = 20.dp)) {
                        Text("Deliver to", style = ds(11f, 400), color = Muted, modifier = Modifier.paddingFromBaseline(top = 13.dp))
                        Text(it.name, style = ds(12f, 800), modifier = Modifier.paddingFromBaseline(top = 14.dp))
                    }
                }
            }
        }
    }
}

/** Completed: the green tick, "Pay Ibrahim ₦1,630 cash", and five stars to rate (design: 350 × 187, r18). */
@Composable
private fun PayAndRate(errand: Errand, onRate: (Int) -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier.padding(top = 12.dp).fillMaxWidth().height(187.dp).clip(shape).background(White).border(1.dp, Line, shape),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.padding(top = 15.dp).size(56.dp).clip(CircleShape).background(DoneGreen), contentAlignment = Alignment.Center) {
            Icon(TinIcons.Check, contentDescription = null, tint = White, modifier = Modifier.size(26.dp))
        }
        Text("Pay ${errand.aika.name.substringBefore(' ')} ${naira(errand.total)} cash", style = ds(19f, 800), textAlign = TextAlign.Center,
            modifier = Modifier.paddingFromBaseline(top = 27.dp))
        Text(if (errand.rating == null) "Rate your Aika" else "Thanks for rating", style = ds(11f, 400), color = Muted, modifier = Modifier.paddingFromBaseline(top = 19.dp))
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            (1..5).forEach { n ->
                val filled = (errand.rating ?: 0) >= n
                Box(Modifier.size(40.dp).clickable(enabled = errand.rating == null) { onRate(n) }, contentAlignment = Alignment.Center) {
                    Text(if (filled) "★" else "☆", style = ds(34f, 400), color = if (filled) Yellow else Ink, modifier = Modifier.offset(y = (-2).dp))
                }
            }
        }
    }
}

/** Where the Aika is on the drawn route for each status, when the server sends no progress. */
private fun progressOf(status: String?) = when (status) {
    "ON_THE_WAY" -> 0.25f
    "ARRIVED" -> 0.45f
    "IN_PROGRESS" -> 0.7f
    "COMPLETED" -> 1f
    else -> 0f
}
