package com.tinride.shared.ui.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.foundation.Image
import com.tinride.shared.resources.Res
import com.tinride.shared.resources.tinride_logo
import org.jetbrains.compose.resources.painterResource
import com.tinride.shared.ui.theme.CardFill
import com.tinride.shared.ui.theme.DangerBadgeFill
import com.tinride.shared.ui.theme.DangerBadgeText
import com.tinride.shared.ui.theme.DisabledFill
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.Line
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.Success
import com.tinride.shared.ui.theme.SuccessBadgeFill
import com.tinride.shared.ui.theme.SuccessBadgeText
import com.tinride.shared.ui.theme.ToggleOff
import com.tinride.shared.ui.theme.WarningBadgeFill
import com.tinride.shared.ui.theme.WarningBadgeText
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow
import com.tinride.shared.ui.theme.Yellow as BrandYellow
import com.tinride.shared.ui.theme.MutedStrong as MutedStrongTone

/** Screen side padding from the spec. */
val ScreenPadding: Dp = 20.dp

/** Small capitals over a section or field ("RECENT", "SAVED PLACES", "PHONE NUMBER"). */
@Composable
fun Eyebrow(text: String, modifier: Modifier = Modifier, color: Color = Muted, size: androidx.compose.ui.unit.TextUnit = 10.5.sp) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(fontSize = size, letterSpacing = 0.6.sp),
        color = color,
        modifier = modifier,
    )
}

/** A chip: fully rounded, padding 8 × 13, border 1.5, 12 px ExtraBold. Selected is yellow. */
@Composable
fun AppChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    Row(
        modifier
            .clip(CircleShape)
            .background(if (selected) Yellow else White)
            .border(1.5.dp, if (selected) Yellow else Line, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        icon?.let { Icon(it, contentDescription = null, tint = Ink, modifier = Modifier.size(16.dp)) }
        Text(text, style = MaterialTheme.typography.labelMedium, color = Ink)
    }
}

/** The badge colours on the spec's components page. */
enum class BadgeKind(val fill: Color, val text: Color) {
    Success(SuccessBadgeFill, SuccessBadgeText),
    Warning(WarningBadgeFill, WarningBadgeText),
    Danger(DangerBadgeFill, DangerBadgeText),
    Dark(Ink, BrandYellow),
    Yellow(BrandYellow, Ink),
    Neutral(DisabledFill, Muted),
}

/** A badge: fully rounded, padding 3 × 9, 10.5 px ExtraBold ("Completed", "Verified", "NEW"). */
@Composable
fun Badge(text: String, kind: BadgeKind, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    Row(
        modifier.clip(CircleShape).background(kind.fill).padding(horizontal = 9.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        icon?.let { Icon(it, contentDescription = null, tint = kind.text, modifier = Modifier.size(12.dp)) }
        Text(text, style = MaterialTheme.typography.labelSmall, color = kind.text, maxLines = 1)
    }
}

/** Toggle looks from the designs: green (spec stylesheet, Park "Accepting bookings") or yellow (Profile, Settings). */
enum class ToggleStyle { Green, Yellow }

/**
 * The toggle. Green: 46 × 28, white knob 22, off is disabled fill with a line. Yellow: 50 × 30, ink knob 24, off is
 * a line-coloured track with a muted knob.
 */
@Composable
fun AppToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: ToggleStyle = ToggleStyle.Green,
) {
    val yellow = style == ToggleStyle.Yellow
    val width = if (yellow) 50.dp else 46.dp
    val height = if (yellow) 30.dp else 28.dp
    val knob = if (yellow) 24.dp else 22.dp
    val inset = 3.dp
    val knobOffset by animateDpAsState(if (checked) width - knob - inset else inset)
    val track = when {
        yellow && checked -> BrandYellow
        yellow -> Line
        checked -> Success
        else -> ToggleOff
    }
    val knobColor = when {
        yellow && checked -> Ink
        yellow -> MutedStrongTone
        else -> White
    }
    Box(
        modifier
            .size(width = width, height = height)
            .clip(CircleShape)
            .background(track)
            .clickable(enabled = enabled, role = Role.Switch) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.offset(x = knobOffset).size(knob).clip(CircleShape).background(knobColor))
    }
}

/** A card: radius 18, padding 14, 1 px line border, card fill. Clickable when [onClick] is set. */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    fill: Color = CardFill,
    border: Color? = Line,
    padding: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier
            .clip(shape)
            .background(fill)
            .then(if (border != null) Modifier.border(1.dp, border, shape) else Modifier)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        content = content,
    )
}

/** Initials in a rounded square (avatars, park logos: "PE", "IA"). */
@Composable
fun InitialsAvatar(
    name: String?,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    fill: Color = Ink,
    textColor: Color = Yellow,
    corner: Dp = size * 0.3f,
) {
    Box(
        modifier.size(size).clip(RoundedCornerShape(corner)).background(fill),
        contentAlignment = Alignment.Center,
    ) {
        Text(initials(name), color = textColor, style = MaterialTheme.typography.titleMedium.copy(fontSize = (size.value * 0.36f).sp))
    }
}

/** "Ahmed Danladi" → "AD"; empty → "?". */
fun initials(name: String?): String =
    name.orEmpty().trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2)
        .joinToString("") { it.first().uppercase() }.ifEmpty { "?" }

/** The progress bar: yellow on disabled fill, rounded. */
@Composable
fun ProgressBar(fraction: Float, modifier: Modifier = Modifier.fillMaxWidth(), track: Color = DisabledFill, height: Dp = 6.dp) {
    Box(modifier.height(height).clip(CircleShape).background(track)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(height).clip(CircleShape).background(Yellow))
    }
}

