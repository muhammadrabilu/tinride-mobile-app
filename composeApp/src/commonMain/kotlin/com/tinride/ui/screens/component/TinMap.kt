package com.tinride.ui.screens.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tinride.core.location.GeoPoint

/** The pins the designs use: pickup (yellow dot), drop-off (ink square), the driver's car, the passenger. */
enum class PinKind { Pickup, Dropoff, Car, You }

data class MapPin(val at: GeoPoint, val kind: PinKind)

/**
 * What a map shows. The camera fits every pin and the route; with a single point it centres on it; with nothing,
 * on [center] (or Jos).
 */
data class MapContent(
    val pins: List<MapPin> = emptyList(),
    val route: List<GeoPoint> = emptyList(),
    /** The phone's own blue dot (needs location permission). */
    val showMyLocation: Boolean = false,
    val center: GeoPoint? = null,
)

/**
 * A real Google map (Android: Maps Compose; iOS: the Google Maps SDK through Swift, see GoogleMapBridge.swift), styled
 * like the designs. Without a maps key in the build ([mapsAvailable] false) it shows [fallback]: the drawn map, so
 * development builds work before keys exist.
 */
@Composable
fun TinMap(
    content: MapContent,
    modifier: Modifier = Modifier,
    /** Space at the top the map runs behind (the status bar); the camera keeps pins below it. */
    topInset: Dp = 0.dp,
    fallback: @Composable () -> Unit,
) {
    if (mapsAvailable()) PlatformMap(content, modifier, topInset) else fallback()
}

/** Whether this build has a Google maps key (and, on iOS, the Swift map bridge). */
expect fun mapsAvailable(): Boolean

@Composable
internal expect fun PlatformMap(content: MapContent, modifier: Modifier, topInset: Dp)

/**
 * The map style: the designs' beige ground and white streets, parks in green, little else. Built from the theme
 * colours (Colors.kt) so the map follows them; same JSON on both platforms.
 */
internal fun mapStyleJson(): String {
    fun hex(c: androidx.compose.ui.graphics.Color): String =
        "#" + (c.toArgb() and 0xFFFFFF).toString(16).padStart(6, '0')
    val ground = hex(com.tinride.shared.ui.theme.MapFill)
    val label = hex(com.tinride.shared.ui.theme.MapLabel)
    val park = hex(com.tinride.shared.ui.theme.MapPark)
    val road = hex(com.tinride.shared.ui.theme.White)
    return """
        [
          {"elementType":"geometry","stylers":[{"color":"$ground"}]},
          {"elementType":"labels.text.fill","stylers":[{"color":"$label"}]},
          {"elementType":"labels.text.stroke","stylers":[{"color":"$road"}]},
          {"featureType":"poi","elementType":"labels.icon","stylers":[{"visibility":"off"}]},
          {"featureType":"poi.park","elementType":"geometry","stylers":[{"color":"$park"}]},
          {"featureType":"road","elementType":"geometry","stylers":[{"color":"$road"}]},
          {"featureType":"road","elementType":"labels.icon","stylers":[{"visibility":"off"}]},
          {"featureType":"transit","stylers":[{"visibility":"off"}]},
          {"featureType":"water","elementType":"geometry","stylers":[{"color":"$park"}]}
        ]
    """.trimIndent()
}

/** Every point the camera should keep in view. */
internal fun MapContent.pointsToShow(): List<GeoPoint> = pins.map { it.at } + route

/**
 * A trip on the map: pickup and drop-off pins, the road route, and the driver's car. Places picked from search have
 * no coordinates until the backend looks them up, so the route's two ends stand in for them.
 */
fun routeContent(
    pickup: com.tinride.shared.data.local.model.Place?,
    dropoff: com.tinride.shared.data.local.model.Place?,
    route: String?,
    car: com.tinride.shared.data.local.model.LatLng? = null,
    showMyLocation: Boolean = false,
): MapContent {
    val line = com.tinride.core.location.decodePolyline(route)
    fun com.tinride.shared.data.local.model.Place.point() =
        if (lat != null && lng != null) com.tinride.core.location.GeoPoint(lat!!, lng!!) else null
    val pins = listOfNotNull(
        (pickup?.point() ?: line.firstOrNull())?.let { MapPin(it, PinKind.Pickup) },
        (dropoff?.point() ?: line.lastOrNull())?.let { MapPin(it, PinKind.Dropoff) },
        car?.let { MapPin(com.tinride.core.location.GeoPoint(it.lat, it.lng), PinKind.Car) },
    )
    return MapContent(pins = pins, route = line, showMyLocation = showMyLocation)
}
