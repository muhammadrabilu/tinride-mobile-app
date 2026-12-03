package com.tinride.ui.screens.component

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.MapFill
import com.tinride.shared.ui.theme.MapLabel
import com.tinride.shared.ui.theme.MapPark
import com.tinride.shared.ui.theme.NavBlue
import com.tinride.shared.ui.theme.NavMapFill
import com.tinride.shared.ui.theme.NavMapPark
import com.tinride.shared.ui.theme.Success as SuccessGreen
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow

/** Which design's map to draw. Coordinates are copied from docs/design/screens (390-wide frames). */
enum class MapScene(val frameHeight: Float) {
    /** 17 Home: streets and the passenger's position. */
    Home(330f),

    /** 20 Book: the route from the pickup (yellow dot) to the destination (ink square). */
    Route(190f),

    /** 26 Live Trip: the driver (ink square) coming up the route to "You". */
    Approach(400f),

    /** 25 Aika tracking: the curved route to the drop-off (ink square), the Aika (yellow) at [MapPlaceholder]'s progress. */
    Errand(300f),

    /** 36 Driver trip: full-screen navigation; blue route from the driver (arrow) to the pickup (green). */
    Drive(844f),
}

private class Street(val x1: Float, val y1: Float, val x2: Float, val y2: Float, val width: Float)

private fun streets(scene: MapScene): List<Street> = when (scene) {
    MapScene.Route -> listOf(
        Street(-10f, 120f, 400f, 70f, 9f), Street(60f, -10f, 130f, 200f, 9f), Street(250f, -10f, 300f, 200f, 9f),
        Street(-10f, 40f, 400f, 20f, 4f), Street(180f, -10f, 200f, 200f, 4f),
    )
    MapScene.Approach -> listOf(
        Street(-10f, 160f, 400f, 110f, 10f), Street(70f, -10f, 140f, 410f, 10f), Street(-10f, 300f, 400f, 260f, 10f),
        Street(270f, -10f, 320f, 410f, 10f), Street(-10f, 60f, 400f, 40f, 4f), Street(190f, -10f, 215f, 410f, 4f),
        Street(-10f, 220f, 400f, 200f, 4f),
    )
    MapScene.Drive -> listOf(
        Street(-10f, 330f, 400f, 280f, 12f), Street(70f, -10f, 150f, 700f, 12f), Street(-10f, 520f, 400f, 470f, 12f),
        Street(260f, -10f, 330f, 700f, 12f), Street(-10f, 180f, 400f, 150f, 5f), Street(190f, -10f, 215f, 700f, 5f),
        Street(-10f, 420f, 400f, 400f, 5f), Street(350f, -10f, 370f, 700f, 5f),
    )
    MapScene.Errand -> listOf(
        Street(-10f, 130f, 400f, 80f, 9f), Street(60f, -10f, 130f, 330f, 9f), Street(-10f, 240f, 400f, 200f, 9f),
        Street(250f, -10f, 300f, 330f, 9f), Street(-10f, 50f, 400f, 30f, 4f), Street(180f, -10f, 200f, 330f, 4f),
        Street(330f, -10f, 350f, 330f, 4f),
    )
    MapScene.Home -> listOf(
        Street(-10f, 120f, 400f, 70f, 9f), Street(60f, -10f, 130f, 340f, 9f), Street(-10f, 230f, 400f, 190f, 9f),
        Street(250f, -10f, 300f, 340f, 9f), Street(-10f, 40f, 400f, 20f, 4f), Street(180f, -10f, 200f, 340f, 4f),
        Street(-10f, 170f, 400f, 150f, 4f), Street(330f, -10f, 350f, 340f, 4f),
    )
}

/**
 * Stands in for the map until a map provider is chosen, drawn like the designs: beige ground, white streets and,
 * per [scene], the route and markers. Decorative only; it shows no real position.
 */
