package com.tinride.ui.screens.booking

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
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.tinride.shared.ui.icon.TinIcons
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.tinride.shared.ui.theme.Placeholder
import com.tinride.shared.ui.theme.WarningBadgeText
import com.tinride.shared.ui.theme.Yellow
import com.tinride.ui.screens.passenger.ScheduleScreenDestination
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.tinride.core.util.AppToast
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.data.local.model.Place
import com.tinride.shared.data.local.model.SavedPlace
import com.tinride.shared.ui.component.AppButton
import com.tinride.shared.ui.component.AppCard
import com.tinride.shared.ui.component.AppTextField
import com.tinride.shared.ui.component.Eyebrow
import com.tinride.shared.ui.component.LineDivider
import com.tinride.shared.ui.component.PageHeader
import com.tinride.shared.ui.component.ScreenPadding
import com.tinride.shared.ui.theme.CardFill
import com.tinride.shared.ui.theme.Danger
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.Line
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.White
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel

@Serializable
object PlacesScreenDestination

private enum class RouteField { Pickup, Dropoff }

/**
 * Spec 19 "Your route": pickup and destination, saved places, recent places and search. Picking a place fills the
 * field being edited; once both are set it opens Book.
 *
 * Not yet: current location (needs the location permission and the map provider), "Set location on map", and
 * editing saved places. Until there's GPS the pickup is chosen like the destination.
 */
