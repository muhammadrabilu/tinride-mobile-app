package com.tinride.shared.ui.component

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tinride.shared.ui.theme.jakarta

// Helpers for building a screen straight from its SVG (docs/design/screens): text styles as the SVG writes them
// (font-size / font-weight / letter-spacing) and positions as its coordinates. See tools/design/README.md.

/** The design's text style: Plus Jakarta Sans at [size] px, [weight] (400–800), [tracking] letter spacing. */
@Composable
fun ds(size: Float, weight: Int, tracking: Float = 0f, lineHeight: Float = size * 1.3f): TextStyle =
    TextStyle(fontFamily = jakarta, fontSize = size.sp, fontWeight = FontWeight(weight), letterSpacing = tracking.sp, lineHeight = lineHeight.sp)

/** Places a box's top-left corner at ([x], [y]) inside a Box laid out in design coordinates. */
fun Modifier.at(x: Dp = 0.dp, y: Dp = 0.dp): Modifier = padding(start = x, top = y)

/** Places text so its first baseline is at [baseline], starting at [x] (the SVG's text x / y). */
fun Modifier.baselineAt(x: Dp = 0.dp, baseline: Dp): Modifier = padding(start = x).paddingFromBaseline(top = baseline)
