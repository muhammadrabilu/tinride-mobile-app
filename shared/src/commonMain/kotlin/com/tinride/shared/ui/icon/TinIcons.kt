package com.tinride.shared.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// GENERATED from docs/design/screens/*.svg by extracting each design's icon groups (24 × 24 grid).
// Each icon keeps the stroke width, caps and joins it has in the design that uses it. Draw with TinIcon(),
// which tints it. Regenerate rather than hand-editing.

/** One part of an icon: path data, filled or stroked; colours only for multi-coloured art (else tinted). */
private class Part(val d: String, val filled: Boolean, val fill: Color = Color.Black, val stroke: Color? = null, val width: Float = 0f)

private fun icon(name: String, stroke: Float, cap: StrokeCap, join: StrokeJoin, vararg parts: Part, grid: Float = 24f): ImageVector =
    ImageVector.Builder(name = name, defaultWidth = grid.dp, defaultHeight = grid.dp, viewportWidth = grid, viewportHeight = grid)
        .apply {
            parts.forEach { p ->
                if (p.stroke != null) addPath(
                    pathData = addPathNodes(p.d), fill = SolidColor(p.fill), stroke = SolidColor(p.stroke),
                    strokeLineWidth = p.width, strokeLineCap = cap, strokeLineJoin = join,
                )
                else if (p.filled) addPath(pathData = addPathNodes(p.d), fill = SolidColor(p.fill))
                else addPath(
                    pathData = addPathNodes(p.d),
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = stroke,
                    strokeLineCap = cap,
                    strokeLineJoin = join,
                )
            }
        }.build()