@Composable
fun PlacesScreen(navController: NavController, viewModel: PlacesViewModel = koinViewModel()) {
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val saved by viewModel.saved.collectAsStateWithLifecycle()
    val recent by viewModel.recent.collectAsStateWithLifecycle()
    val results by viewModel.results.collectAsStateWithLifecycle()

    // Start on the field that's empty: the destination, unless the pickup is missing too and was tapped
    // (an errand only needs the delivery address, so it always starts there)
    var editing by rememberSaveable { mutableStateOf(if (draft.pickup == null && !draft.forErrand) RouteField.Pickup else RouteField.Dropoff) }
    var query by rememberSaveable { mutableStateOf("") }
    val pickupFocus = remember { FocusRequester() }
    val dropoffFocus = remember { FocusRequester() }

    // No focus on open (design 19 shows no keyboard); a tap on a field, chip or place starts editing
    LaunchedEffect(Unit) { viewModel.load() }
    // Waits for a pause in typing before searching
    LaunchedEffect(query) {
        if (query.isNotBlank()) delay(350)
        viewModel.search(query)
    }

    fun choose(place: Place) {
        val pickupSet = editing == RouteField.Pickup
        if (pickupSet) viewModel.setPickup(place) else viewModel.setDropoff(place)
        query = ""
        val other = if (pickupSet) draft.dropoff else draft.pickup
        if (draft.forErrand && !pickupSet) {
            navController.popBackStack()
        } else if (other != null) {
            navController.navigate(if (draft.forSchedule) ScheduleScreenDestination else BookScreenDestination)
        } else {
            editing = if (pickupSet) RouteField.Dropoff else RouteField.Pickup
            (if (pickupSet) dropoffFocus else pickupFocus).requestFocus()
        }
    }

    Column(Modifier.fillMaxSize().background(White).imePadding()) {
        PageHeader("Your route", onBack = { navController.popBackStack() }, bottom = 10.dp)

        // Route card (design: 350 × 126, r18): markers, the two fields, swap
        AppCard(Modifier.fillMaxWidth().padding(horizontal = ScreenPadding), padding = 0.dp) {
            Row(
                Modifier.padding(start = 15.dp, end = 13.dp, top = 13.dp, bottom = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RouteMarkers(Modifier.height(68.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RouteField(
                        value = if (editing == RouteField.Pickup) query else draft.pickup?.name.orEmpty(),
                        placeholder = "Pickup point",
                        focus = pickupFocus,
                        onValueChange = { query = it },
                    ) {
                        if (editing != RouteField.Pickup) {
                            editing = RouteField.Pickup
                            query = ""
                        }
                    }
                    RouteField(
                        value = if (editing == RouteField.Dropoff) query else draft.dropoff?.name.orEmpty(),
                        placeholder = "Where are you going?",
                        focus = dropoffFocus,
                        onValueChange = { query = it },
                    ) {
                        if (editing != RouteField.Dropoff) {
                            editing = RouteField.Dropoff
                            query = ""
                        }
                    }
                }
                Box(
                    Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(CardFill)
                        .border(1.dp, Line, RoundedCornerShape(14.dp)).clickable { viewModel.swap() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(TinIcons.SwapVertical, contentDescription = "Swap pickup and destination", tint = Ink, modifier = Modifier.size(18.dp))
                }
            }
        }

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 13.4.dp),
        ) {
            if (query.isNotBlank()) {
                Eyebrow("Results", Modifier.padding(horizontal = ScreenPadding), size = 12.sp)
                PlaceList(results, empty = "No places match \"$query\". Try a street, market or landmark.", icon = TinIcons.PinPlaces, onPick = ::choose)
            } else {
                val savedPlaces = (saved as? UIResponse.Success)?.data.orEmpty().filter { it.place != null }
                val soonEdit = { AppToast.showMessage("Editing saved places is coming soon.") }
                Row(Modifier.padding(horizontal = ScreenPadding), verticalAlignment = Alignment.CenterVertically) {
                    Eyebrow("Saved places", Modifier.weight(1f), size = 12.sp)
                    Text("Edit", style = MaterialTheme.typography.labelMedium, color = WarningBadgeText, modifier = Modifier.clickable(onClick = soonEdit))
                }
                // Saved chips, then dashed "Set" chips for the usual places not saved yet, then "Add"
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).padding(start = ScreenPadding, end = ScreenPadding, top = 8.8.dp, bottom = 11.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    savedPlaces.forEach { saved -> SavedChip(saved.label, savedIcon(saved.label)) { saved.place?.let(::choose) } }
                    val have = savedPlaces.map { it.label.trim().lowercase() }.toSet()
                    USUAL_PLACES.filter { it.lowercase() !in have }.forEach { label ->
                        SavedChip(label, savedIcon(label), unset = true, onClick = soonEdit)
                    }
                    SavedChip("Add", TinIcons.Plus, unset = true, onClick = soonEdit)
                }
                PlaceRow(
                    title = "Set location on map",
                    subtitle = "Drag the map to pin the exact spot",
                    icon = TinIcons.PinPlaces,
                ) { AppToast.showMessage("Picking a spot on the map is coming soon.") }
                savedPlaces.forEach { saved ->
                    PlaceRow(saved.label, saved.place?.address ?: saved.place?.name, savedIcon(saved.label)) { saved.place?.let(::choose) }
                }
                (saved as? UIResponse.Error)?.let {
                    Text(it.error, style = MaterialTheme.typography.bodySmall, color = Danger, modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 8.dp))
                }

                Eyebrow("Recent", Modifier.padding(horizontal = ScreenPadding).paddingFromBaseline(top = 29.dp, bottom = 5.dp), size = 12.sp)
                PlaceList(recent, empty = "Places you ride to will show here.", icon = TinIcons.Clock, iconSize = 18.dp, onPick = ::choose)
            }
        }

        AppButton(
            text = if (draft.complete) "See prices" else "Enter where you are going",
            enabled = draft.complete,
            modifier = Modifier.navigationBarsPadding().padding(horizontal = ScreenPadding, vertical = 12.dp).fillMaxWidth(),
        ) { navController.navigate(if (draft.forSchedule) ScheduleScreenDestination else BookScreenDestination) }
    }
}

/** The usual saved places offered as "Set" chips until the passenger saves them (design: Church, Mosque). */
private val USUAL_PLACES = listOf("Home", "Office", "Church", "Mosque")

/** A route field (design: 46 tall, r14, card fill, 1 px line, 15 px Bold). */
@Composable
private fun RouteField(
    value: String,
    placeholder: String,
    focus: FocusRequester,
    onValueChange: (String) -> Unit,
    onFocused: () -> Unit,
) {
    AppTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = placeholder,
        height = 46.dp,
        borderWidth = 1.dp,
        placeholderColor = Placeholder,
        fieldModifier = Modifier.focusRequester(focus).onFocusChanged { if (it.isFocused) onFocused() },
    )
}

