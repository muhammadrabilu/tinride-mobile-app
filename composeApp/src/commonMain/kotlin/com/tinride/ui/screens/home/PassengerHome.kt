package com.tinride.ui.screens.home

import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import com.tinride.ui.screens.component.rememberLocationPermission
import com.tinride.ui.screens.component.TinMap
import com.tinride.ui.screens.component.MapContent
import com.tinride.data.local.model.AppPreferences
import com.tinride.core.location.LocationSource
import com.tinride.core.location.GeoPoint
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import com.tinride.shared.ui.icon.TinIcons
import com.tinride.shared.ui.theme.MapFill
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.tinride.core.util.AppToast
import com.tinride.data.repositories.PlacesRepository
import com.tinride.data.repositories.RideRepository
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.data.local.model.Place
import com.tinride.shared.data.local.model.Ride
import com.tinride.shared.data.local.model.User
import com.tinride.shared.data.local.model.Vehicle
import com.tinride.shared.ui.component.LineDivider
import com.tinride.shared.ui.component.ScreenPadding
import com.tinride.shared.ui.component.VehicleImage
import com.tinride.shared.ui.theme.CardFill
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.Line
import com.tinride.shared.ui.theme.MutedStrong
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow
import com.tinride.ui.TopLevelDestination
import com.tinride.ui.navigateToTab
import com.tinride.ui.screens.booking.BookScreenDestination
import com.tinride.ui.screens.booking.HoursPill
import com.tinride.ui.screens.booking.PlacesScreenDestination
import com.tinride.ui.screens.component.MapPlaceholder
import com.tinride.ui.screens.component.MapScene
import com.tinride.ui.screens.trip.TripScreenDestination
import com.tinride.ui.screens.passenger.LanguageScreenDestination
import com.tinride.ui.screens.errand.ErrandScreenDestination
import kotlinx.coroutines.launch
import org.koin.android.annotation.KoinViewModel
import org.koin.compose.viewmodel.koinViewModel

@KoinViewModel
class PassengerHomeViewModel(
    private val rides: RideRepository,
    private val places: PlacesRepository,
    private val location: LocationSource,
    private val prefs: AppPreferences,
) : ViewModel() {
    val active = rides.active
    val recent = places.recent
    val draft = rides.draft

    private val _position = MutableStateFlow<GeoPoint?>(null)
    /** The phone's position, once known: the map centres on it. */
    val position: StateFlow<GeoPoint?> = _position.asStateFlow()

    /** Off in Profile ("Location"): Home neither asks nor uses it. */
    val wantsLocation: Boolean get() = prefs.useLocation.value.value

    /** Finds where the passenger is; with no pickup chosen yet, it becomes the pickup (named by the backend). */
    fun locate() {
        viewModelScope.launch {
            val here = location.current() ?: return@launch
            _position.value = here
            if (rides.draft.value.pickup == null) {
                places.reverse(here)?.let { rides.setPickup(it.copy(lat = here.lat, lng = here.lng)) }
            }
        }
    }

    fun load() {
        viewModelScope.launch { rides.loadActive() }
        viewModelScope.launch { places.loadRecent() }
    }

    fun startDraft(vehicle: Vehicle?, goAndCome: Boolean = false, forSchedule: Boolean = false) = rides.startDraft(vehicle, goAndCome, forSchedule)
    fun setDropoff(place: Place) = rides.setDropoff(place)
}

/**
 * Design 17 Passenger Home: the map with the area, language and dark-mode buttons and the ride-hours pill; then
 * "Where to?", the destination box, Car / Keke / Motorcycle / Delivery, Go & Come / Schedule / Aika Errand, the
 * Travel banner and recent places. A ride that's still going shows above "Where to?".
 *
 * The map is Google's, centred on the passenger (location asked once, unless switched off in Profile); their position
 * becomes the pickup when none is chosen. Still to build: Delivery, Schedule, Aika Errand, Language and dark mode.
 */
