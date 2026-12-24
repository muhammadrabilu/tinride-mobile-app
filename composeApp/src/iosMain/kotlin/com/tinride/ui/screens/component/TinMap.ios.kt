package com.tinride.ui.screens.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitView
import com.tinride.core.location.JOS
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow
import kotlinx.cinterop.ExperimentalForeignApi

actual fun mapsAvailable(): Boolean = IosMaps.factory != null

@OptIn(ExperimentalForeignApi::class)
@Composable
internal actual fun PlatformMap(content: MapContent, modifier: Modifier, topInset: Dp) {
    val factory = IosMaps.factory ?: return
    val map = remember { factory.create() }
    val json = remember(content, topInset) { content.encodeForSwift(topInset) }
    UIKitView(
        factory = { map.view() },
        modifier = modifier,
        update = { map.show(json) },
        properties = UIKitInteropProperties(isInteractive = true, isNativeAccessibilityEnabled = true),
    )
    LaunchedEffect(json) { map.show(json) }
}

/** The map's content for Swift. Colours come from the theme (Colors.kt), so Swift has none of its own. */
internal fun MapContent.encodeForSwift(topInset: Dp): String {
    fun hex(c: androidx.compose.ui.graphics.Color) = "\"#" + (c.toArgb() and 0xFFFFFF).toString(16).padStart(6, '0') + "\""
    val c = center ?: JOS
    return buildString {
        append("{\"pins\":[")
        append(pins.joinToString(",") { "{\"lat\":${it.at.lat},\"lng\":${it.at.lng},\"kind\":\"${it.kind.name}\"}" })
        append("],\"route\":[")
        append(route.joinToString(",") { "[${it.lat},${it.lng}]" })
        append("],\"myLocation\":$showMyLocation")
        append(",\"center\":[${c.lat},${c.lng}],\"hasCenter\":${center != null}")
        append(",\"topInset\":${topInset.value}")
        append(",\"colors\":{\"ink\":${hex(Ink)},\"yellow\":${hex(Yellow)},\"white\":${hex(White)}}")
        append(",\"style\":")
        append(jsonString(mapStyleJson()))
        append("}")
    }
}

private fun jsonString(s: String) = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ") + "\""