@Composable
private fun PlaceList(state: UIResponse<List<Place>>, empty: String, icon: ImageVector, iconSize: androidx.compose.ui.unit.Dp = 19.dp, onPick: (Place) -> Unit) {
    val note = Modifier.padding(horizontal = ScreenPadding, vertical = 12.dp)
    when (state) {
        is UIResponse.Loading -> if (state.isLoading) Text("Searching…", style = MaterialTheme.typography.bodySmall, color = Muted, modifier = note)
        is UIResponse.Error -> Text(state.error, style = MaterialTheme.typography.bodySmall, color = Danger, modifier = note)
        is UIResponse.Success -> {
            val places = state.data.orEmpty()
            if (places.isEmpty()) Text(empty, style = MaterialTheme.typography.bodySmall, color = Muted, modifier = note)
            places.forEach { place -> PlaceRow(place.name, place.address, icon, iconSize) { onPick(place) } }
        }
    }
}

/** A place row (design: 64 tall + 1 px divider; 40 round icon at 2,12; 12 px ExtraBold title, 11 px subtitle). */
@Composable
private fun PlaceRow(title: String, subtitle: String?, icon: ImageVector, iconSize: androidx.compose.ui.unit.Dp = 19.dp, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = ScreenPadding)) {
        Box(Modifier.fillMaxWidth().height(64.dp)) {
            Box(Modifier.padding(start = 2.dp, top = 12.dp).size(40.dp).clip(CircleShape).background(CardFill), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = Ink, modifier = Modifier.size(iconSize))
            }
            Text(title, style = MaterialTheme.typography.labelMedium, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 52.dp).paddingFromBaseline(top = 29.5.dp))
            subtitle?.let {
                Text(it, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 52.dp).paddingFromBaseline(top = 43.5.dp))
            }
        }
        LineDivider()
    }
}

/** A saved-place chip (design: 36 tall, white, 1 px line). [unset] chips are dashed and say "Set". */
@Composable
private fun SavedChip(label: String, icon: ImageVector, unset: Boolean = false, onClick: () -> Unit) {
    val shape = CircleShape
    Row(
        Modifier
            .height(36.dp)
            .clip(shape)
            .background(White)
            .drawBehind {
                val stroke = 1.dp.toPx()
                drawRoundRect(
                    Line,
                    topLeft = Offset(stroke / 2, stroke / 2),
                    size = Size(size.width - stroke, size.height - stroke),
                    cornerRadius = CornerRadius(size.height / 2),
                    style = Stroke(stroke, pathEffect = if (unset) PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx())) else null),
                )
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, contentDescription = null, tint = Ink, modifier = Modifier.size(16.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 140.dp))
        if (unset && label != "Add") Text("Set", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Muted)
    }
}

private fun savedIcon(label: String): ImageVector = when (label.trim().lowercase()) {
    "home" -> TinIcons.Home
    "office", "work" -> TinIcons.Briefcase
    "church" -> TinIcons.Church
    "mosque" -> TinIcons.Mosque
    else -> TinIcons.Star
}

/**
 * The route markers. Places (default): yellow dot ringed in ink, a line, an ink square. Book ([book]): the
 * pickup is a rounded yellow square ringed in ink instead.
 */
@Composable
fun RouteMarkers(modifier: Modifier = Modifier, book: Boolean = false) {
    Column(modifier.width(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        val pickupShape = if (book) RoundedCornerShape(5.dp) else CircleShape
        Box(Modifier.size(if (book) 14.dp else 11.dp).clip(pickupShape).background(Yellow).border(2.dp, Ink, pickupShape))
        Box(Modifier.weight(1f).width(2.dp).background(Line))
        Box(Modifier.size(if (book) 10.dp else 11.dp).clip(RoundedCornerShape(if (book) 2.dp else 3.dp)).background(Ink))
    }
}
