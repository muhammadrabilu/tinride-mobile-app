package com.tinride.ui.screens.errand

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.tinride.core.util.AppToast
import com.tinride.core.util.naira
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.data.local.model.Aika
import com.tinride.shared.ui.component.BackButton
import com.tinride.shared.ui.component.InitialsAvatar
import com.tinride.shared.ui.component.at
import com.tinride.shared.ui.component.baselineAt
import com.tinride.shared.ui.component.ds
import com.tinride.shared.ui.icon.TinIcons
import com.tinride.shared.ui.theme.CardFill
import com.tinride.shared.ui.theme.Danger
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.Line
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.SuccessBadgeFill
import com.tinride.shared.ui.theme.SuccessBadgeText
import com.tinride.shared.ui.theme.UnavailableFill
import com.tinride.shared.ui.theme.UnavailableText
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow
import com.tinride.ui.screens.home.HomeScreenDestination
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel

@Serializable
object AikaPickScreenDestination

private val FILTERS = listOf("all" to "All Aikas", "available" to "Available now", "top" to "Top rated", "hausa" to "Speaks Hausa")

/**
 * Design 24 Choose your Aika: the errand and its cash fare, filters, then each Aika (photo, age, verified, rating,
 * jobs, years, what they do, available or back in). Tapping an available Aika sends the errand (POST /errands).
 */
@Composable
fun AikaPickScreen(navController: NavController, viewModel: ErrandViewModel = koinViewModel()) {
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val estimate by viewModel.estimate.collectAsStateWithLifecycle()
    val aikas by viewModel.aikas.collectAsStateWithLifecycle()
    val request by viewModel.request.collectAsStateWithLifecycle()
    var filter by rememberSaveable { mutableStateOf("all") }
    var sendingTo by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(filter) { viewModel.loadAikas(filter) }
    LaunchedEffect(request) {
        when (val r = request) {
            is UIResponse.Success -> {
                val id = r.data?.id ?: return@LaunchedEffect
                viewModel.resetRequest()
                navController.navigate(ErrandTrackScreenDestination(id)) { popUpTo<HomeScreenDestination>() }
            }
            is UIResponse.Error -> { AppToast.showMessage(r.error, isError = true); viewModel.resetRequest(); sendingTo = null }
            else -> Unit
        }
    }
    val est = (estimate as? UIResponse.Success)?.data

    Column(Modifier.fillMaxSize().background(White).statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Box(Modifier.fillMaxWidth().height(74.dp)) {
            BackButton({ navController.popBackStack() }, modifier = Modifier.at(y = 22.dp))
            Text("Choose your Aika", style = ds(20f, 800, -0.5f), modifier = Modifier.baselineAt(x = 54.dp, baseline = 43.dp))
            Text("Approved by Tin Ride · pick who helps you", style = ds(11f, 400), color = Muted, modifier = Modifier.baselineAt(x = 54.dp, baseline = 60.dp))
        }
        // The errand (design: ink 350 × 79, r20)
        Box(Modifier.fillMaxWidth().height(79.dp).clip(RoundedCornerShape(20.dp)).background(Ink).padding(horizontal = 16.dp)) {
            Box(Modifier.align(Alignment.CenterStart).size(42.dp).clip(RoundedCornerShape(13.dp)).background(Yellow), contentAlignment = Alignment.Center) {
                Icon(TinIcons.Bag, null, tint = Ink, modifier = Modifier.size(20.dp))
            }
            val lines = listOf(
                listOfNotNull(draft.need.label, draft.shopping.takeIf { draft.need.name == "BUY_FOR_ME" }).joinToString(" · "),
                listOfNotNull(draft.size.label, est?.distanceKm?.let { "${oneDecimal(it)} km" }, "${draft.weightKg} kg").joinToString(" · "),
                listOfNotNull(draft.shop?.takeIf { it.isNotBlank() } ?: if (draft.need.name == "BUY_FOR_ME") "Best shop" else null, draft.deliverTo?.name).joinToString(" → "),
            )
            Text(lines[0], style = ds(12f, 800), color = White, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 80.dp).baselineAt(x = 54.dp, baseline = 28.dp))
            Text(lines[1], style = ds(11f, 400), color = White, modifier = Modifier.padding(end = 80.dp).baselineAt(x = 54.dp, baseline = 44.dp))
            Text(lines[2], style = ds(11f, 400), color = White, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 80.dp).baselineAt(x = 54.dp, baseline = 60.dp))
            Text(est?.total?.let(::naira) ?: "—", style = ds(17f, 800), color = Yellow, modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = 39.dp))
            Text("cash", style = ds(11f, 400), color = White, modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = 54.dp))
        }
        Row(Modifier.padding(top = 12.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FILTERS.forEach { (code, label) ->
                val on = code == filter
                Box(
                    Modifier.height(33.dp).clip(CircleShape).background(if (on) Yellow else White).border(1.dp, if (on) Yellow else Line, CircleShape)
                        .clickable { filter = code }.padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(label, style = ds(12f, 800)) }
            }
        }
        Spacer(Modifier.height(14.dp))
        when (val state = aikas) {
            is UIResponse.Error -> Text(state.error, style = ds(12f, 600), color = Danger, modifier = Modifier.padding(vertical = 12.dp))
            is UIResponse.Success -> {
                val list = state.data.orEmpty()
                if (list.isEmpty()) Text("No Aika matches this filter right now. Try All Aikas.", style = ds(12f, 600), color = Muted, modifier = Modifier.padding(vertical = 12.dp))
                list.forEach { aika ->
                    AikaCard(aika, sending = sendingTo == aika.id) {
                        if (sendingTo == null) { sendingTo = aika.id; viewModel.send(aika.id) }
                    }
                }
            }
            else -> Unit
        }
        TrustNote("Aikas are Tin Ride staff, not open-market riders. Each one is ID-checked, guarantor-verified and trained at our office.", Modifier)
        Spacer(Modifier.height(24.dp))
    }
}

