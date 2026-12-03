package com.tinride.shared.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Hand-made variants the generator can't see: same paths as a TinIcons icon, styled differently in a design.

private val homeSolid: ImageVector by lazy {
    ImageVector.Builder("HomeSolid", 24.dp, 24.dp, 24f, 24f)
        .addPath(
            addPathNodes("M3 11l9-8 9 8M5 10v10h5v-6h4v6h5V10"),
            fill = SolidColor(Color.Black),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2.2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
        .build()
}

/** The park bar's selected Home (design 12): the outline home, filled and stroked in the tint. */
val TinIcons.HomeSolid: ImageVector get() = homeSolid
