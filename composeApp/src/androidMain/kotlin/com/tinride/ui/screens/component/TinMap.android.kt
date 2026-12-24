package com.tinride.ui.screens.component

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.MarkerComposable
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.tinride.BuildConfig
import com.tinride.core.location.GeoPoint
import com.tinride.core.location.JOS
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow

actual fun mapsAvailable(): Boolean = BuildConfig.MAPS_ENABLED

@Composable
internal actual fun PlatformMap(content: MapContent, modifier: Modifier, topInset: Dp) {
    val context = LocalContext.current
    val camera = rememberCameraPositionState { position = CameraPosition.fromLatLngZoom((content.center ?: JOS).latLng(), 13f) }
    val padding = with(LocalDensity.current) { 56.dp.roundToPx() }
    val style = remember { MapStyleOptions(mapStyleJson()) }
    val located = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    // Fit what's shown when it changes (not on every recomposition, so the person can pan)
    val points = content.pointsToShow()
    LaunchedEffect(points, content.center) {
        val update = when {
            points.size >= 2 -> CameraUpdateFactory.newLatLngBounds(
                LatLngBounds.builder().apply { points.forEach { include(it.latLng()) } }.build(), padding)
            points.size == 1 -> CameraUpdateFactory.newLatLngZoom(points[0].latLng(), 15f)
            content.center != null -> CameraUpdateFactory.newLatLngZoom(content.center.latLng(), 15f)
            else -> return@LaunchedEffect
        }
        runCatching { camera.animate(update, 600) }
    }

    GoogleMap(
        modifier = modifier,
        cameraPositionState = camera,
        contentPadding = PaddingValues(top = topInset),
        properties = MapProperties(mapStyleOptions = style, isMyLocationEnabled = content.showMyLocation && located),
        uiSettings = MapUiSettings(zoomControlsEnabled = false, myLocationButtonEnabled = false, mapToolbarEnabled = false,
            compassEnabled = false),
    ) {
        if (content.route.size >= 2) {
            Polyline(points = content.route.map { it.latLng() }, color = Ink, width = with(LocalDensity.current) { 5.dp.toPx() })
        }
        content.pins.forEach { pin ->
            key(pin.kind) {
                val state = remember { MarkerState(pin.at.latLng()) }
                state.position = pin.at.latLng()
                MarkerComposable(pin.kind, state = state, anchor = androidx.compose.ui.geometry.Offset(0.5f, 0.5f)) { Pin(pin.kind) }
            }
        }
    }
}

/** The designs' markers: pickup a yellow dot with an ink ring, drop-off an ink square, the car ink with a yellow edge. */
@Composable
private fun Pin(kind: PinKind) {
    when (kind) {
        PinKind.Pickup -> Box(Modifier.size(22.dp).clip(CircleShape).background(Yellow).border(4.dp, Ink, CircleShape))
        PinKind.Dropoff -> Box(Modifier.size(20.dp).clip(RoundedCornerShape(5.dp)).background(Ink).border(3.dp, White, RoundedCornerShape(5.dp)))
        PinKind.Car -> Box(Modifier.size(26.dp).clip(RoundedCornerShape(8.dp)).background(Ink).border(3.dp, Yellow, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center) { Box(Modifier.size(8.dp).clip(CircleShape).background(Yellow)) }
        PinKind.You -> Box(Modifier.size(20.dp).clip(CircleShape).background(Ink).border(4.dp, White, CircleShape))
    }
}

private fun GeoPoint.latLng() = LatLng(lat, lng)