@Composable
fun PassengerHome(navController: NavController, user: User, viewModel: PassengerHomeViewModel = koinViewModel()) {
    val soon: (String) -> Unit = { AppToast.showMessage("$it is coming soon.") }
    val active by viewModel.active.collectAsStateWithLifecycle()
    val recent by viewModel.recent.collectAsStateWithLifecycle()
    val position by viewModel.position.collectAsStateWithLifecycle()
    val locationPermission = rememberLocationPermission()
    LaunchedEffect(Unit) { viewModel.load() }
    LaunchedEffect(Unit) {
        if (viewModel.wantsLocation && locationPermission.request()) viewModel.locate()
    }
    val book: (Vehicle?, Boolean) -> Unit = { vehicle, goAndCome ->
        viewModel.startDraft(vehicle, goAndCome)
        navController.navigate(PlacesScreenDestination)
    }
    val rideTo: (Place) -> Unit = { place ->
        viewModel.startDraft(null)
        viewModel.setDropoff(place)
        // With a pickup from last time, straight to prices; otherwise choose the pickup first
        navController.navigate(if (viewModel.draft.value.pickup != null) BookScreenDestination else PlacesScreenDestination)
    }

    Box(Modifier.fillMaxSize().background(White)) {
        // The map runs under the status bar; design coordinates start below it
        Column {
            Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(MapFill))
            TinMap(
                MapContent(center = position, showMyLocation = position != null),
                Modifier.fillMaxWidth().height(330.dp),
            ) { MapPlaceholder(Modifier.fillMaxWidth().height(330.dp), scene = MapScene.Home) }
        }

        Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState())) {
            // Over the map: everything placed at the design's coordinates (17 Home, y from the top of the frame)
            Box(Modifier.fillMaxWidth().height(296.dp).padding(horizontal = 24.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    FloatingPill(Modifier.weight(1f, fill = false), start = 8.dp, end = 7.4.dp, gap = 8.dp) {
                        Box(Modifier.size(30.dp).clip(CircleShape).background(Yellow), contentAlignment = Alignment.Center) {
                            Icon(TinIcons.PinBold, contentDescription = null, tint = Ink, modifier = Modifier.size(16.dp))
                        }
                        Text(
                            user.area ?: "Jos, Plateau",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(Modifier.padding(start = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FloatingPill(Modifier.clickable { navController.navigate(LanguageScreenDestination) }, start = 12.dp, end = 12.dp, gap = 6.dp) {
                        Icon(TinIcons.GlobeHome, contentDescription = null, tint = Ink, modifier = Modifier.size(18.dp))
                        Text("EN", style = MaterialTheme.typography.labelMedium)
                    }
                    Box(
                        Modifier.floatingShadow().size(44.dp).clip(CircleShape).background(White).clickable { soon("Dark mode") },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(TinIcons.MoonHome, contentDescription = "Dark mode", tint = Ink, modifier = Modifier.size(20.dp))
                    }
                    }
                }
                HoursPill(Modifier.padding(top = 82.dp))
            }

            // The sheet (design: from y 296, r28, shadow upwards); children at their design offsets from its top
            Column(
                Modifier
                    .fillMaxWidth()
                    .shadow(30.dp, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), ambientColor = Ink.copy(alpha = 0.1f), spotColor = Ink.copy(alpha = 0.1f))
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(White)
                    .padding(horizontal = ScreenPadding),
            ) {
                active?.let { ride ->
                    ActiveRideBanner(Modifier.padding(top = 20.dp), ride) { navController.navigate(TripScreenDestination(ride.id)) }
                }
                Box(Modifier.fillMaxWidth().height(410.dp)) {
                    Text(
                        "Where to${user.firstName?.let { ", $it" } ?: ""}?",
                        style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = (-0.6).sp),
                        modifier = Modifier.paddingFromBaseline(top = 44.dp),
                    )
                    DestinationBox(Modifier.padding(top = 65.dp)) { book(null, false) }
                    Row(Modifier.fillMaxWidth().padding(top = 141.dp)) {
                        VehicleTile("Car", 80.dp, 62.dp, labelBaseline = 79.dp, highlighted = true, onClick = { book(Vehicle.CAR, false) }) {
                            VehicleImage(Vehicle.CAR, Modifier.size(width = 58.dp, height = 34.dp))
                        }
                        Spacer(Modifier.width(9.dp))
                        VehicleTile("Keke", 82.dp, 64.dp, labelBaseline = 81.dp, onClick = { book(Vehicle.KEKE, false) }) {
                            VehicleImage(Vehicle.KEKE, Modifier.size(width = 58.dp, height = 34.dp), dark = false)
                        }
                        Spacer(Modifier.width(8.dp))
                        VehicleTile("Motorcycle", 82.dp, 64.dp, labelBaseline = 81.dp, onClick = { book(Vehicle.MOTORCYCLE, false) }) {
                            VehicleImage(Vehicle.MOTORCYCLE, Modifier.size(width = 58.dp, height = 34.dp))
                        }
                        Spacer(Modifier.weight(1f))
                        VehicleTile("Delivery", 80.dp, 62.dp, labelBaseline = 79.dp, dark = true, onClick = { navController.navigate(ErrandScreenDestination) }) {
                            Icon(TinIcons.Box, contentDescription = null, tint = Yellow, modifier = Modifier.size(26.dp))
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 241.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ActionTile("Go & Come", TinIcons.SwapHorizontal, Modifier.weight(1f)) { book(null, true) }
                        ActionTile("Schedule", TinIcons.ClockBold, Modifier.weight(1f)) {
                        viewModel.startDraft(null, forSchedule = true)
                        navController.navigate(PlacesScreenDestination)
                    }
                        ActionTile("Aika Errand", TinIcons.BagBold, Modifier.weight(1f), highlighted = true) { navController.navigate(ErrandScreenDestination) }
                    }
                    TravelBanner(Modifier.padding(top = 311.dp)) { navController.navigateToTab(TopLevelDestination.Travel.route) }
                    if (recentPlaces(recent).isNotEmpty()) {
                        Text(
                            "RECENT",
                            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.5.sp),
                            color = MutedStrong,
                            modifier = Modifier.paddingFromBaseline(top = 393.dp),
                        )
                    }
                }
                recentPlaces(recent).forEach { place -> RecentRow(place) { rideTo(place) } }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

private fun recentPlaces(state: UIResponse<List<Place>>) = (state as? UIResponse.Success)?.data.orEmpty().take(5)

private fun Modifier.floatingShadow() =
    shadow(14.dp, CircleShape, ambientColor = Ink.copy(alpha = 0.15f), spotColor = Ink.copy(alpha = 0.15f))

/** A white floating pill over the map (design: 44 tall, soft shadow). */
@Composable
private fun FloatingPill(modifier: Modifier = Modifier, start: Dp, end: Dp, gap: Dp, content: @Composable () -> Unit) {
    Row(
        modifier.floatingShadow().height(44.dp).clip(CircleShape).background(White).padding(start = start, end = end),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(gap),
    ) { content() }
}

/** The destination box (design: 60 tall, r18, card fill, 2 px yellow edge, the yellow "Now" tag). */
@Composable
private fun DestinationBox(modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier
            .fillMaxWidth()
            .height(60.dp)
            .clip(shape)
            .background(CardFill)
            .border(2.dp, Yellow, shape)
            .clickable(onClick = onClick)
            .padding(start = 18.dp, end = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(TinIcons.SearchBold, contentDescription = null, tint = Ink, modifier = Modifier.size(20.dp))
        Text("Enter destination", style = MaterialTheme.typography.bodyLarge, color = MutedStrong, modifier = Modifier.weight(1f))
        Box(Modifier.height(27.dp).clip(RoundedCornerShape(10.dp)).background(Yellow).padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
            Text("Now", style = MaterialTheme.typography.labelMedium)
        }
    }
}

/** A vehicle tile (design: 80 × 62 or 82 × 64, r18; Car yellow, Delivery ink, the others card fill with a line). */
@Composable
private fun VehicleTile(
    label: String,
    width: Dp,
    height: Dp,
    labelBaseline: Dp,
    highlighted: Boolean = false,
    dark: Boolean = false,
    onClick: () -> Unit,
    art: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    Box(Modifier.width(width).clickable(onClick = onClick)) {
        Box(
            Modifier
                .size(width, height)
                .clip(shape)
                .background(
                    when {
                        dark -> Ink
                        highlighted -> Yellow
                        else -> CardFill
                    },
                )
                .then(if (!dark && !highlighted) Modifier.border(1.dp, Line, shape) else Modifier),
            contentAlignment = Alignment.Center,
        ) { art() }
        Text(
            label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = Ink,
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().paddingFromBaseline(top = labelBaseline),
        )
    }
}

/** Go & Come / Schedule / Aika Errand (design: 54 tall, r16; Aika Errand yellow, the others card fill with a line). */
@Composable
private fun ActionTile(label: String, icon: ImageVector, modifier: Modifier, highlighted: Boolean = false, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier
            .height(54.dp)
            .clip(shape)
            .background(if (highlighted) Yellow else CardFill)
            .then(if (highlighted) Modifier else Modifier.border(1.dp, Line, shape))
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = Ink, modifier = Modifier.size(16.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

/** "Travel between cities" (design: ink, 54 tall, r16; yellow bus tile; NEW tag). */
@Composable
private fun TravelBanner(modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(16.dp)).background(Ink).clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(Yellow), contentAlignment = Alignment.Center) {
            Text("🚌", style = MaterialTheme.typography.titleLarge)
        }
        Column(Modifier.weight(1f)) {
            Text("Travel between cities", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold), color = White)
            Text(
                "Book seats with verified motor parks",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                color = White,
            )
        }
        Box(Modifier.height(18.dp).clip(RoundedCornerShape(8.dp)).background(Yellow).padding(horizontal = 7.dp), contentAlignment = Alignment.Center) {
            Text("NEW", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp))
        }
    }
}