/** An Aika (design: 350 × 121, r18). Unavailable ones are faded and can't be picked. */
@Composable
private fun AikaCard(aika: Aika, sending: Boolean, onPick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        Modifier.padding(bottom = 10.dp).fillMaxWidth().height(121.dp).clip(shape).background(White).border(1.dp, Line, shape)
            .clickable(enabled = aika.available, onClick = onPick),
    ) {
        Box(Modifier.fillMaxSize().alpha(if (aika.available) 1f else 0.5f)) {
            AikaPhoto(aika, 66.dp, 20.dp, Modifier.at(13.dp, 13.dp))
            Row(Modifier.at(x = 91.dp).paddingFromBaseline(top = 29.dp)) {
                Text(aika.name, style = ds(16f, 800), maxLines = 1, modifier = Modifier.alignByBaseline())
                // The age sits 2 above the name's baseline on the design
                aika.age?.let { Text(" · $it", style = ds(11f, 700), color = Muted, modifier = Modifier.alignByBaseline().offset(y = (-2).dp)) }
            }
            VerifiedPill(Modifier.at(91.dp, 37.dp))
            Icon(TinIcons.Star, null, tint = Yellow, modifier = Modifier.at(91.dp, 62.dp).size(11.dp))
            Row(Modifier.at(x = 105.4.dp).paddingFromBaseline(top = 71.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(aika.rating?.toString() ?: "New", style = ds(11f, 800), modifier = Modifier.alignByBaseline().padding(end = 5.dp))
                aika.jobs?.let { Text("$it jobs", style = ds(11f, 400), color = Muted, modifier = Modifier.alignByBaseline()) }
                aika.years?.let { Text("· $it yrs", style = ds(11f, 400), color = Muted, modifier = Modifier.alignByBaseline()) }
            }
            val (label, fill, color) = if (aika.available) Triple("Available", SuccessBadgeFill, SuccessBadgeText) else Triple("Unavailable", UnavailableFill, UnavailableText)
            Box(
                Modifier.align(Alignment.TopEnd).padding(top = 14.dp, end = 13.dp).height(19.dp).clip(CircleShape).background(fill).padding(horizontal = 9.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label, style = ds(10.5f, 800), color = color) }
            val eta = if (aika.available) aika.etaMin?.let { "~$it min away" } else aika.backInMin?.let { "Back in ~$it min" }
            eta?.let {
                Text(it, style = ds(11f, if (aika.available) 800 else 400), color = if (aika.available) Ink else Muted,
                    modifier = Modifier.align(Alignment.TopEnd).padding(end = 13.dp).paddingFromBaseline(top = 50.dp))
            }
            Row(Modifier.at(13.dp, 89.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                aika.skills.forEach { skill ->
                    Box(Modifier.height(19.dp).clip(CircleShape).background(CardFill).padding(horizontal = 9.dp), contentAlignment = Alignment.Center) {
                        Text(skill.label, style = ds(10.5f, 800))
                    }
                }
            }
        }
        if (sending) CircularProgressIndicator(color = Ink, strokeWidth = 2.dp, modifier = Modifier.align(Alignment.BottomEnd).padding(13.dp).size(18.dp))
    }
}

/** The Aika's photo (or initials), rounded, with the ink tick of a verified Aika at the bottom right. */
@Composable
internal fun AikaPhoto(aika: Aika, size: Dp, corner: Dp, modifier: Modifier) {
    Box(modifier.size(size + 7.dp)) {
        Box(Modifier.size(size).clip(RoundedCornerShape(corner)).background(Yellow)) {
            if (aika.photo != null) {
                AsyncImage(aika.photo, contentDescription = aika.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                InitialsAvatar(aika.name, size = size, corner = corner, fill = Yellow, textColor = Ink)
            }
        }
        Box(
            Modifier.align(Alignment.BottomEnd).size(18.dp).clip(CircleShape).background(Ink).border(2.dp, White, CircleShape),
            contentAlignment = Alignment.Center,
        ) { Icon(TinIcons.Check, contentDescription = "Verified", tint = Yellow, modifier = Modifier.size(9.dp)) }
    }
}

/** "Verified by Tin Ride" (design: ink, 18 tall, shield and yellow 10 px text). */
@Composable
internal fun VerifiedPill(modifier: Modifier) {
    Row(
        modifier.height(18.dp).clip(CircleShape).background(Ink).padding(start = 8.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(TinIcons.Shield, null, tint = Yellow, modifier = Modifier.size(10.dp))
        Text("Verified by Tin Ride", style = ds(10f, 800), color = Yellow)
    }
}