/** The designs' icon set. Names say what the icon shows; variants (Bold, Nav, ...) differ in stroke or shape. */
object TinIcons {
    val ArrowRight: ImageVector by lazy {
        icon("ArrowRight", 3f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 5 12 h 14 M 13 6 l 6 6 l -6 6", false),
        )
    }
    val Back: ImageVector by lazy {
        icon("Back", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 15 5 l -7 7 l 7 7", false),
        )
    }
    val BackBold: ImageVector by lazy {
        icon("BackBold", 2.5f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 15 5 l -7 7 l 7 7", false),
        )
    }
    val BackChat: ImageVector by lazy {
        icon("BackChat", 2.5f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 15 5 l -7 7 l 7 7", false),
        )
    }
    val BackMap: ImageVector by lazy {
        icon("BackMap", 2.5f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 15 5 l -7 7 l 7 7", false),
        )
    }
    val Bag: ImageVector by lazy {
        icon("Bag", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 6 8 h 12 l 1 12 H 5 z M 9 8 a 3 3 0 0 1 6 0", false),
        )
    }
    val BagBold: ImageVector by lazy {
        icon("BagBold", 2.5f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 5 8 h 14 l -1 12 H 6 z M 9 8 a 3 3 0 0 1 6 0", false),
        )
    }
    val Bell: ImageVector by lazy {
        icon("Bell", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 18 16 v -5 a 6 6 0 1 0 -12 0 v 5 l -2 2 h 16 z M 10 21 h 4", false),
        )
    }
    val Bolt: ImageVector by lazy {
        icon("Bolt", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 13 2 L 4 14 h 7 l -1 8 l 9 -12 h -7 z", false),
        )
    }
    val Box: ImageVector by lazy {
        icon("Box", 2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 3 7 l 9 -4 l 9 4 v 10 l -9 4 l -9 -4 z", false),
            Part("M 3 7 l 9 4 l 9 -4 M 12 11 v 10", false),
        )
    }
    val Briefcase: ImageVector by lazy {
        icon("Briefcase", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 3 8 h 18 v 12 H 3 z M 9 8 V 5 a 1 1 0 0 1 1 -1 h 4 a 1 1 0 0 1 1 1 v 3 M 3 13 h 18", false),
        )
    }
    val Bus: ImageVector by lazy {
        icon("Bus", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 5 16 V 6 a 2 2 0 0 1 2 -2 h 10 a 2 2 0 0 1 2 2 v 10 M 3 16 h 18 v 2 a 1 1 0 0 1 -1 1 H 4 a 1 1 0 0 1 -1 -1 z M 7 11 h 10 M 7.500 19 v 1.500 M 16.500 19 v 1.500", false),
        )
    }
    val BusFilled: ImageVector by lazy {
        icon("BusFilled", 1f, StrokeCap.Butt, StrokeJoin.Miter,
            Part("M13.6 1.6h11.8a1.6 1.6 0 0 1 1.6 1.6v0.0a1.6 1.6 0 0 1 -1.6 1.6h-11.8a1.6 1.6 0 0 1 -1.6 -1.6v-0.0a1.6 1.6 0 0 1 1.6 -1.6Z", true),
            Part("M 3 9 Q 3 4.5 7.5 4.5 H 32.5 Q 37 4.5 37 9 V 24 Q 37 26 35 26 H 5 Q 3 26 3 24 Z", true),
            Part("M7.6 8.0h3.2a1.6 1.6 0 0 1 1.6 1.6v4.3a1.6 1.6 0 0 1 -1.6 1.6h-3.2a1.6 1.6 0 0 1 -1.6 -1.6v-4.3a1.6 1.6 0 0 1 1.6 -1.6Z", true),
            Part("M15.6 8.0h3.2a1.6 1.6 0 0 1 1.6 1.6v4.3a1.6 1.6 0 0 1 -1.6 1.6h-3.2a1.6 1.6 0 0 1 -1.6 -1.6v-4.3a1.6 1.6 0 0 1 1.6 -1.6Z", true),
            Part("M23.6 8.0h3.2a1.6 1.6 0 0 1 1.6 1.6v4.3a1.6 1.6 0 0 1 -1.6 1.6h-3.2a1.6 1.6 0 0 1 -1.6 -1.6v-4.3a1.6 1.6 0 0 1 1.6 -1.6Z", true),
            Part("M 30.4 8 H 33.6 Q 35 8 35 9.6 V 17 H 30.4 Z", true),
            Part("M3.0 18.6h34.0v2.2h-34.0Z", true),
            Part("M6.8 26.0a4.2 4.2 0 1 0 8.4 0a4.2 4.2 0 1 0 -8.4 0Z", true),
            Part("M24.8 26.0a4.2 4.2 0 1 0 8.4 0a4.2 4.2 0 1 0 -8.4 0Z", true),
            Part("M34.1 22.8a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0 -2.6 0Z", true),
        )
    }
    val BusNav: ImageVector by lazy {
        icon("BusNav", 1f, StrokeCap.Butt, StrokeJoin.Miter,
            Part("M13.6 1.6h11.8a1.6 1.6 0 0 1 1.6 1.6v0.0a1.6 1.6 0 0 1 -1.6 1.6h-11.8a1.6 1.6 0 0 1 -1.6 -1.6v-0.0a1.6 1.6 0 0 1 1.6 -1.6Z", true),
            Part("M 3 9 Q 3 4.5 7.5 4.5 H 32.5 Q 37 4.5 37 9 V 24 Q 37 26 35 26 H 5 Q 3 26 3 24 Z", true),
            Part("M7.6 8.0h3.2a1.6 1.6 0 0 1 1.6 1.6v4.3a1.6 1.6 0 0 1 -1.6 1.6h-3.2a1.6 1.6 0 0 1 -1.6 -1.6v-4.3a1.6 1.6 0 0 1 1.6 -1.6Z", true),
            Part("M15.6 8.0h3.2a1.6 1.6 0 0 1 1.6 1.6v4.3a1.6 1.6 0 0 1 -1.6 1.6h-3.2a1.6 1.6 0 0 1 -1.6 -1.6v-4.3a1.6 1.6 0 0 1 1.6 -1.6Z", true),
            Part("M23.6 8.0h3.2a1.6 1.6 0 0 1 1.6 1.6v4.3a1.6 1.6 0 0 1 -1.6 1.6h-3.2a1.6 1.6 0 0 1 -1.6 -1.6v-4.3a1.6 1.6 0 0 1 1.6 -1.6Z", true),
            Part("M 30.4 8 H 33.6 Q 35 8 35 9.6 V 17 H 30.4 Z", true),
            Part("M3.0 18.6h34.0v2.2h-34.0Z", true),
            Part("M6.8 26.0a4.2 4.2 0 1 0 8.4 0a4.2 4.2 0 1 0 -8.4 0Z", true),
            Part("M24.8 26.0a4.2 4.2 0 1 0 8.4 0a4.2 4.2 0 1 0 -8.4 0Z", true),
            Part("M34.1 22.8a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0 -2.6 0Z", true),
        )
    }
    val Calendar: ImageVector by lazy {
        icon("Calendar", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 5 5 h 14 a 1 1 0 0 1 1 1 v 13 a 1 1 0 0 1 -1 1 H 5 a 1 1 0 0 1 -1 -1 V 6 a 1 1 0 0 1 1 -1 z M 4 10 h 16 M 8 3 v 4 M 16 3 v 4", false),
        )
    }
    val Camera: ImageVector by lazy {
        icon("Camera", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 4 8 h 3 l 2 -3 h 6 l 2 3 h 3 a 1 1 0 0 1 1 1 v 10 a 1 1 0 0 1 -1 1 H 4 a 1 1 0 0 1 -1 -1 V 9 a 1 1 0 0 1 1 -1 z M 12 17 a 3.500 3.500 0 1 0 0 -7 a 3.500 3.500 0 0 0 0 7 z", false),
        )
    }
    val CameraProfile: ImageVector by lazy {
        icon("CameraProfile", 2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 4 8 h 3 l 2 -3 h 6 l 2 3 h 3 v 11 H 4 z", false),
            Part("M8.5 13.0a3.5 3.5 0 1 0 7.0 0a3.5 3.5 0 1 0 -7.0 0Z", false),
        )
    }
    val Card: ImageVector by lazy {
        icon("Card", 2f, StrokeCap.Round, StrokeJoin.Miter,
            Part("M5.0 6.0h14.0a2.0 2.0 0 0 1 2.0 2.0v9.0a2.0 2.0 0 0 1 -2.0 2.0h-14.0a2.0 2.0 0 0 1 -2.0 -2.0v-9.0a2.0 2.0 0 0 1 2.0 -2.0Z", false),
            Part("M 3 10 h 18", false),
        )
    }
    val Cash: ImageVector by lazy {
        icon("Cash", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 3 7 h 18 v 10 H 3 z M 12 14 a 2 2 0 1 0 0 -4 a 2 2 0 0 0 0 4 z", false),
        )
    }
    val CashBook: ImageVector by lazy {
        icon("CashBook", 2f, StrokeCap.Round, StrokeJoin.Miter,
            Part("M5.0 7.0h14.0a2.0 2.0 0 0 1 2.0 2.0v7.0a2.0 2.0 0 0 1 -2.0 2.0h-14.0a2.0 2.0 0 0 1 -2.0 -2.0v-7.0a2.0 2.0 0 0 1 2.0 -2.0Z", false),
            Part("M9.5 12.5a2.5 2.5 0 1 0 5.0 0a2.5 2.5 0 1 0 -5.0 0Z", false),
        )
    }
    val Chart: ImageVector by lazy {
        icon("Chart", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 4 20 V 10 M 10 20 V 4 M 16 20 v -7 M 22 20 H 2", false),
        )
    }
    val Chat: ImageVector by lazy {
        icon("Chat", 2.5f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 21 12 a 8 8 0 0 1 -11.500 7.200 L 3 21 l 1.800 -6 A 8 8 0 1 1 21 12 z", false),
        )
    }
    val ChatNav: ImageVector by lazy {
        icon("ChatNav", 2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 21 12 a 8 8 0 0 1 -11.500 7.200 L 3 21 l 1.800 -6 A 8 8 0 1 1 21 12 z", false),
        )
    }
    val Check: ImageVector by lazy {
        icon("Check", 3f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 5 12 l 5 5 l 9 -10", false),
        )
    }
    val ChevronRight: ImageVector by lazy {
        icon("ChevronRight", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 9 5 l 7 7 l -7 7", false),
        )
    }
    val Church: ImageVector by lazy {
        icon("Church", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 12 2 v 5 M 10 4.5 h 4 M 12 7 l -6 4 v 10 h 12 V 11 z M 10 21 v -5 h 4 v 5", false),
        )
    }
    val Clip: ImageVector by lazy {
        icon("Clip", 2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 20 12 l -8 8 a 5 5 0 0 1 -7 -7 l 9 -9 a 3.500 3.500 0 0 1 5 5 l -9 9 a 2 2 0 0 1 -3 -3 l 8 -8", false),
        )
    }
    val Clock: ImageVector by lazy {
        icon("Clock", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 12 7 v 5 l 3 2 M 12 21 a 9 9 0 1 0 0 -18 a 9 9 0 0 0 0 18 z", false),
        )
    }
    val ClockBold: ImageVector by lazy {
        icon("ClockBold", 2.5f, StrokeCap.Round, StrokeJoin.Round,
            Part("M3.0 12.0a9.0 9.0 0 1 0 18.0 0a9.0 9.0 0 1 0 -18.0 0Z", false),
            Part("M 12 7 v 5 l 3 2", false),
        )
    }
    val ClockRecent: ImageVector by lazy {
        icon("ClockRecent", 2f, StrokeCap.Butt, StrokeJoin.Miter,
            Part("M3.0 12.0a9.0 9.0 0 1 0 18.0 0a9.0 9.0 0 1 0 -18.0 0Z", false),
            Part("M 12 7 v 5 l 3 2", false),
        )
    }
    val ClockSmall: ImageVector by lazy {
        icon("ClockSmall", 2.5f, StrokeCap.Round, StrokeJoin.Miter,
            Part("M3.0 12.0a9.0 9.0 0 1 0 18.0 0a9.0 9.0 0 1 0 -18.0 0Z", false),
            Part("M 12 7 v 5 l 3 2", false),
        )
    }
    val Close: ImageVector by lazy {
        icon("Close", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 6 6 l 12 12 M 18 6 L 6 18", false),
        )
    }
    val Crown: ImageVector by lazy {
        icon("Crown", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 3 8 l 4 4 l 5 -7 l 5 7 l 4 -4 l -2 11 H 5 z", true),
        )
    }
    val File: ImageVector by lazy {
        icon("File", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 7 3 h 7 l 5 5 v 12 a 1 1 0 0 1 -1 1 H 7 a 1 1 0 0 1 -1 -1 V 4 a 1 1 0 0 1 1 -1 z M 14 3 v 5 h 5", false),
        )
    }
    val Flame: ImageVector by lazy {
        icon("Flame", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 12 3 c 1 3 5 5 5 10 a 5 5 0 0 1 -10 0 c 0 -2 1 -3 2 -4 c 0 2 1 3 2 3 c 0 -4 -1 -6 1 -9 z", false),
        )
    }
    val Globe: ImageVector by lazy {
        icon("Globe", 2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M3.0 12.0a9.0 9.0 0 1 0 18.0 0a9.0 9.0 0 1 0 -18.0 0Z", false),
            Part("M 3 12 h 18 M 12 3 c 3 3 3 15 0 18 M 12 3 c -3 3 -3 15 0 18", false),
        )
    }
    val GlobeHome: ImageVector by lazy {
        icon("GlobeHome", 2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M3.0 12.0a9.0 9.0 0 1 0 18.0 0a9.0 9.0 0 1 0 -18.0 0Z", false),
            Part("M 3 12 h 18 M 12 3 c 3 3 3 15 0 18 M 12 3 c -3 3 -3 15 0 18", false),
        )
    }
    val Help: ImageVector by lazy {
        icon("Help", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 12 21 a 9 9 0 1 0 0 -18 a 9 9 0 0 0 0 18 z M 9.500 9.200 a 2.500 2.500 0 1 1 5 .5 c 0 1.500 -2.500 2 -2.500 3.300 M 12 16.800 h .01", false),
        )
    }
    val HelpNav: ImageVector by lazy {
        icon("HelpNav", 2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M3.0 12.0a9.0 9.0 0 1 0 18.0 0a9.0 9.0 0 1 0 -18.0 0Z", false),
            Part("M 9.500 9.500 a 2.500 2.500 0 1 1 3.500 2.300 c -.7 .400 -1 .9 -1 1.700 M 12 17 v .5", false),
        )
    }
    val Home: ImageVector by lazy {
        icon("Home", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 3 11 l 9 -8 l 9 8 M 5 10 v 10 h 5 v -6 h 4 v 6 h 5 V 10", false),
        )
    }
    val HomeFilled: ImageVector by lazy {
        icon("HomeFilled", 1f, StrokeCap.Butt, StrokeJoin.Miter,
            Part("M 3 11 l 9 -8 l 9 8 v 9 a 1 1 0 0 1 -1 1 h -5 v -6 H 9 v 6 H 4 a 1 1 0 0 1 -1 -1 z", true),
        )
    }
    val HomeNav: ImageVector by lazy {
        icon("HomeNav", 2f, StrokeCap.Butt, StrokeJoin.Round,
            Part("M 3 11 l 9 -8 l 9 8 v 9 a 1 1 0 0 1 -1 1 h -5 v -6 H 9 v 6 H 4 a 1 1 0 0 1 -1 -1 z", false),
        )
    }
    val List: ImageVector by lazy {
        icon("List", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 8 6 h 13 M 8 12 h 13 M 8 18 h 13 M 3 6 h .01 M 3 12 h .01 M 3 18 h .01", false),
        )
    }
    val Lock: ImageVector by lazy {
        icon("Lock", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 6 11 h 12 v 10 H 6 z M 8.500 11 V 8 a 3.500 3.500 0 0 1 7 0 v 3", false),
        )
    }
    val Moon: ImageVector by lazy {
        icon("Moon", 2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 21 12.800 A 9 9 0 1 1 11.200 3 a 7 7 0 0 0 9.800 9.800 z", false),
        )
    }
    val MoonHome: ImageVector by lazy {
        icon("MoonHome", 2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 21 12.800 A 9 9 0 1 1 11.200 3 a 7 7 0 0 0 9.800 9.800 z", false),
        )
    }
    val Mosque: ImageVector by lazy {
        icon("Mosque", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 12 3 a 5 5 0 0 0 -5 5 v 2 h 10 V 8 a 5 5 0 0 0 -5 -5 z M 5 10 v 11 h 14 V 10 M 12 1 v 2 M 3 21 h 18", false),
        )
    }
    val Phone: ImageVector by lazy {
        icon("Phone", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 5 4 h 4 l 2 5 l -2.500 1.500 a 11 11 0 0 0 5 5 L 15 13 l 5 2 v 4 a 2 2 0 0 1 -2 2 A 16 16 0 0 1 3 6 a 2 2 0 0 1 2 -2 z", false),
        )
    }
    val PhoneBold: ImageVector by lazy {
        icon("PhoneBold", 2.5f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 5 4 h 4 l 2 5 l -2.500 1.500 a 11 11 0 0 0 5 5 L 15 13 l 5 2 v 4 a 2 2 0 0 1 -2 2 A 16 16 0 0 1 3 6 a 2 2 0 0 1 2 -2 z", false),
        )
    }
    val Pin: ImageVector by lazy {
        icon("Pin", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 12 21 s 7 -6.200 7 -12 a 7 7 0 1 0 -14 0 c 0 5.800 7 12 7 12 z M 12 11.500 a 2.500 2.500 0 1 0 0 -5 a 2.500 2.500 0 0 0 0 5 z", false),
        )
    }
    val PinBold: ImageVector by lazy {
        icon("PinBold", 2.5f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 12 21 s 7 -6 7 -11 a 7 7 0 0 0 -14 0 c 0 5 7 11 7 11 z", false),
            Part("M9.5 10.0a2.5 2.5 0 1 0 5.0 0a2.5 2.5 0 1 0 -5.0 0Z", false),
        )
    }
    val PinPlaces: ImageVector by lazy {
        icon("PinPlaces", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 12 21 s 7 -6.2 7 -12 a 7 7 0 1 0 -14 0 c 0 5.8 7 12 7 12 z M 12 11.5 a 2.5 2.5 0 1 0 0 -5 a 2.5 2.5 0 0 0 0 5 z", false),
        )
    }
    val Plug: ImageVector by lazy {
        icon("Plug", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 9 2 v 6 M 15 2 v 6 M 7 8 h 10 v 4 a 5 5 0 0 1 -10 0 z M 12 17 v 5", false),
        )
    }
    val Plus: ImageVector by lazy {
        icon("Plus", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 12 5 v 14 M 5 12 h 14", false),
        )
    }
    val Qr: ImageVector by lazy {
        icon("Qr", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 4 4 h 6 v 6 H 4 z M 14 4 h 6 v 6 h -6 z M 4 14 h 6 v 6 H 4 z M 14 14 h 2 v 2 h -2 z M 18 14 h 2 v 2 M 14 18 h 2 v 2 M 18 18 h 2 v 2", false),
        )
    }
    val Receipt: ImageVector by lazy {
        icon("Receipt", 2f, StrokeCap.Round, StrokeJoin.Miter,
            Part("M 5 4 h 14 v 16 l -3 -2 l -2 2 l -2 -2 l -2 2 l -2 -2 l -3 2 z", false),
        )
    }
    val ReceiptNav: ImageVector by lazy {
        icon("ReceiptNav", 2f, StrokeCap.Round, StrokeJoin.Miter,
            Part("M 5 4 h 14 v 16 l -3 -2 l -2 2 l -2 -2 l -2 2 l -2 -2 l -3 2 z", false),
        )
    }
    val Refresh: ImageVector by lazy {
        icon("Refresh", 2.3f, StrokeCap.Round, StrokeJoin.Miter,
            Part("M 20 12 a 8 8 0 0 0 -13.5 -5.8", false),
            Part("M 4 12 a 8 8 0 0 0 13.5 5.8", false),
            Part("M 6.5 3 v 3.5 H 10", false),
            Part("M 17.5 21 v -3.5 H 14", false),
        )
    }
    val Route: ImageVector by lazy {
        icon("Route", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 6 19 a 2.500 2.500 0 1 0 0 -5 a 2.500 2.500 0 0 0 0 5 z M 18 10 a 2.500 2.500 0 1 0 0 -5 a 2.500 2.500 0 0 0 0 5 z M 8.500 16.500 H 15 a 3 3 0 0 0 3 -3 V 10", false),
        )
    }
    val Scan: ImageVector by lazy {
        icon("Scan", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 4 8 V 5 a 1 1 0 0 1 1 -1 h 3 M 16 4 h 3 a 1 1 0 0 1 1 1 v 3 M 20 16 v 3 a 1 1 0 0 1 -1 1 h -3 M 8 20 H 5 a 1 1 0 0 1 -1 -1 v -3 M 4 12 h 16", false),
        )
    }
    val ScanBold: ImageVector by lazy {
        icon("ScanBold", 2.4f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 4 8 V 5 a 1 1 0 0 1 1 -1 h 3 M 16 4 h 3 a 1 1 0 0 1 1 1 v 3 M 20 16 v 3 a 1 1 0 0 1 -1 1 h -3 M 8 20 H 5 a 1 1 0 0 1 -1 -1 v -3 M 4 12 h 16", false),
        )
    }
    val Search: ImageVector by lazy {
        icon("Search", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 11 19 a 8 8 0 1 0 0 -16 a 8 8 0 0 0 0 16 z M 21 21 l -4.300 -4.300", false),
        )
    }
    val SearchBold: ImageVector by lazy {
        icon("SearchBold", 2.5f, StrokeCap.Round, StrokeJoin.Miter,
            Part("M4.0 11.0a7.0 7.0 0 1 0 14.0 0a7.0 7.0 0 1 0 -14.0 0Z", false),
            Part("M 20 20 l -4 -4", false),
        )
    }
    val Send: ImageVector by lazy {
        icon("Send", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 22 2 L 11 13 M 22 2 l -7 20 l -4 -9 l -9 -4 z", false),
        )
    }
    val Share: ImageVector by lazy {
        icon("Share", 2.5f, StrokeCap.Round, StrokeJoin.Round,
            Part("M15.0 5.0a3.0 3.0 0 1 0 6.0 0a3.0 3.0 0 1 0 -6.0 0Z", false),
            Part("M3.0 12.0a3.0 3.0 0 1 0 6.0 0a3.0 3.0 0 1 0 -6.0 0Z", false),
            Part("M15.0 19.0a3.0 3.0 0 1 0 6.0 0a3.0 3.0 0 1 0 -6.0 0Z", false),
            Part("M 8.600 13.500 l 6.800 4 M 15.400 6.500 l -6.800 4", false),
        )
    }
    val Shield: ImageVector by lazy {
        icon("Shield", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 12 3 l 8 3 v 6 c 0 5 -3.500 8 -8 9 c -4.500 -1 -8 -4 -8 -9 V 6 z M 8.500 12 l 2.500 2.500 l 4.500 -5", false),
        )
    }
    val Sms: ImageVector by lazy {
        icon("Sms", 2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 4 5 h 16 a 1 1 0 0 1 1 1 v 10 a 1 1 0 0 1 -1 1 H 10 l -5 4 v -4 H 4 a 1 1 0 0 1 -1 -1 V 6 a 1 1 0 0 1 1 -1 z", false),
            Part("M 8 10 h 8 M 8 13 h 5", false),
        )
    }
    val Snow: ImageVector by lazy {
        icon("Snow", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 12 2 v 20 M 4.900 7 l 14.200 10 M 19.100 7 L 4.900 17", false),
        )
    }
    val Star: ImageVector by lazy {
        icon("Star", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 12 3 l 2.700 5.600 l 6.100 .9 l -4.400 4.300 l 1 6.100 L 12 17 l -5.400 2.900 l 1 -6.100 L 3.200 9.500 l 6.100 -.9 z", true),
        )
    }
    val SwapHorizontal: ImageVector by lazy {
        icon("SwapHorizontal", 2.5f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 7 7 h 12 l -3 -3 M 17 17 H 5 l 3 3", false),
        )
    }
    val SwapVertical: ImageVector by lazy {
        icon("SwapVertical", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 7 4 v 14 M 3 14 l 4 4 l 4 -4 M 17 20 V 6 M 13 10 l 4 -4 l 4 4", false),
        )
    }
    val Ticket: ImageVector by lazy {
        icon("Ticket", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 4 7 a 2 2 0 0 1 2 -2 h 12 a 2 2 0 0 1 2 2 v 3 a 2 2 0 0 0 0 4 v 3 a 2 2 0 0 1 -2 2 H 6 a 2 2 0 0 1 -2 -2 v -3 a 2 2 0 0 0 0 -4 z M 14 5 v 14", false),
        )
    }
    val Timer: ImageVector by lazy {
        icon("Timer", 2.5f, StrokeCap.Round, StrokeJoin.Miter,
            Part("M4.0 13.0a8.0 8.0 0 1 0 16.0 0a8.0 8.0 0 1 0 -16.0 0Z", false),
            Part("M 12 9 v 4 l 2 2 M 9 2 h 6", false),
        )
    }
    val Trend: ImageVector by lazy {
        icon("Trend", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 3 17 l 6 -6 l 4 4 l 8 -8 M 15 7 h 6 v 6", false),
        )
    }
    val TurnRight: ImageVector by lazy {
        icon("TurnRight", 2.6f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 6 21 v -8 a 3 3 0 0 1 3 -3 h 9 M 14 5 l 4 5 l -4 5", false),
        )
    }
    val Upload: ImageVector by lazy {
        icon("Upload", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 4 12 v 7 a 1 1 0 0 0 1 1 h 14 a 1 1 0 0 0 1 -1 v -7 M 16 6 l -4 -4 l -4 4 M 12 2 v 13", false),
        )
    }
    val User: ImageVector by lazy {
        icon("User", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 20 21 a 8 8 0 0 0 -16 0 M 12 12 a 4 4 0 1 0 0 -8 a 4 4 0 0 0 0 8 z", false),
        )
    }
    val UserFilled: ImageVector by lazy {
        icon("UserFilled", 2f, StrokeCap.Round, StrokeJoin.Miter,
            Part("M8.0 8.0a4.0 4.0 0 1 0 8.0 0a4.0 4.0 0 1 0 -8.0 0Z", true),
            Part("M 4 21 c 0 -4 4 -6 8 -6 s 8 2 8 6 z", true),
        )
    }
    val UserNav: ImageVector by lazy {
        icon("UserNav", 2f, StrokeCap.Round, StrokeJoin.Miter,
            Part("M8.0 8.0a4.0 4.0 0 1 0 8.0 0a4.0 4.0 0 1 0 -8.0 0Z", false),
            Part("M 4 21 c 0 -4 4 -6 8 -6 s 8 2 8 6", false),
        )
    }
    val Users: ImageVector by lazy {
        icon("Users", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 16 21 v -2 a 4 4 0 0 0 -4 -4 H 6 a 4 4 0 0 0 -4 4 v 2 M 9 11 a 4 4 0 1 0 0 -8 a 4 4 0 0 0 0 8 z M 22 21 v -2 a 4 4 0 0 0 -3 -3.900 M 16 3.100 a 4 4 0 0 1 0 7.800", false),
        )
    }
    val Warning: ImageVector by lazy {
        icon("Warning", 2.5f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 12 3 l 10 18 H 2 z", false),
            Part("M 12 10 v 5 M 12 18 v .5", false),
        )
    }
    val WhatsApp: ImageVector by lazy {
        icon("WhatsApp", 1f, StrokeCap.Butt, StrokeJoin.Miter,
            Part("M 12 2 a 10 10 0 0 0 -8.6 15 L 2 22 l 5.2 -1.4 A 10 10 0 1 0 12 2 z", true),
            Part("M 8.6 7.6 c .3 2.7 3.8 6.2 6.6 6.7 l 1.3 -1.5 l -2.1 -1 l -.9 .8 c -1 -.4 -2.1 -1.5 -2.5 -2.5 l .8 -.9 l -1 -2.1 z", true),
        )
    }
    val Wheel: ImageVector by lazy {
        icon("Wheel", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 12 21 a 9 9 0 1 0 0 -18 a 9 9 0 0 0 0 18 z M 12 12.500 a .5 .5 0 1 0 0 -1 a .5 .5 0 0 0 0 1 z M 3.500 10.500 L 12 12 l 8.500 -1.500 M 12 12 v 8.500", false),
        )
    }
    val Wifi: ImageVector by lazy {
        icon("Wifi", 2.2f, StrokeCap.Round, StrokeJoin.Round,
            Part("M 2 9 a 15 15 0 0 1 20 0 M 5.500 12.500 a 10 10 0 0 1 13 0 M 9 16 a 5 5 0 0 1 6 0 M 12 19.500 h .01", false),
        )
    }
}