/**
 * The Tin Ride logo as on 01 Welcome: the pin mark (40 × 48) then "Tin" and "Ride" in a yellow tag (21 px
 * ExtraBold, tag 28 tall, r7). [mark] false gives the word mark alone; [markOnly] the pin mark alone (Login).
 */
@Composable
fun TinLogo(modifier: Modifier = Modifier, mark: Boolean = true, markOnly: Boolean = false, onDark: Boolean = false) {
    if (markOnly) {
        Image(painterResource(Res.drawable.tinride_logo), contentDescription = "Tin Ride", modifier = modifier.size(width = 48.dp, height = 48.dp))
        return
    }
    val style = MaterialTheme.typography.headlineSmall.copy(fontSize = 21.sp, letterSpacing = (-0.5).sp)
    // Design 01: the mark is 40 × 48 from the top; the word mark's tag sits 6 below the mark's top
    Row(modifier, verticalAlignment = Alignment.Top) {
        if (mark) {
            Image(painterResource(Res.drawable.tinride_logo), contentDescription = null, modifier = Modifier.size(width = 40.dp, height = 48.dp))
            Spacer(Modifier.width(10.dp))
        }
        Row(Modifier.padding(top = if (mark) 6.dp else 0.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Tin", style = style, color = if (onDark) White else Ink)
            Spacer(Modifier.width(5.dp))
            Box(Modifier.height(28.dp).clip(RoundedCornerShape(7.dp)).background(BrandYellow).padding(horizontal = 7.dp), contentAlignment = Alignment.Center) {
                Text("Ride", style = style, color = Ink)
            }
        }
    }
}

/**
 * The plain page header: padding 22 top, 20 sides, 14 bottom; title 22 px ExtraBold; an optional back button and
 * trailing actions ("Your route", "Settings", "Driver tools").
 */
@Composable
fun PageHeader(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    /** 14 per the stylesheet; some designs differ (19 Places: 10). */
    bottom: Dp = 14.dp,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier.fillMaxWidth().statusBarsPadding().padding(start = ScreenPadding, end = ScreenPadding, top = 22.dp, bottom = bottom),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        onBack?.let { BackButton(it) }
        Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        actions()
    }
}

/**
 * The coloured hero header (yellow, or ink with [dark]) that many designs open with. Everything sits at the design's
 * coordinates inside a box [height] tall below the status bar (the colour runs up behind it): the back button at
 * ([sidePadding], [backTop]), the eyebrow after it on [eyebrowBaseline], the title on [titleBaseline], the subtitle
 * from [subtitleBaseline] (16 line height). Defaults are design 27 Scan's; [content] is placed in the same box.
 */
@Composable
fun HeroHeader(
    eyebrow: String,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    dark: Boolean = false,
    onBack: (() -> Unit)? = null,
    height: Dp = 180.8.dp,
    bottomRadius: Dp = 32.dp,
    sidePadding: Dp = 24.dp,
    backTop: Dp = 28.dp,
    backSize: Dp = 44.dp,
    eyebrowGap: Dp = 12.dp,
    eyebrowSize: TextUnit = 13.sp,
    eyebrowBaseline: Dp = 55.dp,
    titleBaseline: Dp = 109.dp,
    subtitleBaseline: Dp = 139.8.dp,
    subtitleEnd: Dp = 0.dp,
    trailing: @Composable BoxScope.() -> Unit = {},
    content: @Composable BoxScope.() -> Unit = {},
) {
    val fill = if (dark) Ink else Yellow
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = bottomRadius, bottomEnd = bottomRadius)).background(fill)) {
        Spacer(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars))
        Box(Modifier.fillMaxWidth().height(height).padding(horizontal = sidePadding)) {
            onBack?.let { BackButton(it, on = if (dark) BackButtonOn.Dark else BackButtonOn.Yellow, size = backSize, modifier = Modifier.padding(top = backTop)) }
            Text(
                eyebrow.uppercase(),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = eyebrowSize, letterSpacing = 0.4.sp),
                color = if (dark) Yellow else Ink,
                modifier = Modifier.padding(start = if (onBack != null) backSize + eyebrowGap else 0.dp).paddingFromBaseline(top = eyebrowBaseline),
            )
            Text(
                title,
                style = MaterialTheme.typography.displaySmall.copy(letterSpacing = (-1).sp, lineHeight = 32.sp),
                color = if (dark) White else Ink,
                modifier = Modifier.paddingFromBaseline(top = titleBaseline),
            )
            subtitle?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 16.sp),
                    color = if (dark) White.copy(alpha = 0.7f) else Ink,
                    modifier = Modifier.padding(end = subtitleEnd).paddingFromBaseline(top = subtitleBaseline),
                )
            }
            trailing()
            content()
        }
    }
}

/** A tappable settings/menu row: title, optional subtitle, and a trailing slot (chevron, toggle, value). */
@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    titleColor: Color = Ink,
    leading: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = titleColor)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Muted) }
        }
        trailing()
    }
}

/** A 1 px divider in the line colour. */
@Composable
fun LineDivider(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(Line))
}

/**
 * The designs measure bottom elements from the very bottom of the screen (the home-indicator area included). Use
 * this as the bottom padding of a screen's last element: the design's distance, or the system navigation bar if
 * it's taller, so nothing sits under the gesture bar or buttons.
 */
@Composable
fun designBottom(distance: Dp): Dp =
    maxOf(WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(), distance)