@Composable
fun MapPlaceholder(
    modifier: Modifier = Modifier,
    scene: MapScene = MapScene.Home,
    progress: Float = 1f,
    /** When the map runs behind the status bar: the design's y 0 is this far down. */
    topInset: androidx.compose.ui.unit.Dp = 0.dp,
) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier) {
        drawRect(if (scene == MapScene.Drive) NavMapFill else MapFill)
        val top = topInset.toPx()
        val sx = size.width / 390f
        val sy = (size.height - top) / scene.frameHeight
        fun p(x: Float, y: Float) = Offset(x * sx, y * sy)
        translate(top = top) {
            if (scene == MapScene.Home) {
                // The park (green) behind the streets
                val park = Path().apply {
                    moveTo(-10f * sx, 250f * sy)
                    quadraticTo(90f * sx, 210f * sy, 170f * sx, 250f * sy)
                    quadraticTo(250f * sx, 290f * sy, 400f * sx, 230f * sy)
                    lineTo(400f * sx, 340f * sy)
                    lineTo(-10f * sx, 340f * sy)
                    close()
                }
                drawPath(park, MapPark)
            }
            if (scene == MapScene.Drive) {
            val park = Path().apply {
                moveTo(-10f * sx, 560f * sy)
                quadraticTo(100f * sx, 500f * sy, 190f * sx, 560f * sy)
                quadraticTo(280f * sx, 620f * sy, 400f * sx, 520f * sy)
                lineTo(400f * sx, 860f * sy)
                lineTo(-10f * sx, 860f * sy)
                close()
            }
            drawPath(park, NavMapPark)
        }
        if (scene == MapScene.Errand) {
                val park = Path().apply {
                    moveTo(-10f * sx, 270f * sy)
                    quadraticTo(90f * sx, 230f * sy, 170f * sx, 270f * sy)
                    quadraticTo(250f * sx, 310f * sy, 400f * sx, 250f * sy)
                    lineTo(400f * sx, 330f * sy)
                    lineTo(-10f * sx, 330f * sy)
                    close()
                }
                drawPath(park, MapPark)
            }
            streets(scene).forEach {
                drawLine(White, p(it.x1, it.y1), p(it.x2, it.y2), it.width * sx, cap = StrokeCap.Round)
            }
            when (scene) {
                MapScene.Route -> {
                    route(listOf(p(95f, 175f), p(112f, 120f), p(250f, 104f), p(275f, 50f)), sx)
                    drawRoundRect(Ink, p(266f, 41f), Size(18f * sx, 18f * sx), CornerRadius(5f * sx))
                    drawCircle(Yellow, 8f * sx, p(95f, 175f))
                    drawCircle(Ink, 8f * sx, p(95f, 175f), style = Stroke(3f * sx))
                }
                MapScene.Approach -> {
                    route(listOf(p(118f, 330f), p(140f, 230f), p(200f, 218f), p(204f, 140f)), sx)
                    drawCircle(Ink, 9f * sx, p(204f, 140f))
                    drawCircle(Yellow, 3.5f * sx, p(204f, 140f))
                    val label = TextStyle(color = MapLabel, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    drawText(measurer, "You", p(222f, 120f), label)
                    drawText(measurer, "Bauchi Rd", p(30f, 280f), label)
                    drawRoundRect(Ink, p(100f, 312f), Size(38f * sx, 38f * sx), CornerRadius(12f * sx))
                }
                MapScene.Drive -> {
                val points = listOf(p(120f, 470f), p(135f, 360f), p(255f, 330f), p(270f, 245f))
                val path = Path().apply { moveTo(points[0].x, points[0].y); points.drop(1).forEach { lineTo(it.x, it.y) } }
                drawPath(path, White, style = Stroke(13f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(path, NavBlue, style = Stroke(7f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round))
                val pickup = p(270f, 245f)
                drawCircle(SuccessGreen, 13f * sx, pickup)
                drawCircle(White, 13f * sx, pickup, style = Stroke(4f * sx))
                drawCircle(White, 4.5f * sx, pickup)
                val me = p(120f, 470f)
                drawCircle(NavBlue.copy(alpha = 0.18f), 26f * sx, me)
                drawCircle(NavBlue, 15f * sx, me)
                drawCircle(White, 15f * sx, me, style = Stroke(4f * sx))
                val arrow = Path().apply {
                    moveTo(me.x, me.y - 8f * sx); lineTo(me.x + 6f * sx, me.y + 6f * sx); lineTo(me.x, me.y + 3f * sx)
                    lineTo(me.x - 6f * sx, me.y + 6f * sx); close()
                }
                drawPath(arrow, White)
            }
            MapScene.Errand -> {
                    // M70 262 Q120 205 175 190 T250 150 T300 92 (each T mirrors the previous control point)
                    val path = Path().apply {
                        moveTo(70f * sx, 262f * sy)
                        quadraticTo(120f * sx, 205f * sy, 175f * sx, 190f * sy)
                        quadraticTo(230f * sx, 175f * sy, 250f * sx, 150f * sy)
                        quadraticTo(270f * sx, 125f * sy, 300f * sx, 92f * sy)
                    }
                    drawPath(path, Ink, style = Stroke(7f * sx, cap = StrokeCap.Round))
                    drawPath(path, Yellow, style = Stroke(3.5f * sx, cap = StrokeCap.Round))
                    drawRoundRect(Ink, p(291f, 83f), Size(19f * sx, 19f * sx), CornerRadius(5f * sx))
                    val measure = PathMeasure().apply { setPath(path, false) }
                    val at = measure.getPosition(measure.length * progress.coerceIn(0f, 1f))
                    drawCircle(Yellow.copy(alpha = 0.35f), 16f * sx, at)
                    drawCircle(Yellow, 10f * sx, at)
                    drawCircle(Ink, 10f * sx, at, style = Stroke(3f * sx))
                }
                MapScene.Home -> {
                    // The passenger: a soft yellow halo and a yellow dot ringed in ink
                    val pin = p(195f, 150f)
                    drawCircle(Yellow.copy(alpha = 0.28f), 26f * sx, pin)
                    drawCircle(Yellow, 11f * sx, pin)
                    drawCircle(Ink, 11f * sx, pin, style = Stroke(3f * sx))
                    // Nearby: a car (yellow glyph) and a driver (yellow dot), as on the design
                    drawRoundRect(Ink, p(258f, 116f), Size(26f * sx, 26f * sx), CornerRadius(8f * sx))
                    val car = Path().apply {
                        moveTo(265f * sx, 134f * sy); lineTo(277f * sx, 134f * sy)
                        moveTo(268f * sx, 126f * sy); lineTo(274f * sx, 126f * sy); lineTo(276f * sx, 131f * sy)
                        lineTo(266f * sx, 131f * sy); close()
                    }
                    drawPath(car, Yellow, style = Stroke(2f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawRoundRect(Ink, p(86f, 176f), Size(26f * sx, 26f * sx), CornerRadius(8f * sx))
                    drawCircle(Yellow, 5f * sx, p(99f, 189f))
                    val label = TextStyle(color = MapLabel, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    listOf("Terminus" to p(22f, 98f), "Rayfield" to p(276f, 46f), "Jos Main Market" to p(268f, 204f), "Bukuru Rd" to p(20f, 272f))
                        .forEach { (text, at) -> drawText(measurer, text, at, label) }
                }
            }
        }
    }
}

/** The route: an ink line with a yellow line on top. */
private fun DrawScope.route(points: List<Offset>, scale: Float) {
    val path = Path().apply {
        moveTo(points.first().x, points.first().y)
        points.drop(1).forEach { lineTo(it.x, it.y) }
    }
    drawPath(path, Ink, style = Stroke(6f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(path, Yellow, style = Stroke(3f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round))
}