/** A recent place (design: 32 tile r10 with a clock, 14 px Bold name and 11 px SemiBold area; 51 pitch, divider at 40). */
@Composable
private fun RecentRow(place: Place, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(51.dp).clickable(onClick = onClick)) {
        Box(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(CardFill), contentAlignment = Alignment.Center) {
            Icon(TinIcons.ClockRecent, contentDescription = null, tint = Ink, modifier = Modifier.size(16.dp))
        }
        Text(
            place.name,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 44.dp).paddingFromBaseline(top = 14.5.dp),
        )
        place.address?.let {
            Text(
                it,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                color = MutedStrong,
                maxLines = 1,
                modifier = Modifier.padding(start = 44.dp).paddingFromBaseline(top = 28.5.dp),
            )
        }
        Box(Modifier.padding(top = 40.dp).fillMaxWidth().height(1.dp).background(Line))
    }
}

/** "Ride in progress": back into Live Trip. Not in the design; styled like its yellow cards. */
@Composable
private fun ActiveRideBanner(modifier: Modifier = Modifier, ride: Ride? = null, onClick: () -> Unit) {
    Row(
        modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(16.dp)).background(Yellow).clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(Ink), contentAlignment = Alignment.Center) {
            Icon(TinIcons.Wheel, contentDescription = null, tint = Yellow, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f)) {
            Text("Ride in progress", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold))
            Text(
                listOfNotNull(ride?.pickup?.name, ride?.dropoff?.name).joinToString(" → ").ifEmpty { "Open your live trip" },
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(TinIcons.ChevronRight, contentDescription = "Open your live trip", tint = Ink, modifier = Modifier.size(18.dp))
    }
}
