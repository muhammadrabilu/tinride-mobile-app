package com.tinride.shared.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tinride.shared.ui.icon.TinIcons
import com.tinride.shared.ui.theme.CardFill
import com.tinride.shared.ui.theme.Danger
import com.tinride.shared.ui.theme.DisabledFill
import com.tinride.shared.ui.theme.DisabledText
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.InkTrack
import com.tinride.shared.ui.theme.InkButton
import com.tinride.shared.ui.theme.Line
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow

/**
 * The spec's button looks (page 2): Primary yellow, Dark (ink with yellow text), Outline (white with a line); Danger
 * (red with white text) for what can't be undone, like deleting the account.
 */
enum class ButtonStyle { Primary, Dark, Outline, Danger }

private fun colorsFor(style: ButtonStyle, enabled: Boolean): Pair<Color, Color> = when {
    !enabled -> DisabledFill to DisabledText
    style == ButtonStyle.Primary -> Yellow to Ink
    style == ButtonStyle.Dark -> Ink to Yellow
    style == ButtonStyle.Danger -> Danger to White
    else -> White to Ink
}

/**
 * The full-width main button: height 54, radius 16, 15 px ExtraBold. Primary has the spec's yellow glow
 * (0 8 20, yellow at 35%). Disabled looks the same for every style: disabled fill and disabled text.
 */
@Composable
fun AppButton(
    text: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    style: ButtonStyle = ButtonStyle.Primary,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
    // Most screens use 54 / 16; some designs differ (Book 56 / 18, Scan 58 / 18), so they can say so
    height: Dp = 54.dp,
    radius: Dp = 16.dp,
    /** A 2 px outline, e.g. the yellow edge on dark "Scan ID card" buttons. */
    outline: Color? = null,
    textStyle: TextStyle = MaterialTheme.typography.titleMedium,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    val (fill, content) = colorsFor(style, enabled)
    val glow = if (enabled && style == ButtonStyle.Primary) {
        Modifier.shadow(14.dp, shape, ambientColor = Yellow.copy(alpha = 0.35f), spotColor = Yellow.copy(alpha = 0.35f))
    } else Modifier
    Surface(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = shape,
        color = fill,
        contentColor = content,
        border = when {
            outline != null && enabled -> BorderStroke(2.dp, outline)
            style == ButtonStyle.Outline && enabled -> BorderStroke(1.5.dp, Line)
            else -> null
        },
        modifier = modifier.then(glow).height(height),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (loading) {
                CircularProgressIndicator(color = content, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    icon?.let { Icon(it, contentDescription = null, modifier = Modifier.size(20.dp)) }
                    Text(text, style = textStyle)
                }
            }
        }
    }
}

/** The small button: height 40, radius 12, 13 px, as wide as its text ("Add trip", "My ID card"). */
@Composable
fun SmallButton(
    text: String,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.Primary,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    onClick: () -> Unit,
) {
    val (fill, content) = colorsFor(style, enabled)
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        color = fill,
        contentColor = content,
        border = if (style == ButtonStyle.Outline && enabled) BorderStroke(1.5.dp, Line) else null,
        modifier = modifier.height(40.dp),
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        ) {
            icon?.let { Icon(it, contentDescription = null, modifier = Modifier.size(16.dp)) }
            Text(text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** Where the back button sits, which decides its colours (as on the spec's screens). */
enum class BackButtonOn {
    /** White page: card fill with a line border, ink chevron. */
    Light,

    /** Yellow header: ink square, yellow chevron. */
    Yellow,

    /** Dark header: yellow square, ink chevron. */
    Dark,

    /** Yellow header, white variant (07 Travel): white square with a line border, ink chevron. */
    White,

    /** Ink header, quiet variant (08 Park detail): raised ink square with a darker edge, white chevron. */
    InkCard,
}

/** The round white back button floating on a map (Book, Live Trip): 44, with a soft shadow. */
@Composable
fun MapBackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .shadow(10.dp, CircleShape, ambientColor = Ink.copy(alpha = 0.15f), spotColor = Ink.copy(alpha = 0.15f))
            .size(44.dp)
            .clip(CircleShape)
            .background(White)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(TinIcons.BackMap, contentDescription = "Back", tint = Ink, modifier = Modifier.size(20.dp))
    }
}

/** The 42 × 42 back button, radius 14. */
@Composable
fun BackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    on: BackButtonOn = BackButtonOn.Light,
    size: Dp = 42.dp,
    // Light pages use the 2.2 stroke chevron; yellow and ink headers the 2.5 one (designs 04, 27)
    icon: ImageVector = if (on == BackButtonOn.Light) TinIcons.Back else TinIcons.BackBold,
) {
    val shape = RoundedCornerShape(14.dp)
    val (fill, tint) = when (on) {
        BackButtonOn.Light -> CardFill to Ink
        BackButtonOn.Yellow -> Ink to Yellow
        BackButtonOn.Dark -> Yellow to Ink
        BackButtonOn.White -> White to Ink
        BackButtonOn.InkCard -> InkButton to White
    }
    Box(
        modifier
            .size(size)
            .clip(shape)
            .background(fill)
            .then(
                when (on) {
                    BackButtonOn.Light, BackButtonOn.White -> Modifier.border(1.dp, Line, shape)
                    BackButtonOn.InkCard -> Modifier.border(1.dp, InkTrack, shape)
                    else -> Modifier
                },
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = "Back", tint = tint, modifier = Modifier.size(20.dp))
    }
}