/** Multi-coloured pieces from the designs, drawn as they are (use Image, not Icon, so they keep their colours). */
object TinArt {
    val TravelBus: ImageVector by lazy {
        icon("TravelBus", 1f, StrokeCap.Round, StrokeJoin.Round,
            Part("M13.6 1.6h11.8a1.6 1.6 0 0 1 1.6 1.6v0.0a1.6 1.6 0 0 1 -1.6 1.6h-11.8a1.6 1.6 0 0 1 -1.6 -1.6v-0.0a1.6 1.6 0 0 1 1.6 -1.6Z", true, Color(0xFF111111)),
            Part("M 3 9 Q 3 4.5 7.5 4.5 H 32.5 Q 37 4.5 37 9 V 24 Q 37 26 35 26 H 5 Q 3 26 3 24 Z", true, Color(0xFF111111)),
            Part("M7.6 8.0h3.2a1.6 1.6 0 0 1 1.6 1.6v4.3a1.6 1.6 0 0 1 -1.6 1.6h-3.2a1.6 1.6 0 0 1 -1.6 -1.6v-4.3a1.6 1.6 0 0 1 1.6 -1.6Z", true, Color(0xFFFFC400)),
            Part("M15.6 8.0h3.2a1.6 1.6 0 0 1 1.6 1.6v4.3a1.6 1.6 0 0 1 -1.6 1.6h-3.2a1.6 1.6 0 0 1 -1.6 -1.6v-4.3a1.6 1.6 0 0 1 1.6 -1.6Z", true, Color(0xFFFFC400)),
            Part("M23.6 8.0h3.2a1.6 1.6 0 0 1 1.6 1.6v4.3a1.6 1.6 0 0 1 -1.6 1.6h-3.2a1.6 1.6 0 0 1 -1.6 -1.6v-4.3a1.6 1.6 0 0 1 1.6 -1.6Z", true, Color(0xFFFFC400)),
            Part("M 30.4 8 H 33.6 Q 35 8 35 9.6 V 17 H 30.4 Z", true, Color(0xFFFFC400)),
            Part("M3.0 18.6h34.0v2.2h-34.0Z", true, Color(0xFFFFC400)),
            Part("M6.8 26.0a4.2 4.2 0 1 0 8.4 0a4.2 4.2 0 1 0 -8.4 0Z", true, Color(0xFF111111), Color(0xFFFFC400), 1.7f),
            Part("M24.8 26.0a4.2 4.2 0 1 0 8.4 0a4.2 4.2 0 1 0 -8.4 0Z", true, Color(0xFF111111), Color(0xFFFFC400), 1.7f),
            Part("M34.1 22.8a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0 -2.6 0Z", true, Color(0xFFFFF7CF)),
            grid = 40f,
        )
    }
}
