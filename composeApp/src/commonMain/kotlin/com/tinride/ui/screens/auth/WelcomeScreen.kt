package com.tinride.ui.screens.auth

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.tinride.shared.resources.Res
import com.tinride.shared.resources.welcome_illustration
import com.tinride.shared.ui.component.TinLogo
import com.tinride.shared.ui.component.designBottom
import com.tinride.shared.ui.icon.TinIcons
import com.tinride.shared.ui.theme.CardFill
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.Line
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.PagerDot
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.painterResource
import kotlin.math.roundToInt

@Serializable
object WelcomeScreenDestination

/**
 * Design 01 Welcome / Get started: logo and "Plateau State", the illustration, "Ride anywhere in Jos", and the
 * swipe-to-continue button. Opens Login (02 sign up isn't built yet). The pager dots are as designed; only the
 * first slide exists.
 */
@Composable
fun WelcomeScreen(navController: NavController) {
    // The design measures the bottom from the very bottom of the screen (home indicator included)
    val bottom = designBottom(23.dp)
    Column(Modifier.fillMaxSize().background(White).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 24.dp),
            verticalAlignment = Alignment.Top,
        ) {
            TinLogo(Modifier.weight(1f))
            Box(
                Modifier.padding(top = 5.dp).height(30.dp).clip(CircleShape).background(CardFill).border(1.dp, Line, CircleShape)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("🇳🇬 Plateau State", style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp))
            }
        }
        Image(
            painterResource(Res.drawable.welcome_illustration),
            contentDescription = "A Tin Ride taxi on a road in Jos",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 15.dp).padding(top = 6.dp).aspectRatio(360f / 322f),
        )
        Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.Center) {
            Box(Modifier.size(width = 26.dp, height = 8.dp).clip(CircleShape).background(Yellow))
            repeat(2) {
                Spacer(Modifier.width(7.dp))
                Box(Modifier.size(8.dp).clip(CircleShape).background(PagerDot))
            }
        }
        Text(
            "Ride anywhere in Jos",
            style = MaterialTheme.typography.displaySmall.copy(fontSize = 27.sp, letterSpacing = (-0.8).sp),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 13.dp, start = 24.dp, end = 24.dp),
        )
        Text(
            "Car, keke or motorcycle — a verified driver at your door in minutes.",
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp),
            color = Muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, start = 40.dp, end = 40.dp),
        )
        Spacer(Modifier.weight(1f))
        SwipeToStart(Modifier.padding(horizontal = 17.dp)) { navController.navigate(LoginScreenDestination) }
        Text(
            "Swipe right to continue · Rides & inter-city travel across Plateau",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = Muted,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.fillMaxWidth().padding(top = 9.dp, bottom = bottom, start = 8.dp, end = 8.dp),
        )
    }
}

/**
 * "Get started ›››" (design: ink pill 66 tall inside a 3 px yellow ring, yellow glow, a 52 yellow thumb with an
 * arrow). Drag the thumb past 60% to continue; a tap continues too, for anyone who can't swipe.
 */
@Composable
private fun SwipeToStart(modifier: Modifier = Modifier, onDone: () -> Unit) {
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    val density = LocalDensity.current
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(72.dp)
            .shadow(24.dp, CircleShape, ambientColor = Yellow.copy(alpha = 0.35f), spotColor = Yellow.copy(alpha = 0.35f))
            .clip(CircleShape)
            .background(Yellow)
            .padding(3.dp)
            .clip(CircleShape)
            .background(Ink)
            .semantics {
                role = Role.Button
                onClick(label = "Get started") { onDone(); true }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val thumb = 52.dp
        val travel = with(density) { (maxWidth - thumb - 14.dp).toPx() }
        Text(
            "Get started  ›››",
            style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 0.2.sp),
            color = Yellow,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(start = 40.dp),
        )
        Box(
            Modifier
                .offset { IntOffset(offset.value.roundToInt(), 0) }
                .padding(start = 7.dp)
                .size(thumb)
                .clip(CircleShape)
                .background(Yellow)
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        scope.launch { offset.snapTo((offset.value + delta).coerceIn(0f, travel)) }
                    },
                    onDragStopped = {
                        if (offset.value > travel * 0.6f) {
                            offset.animateTo(travel)
                            onDone()
                            offset.snapTo(0f)
                        } else {
                            offset.animateTo(0f)
                        }
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(TinIcons.ArrowRight, contentDescription = null, tint = Ink, modifier = Modifier.size(24.dp))
        }
        // The rest of the pill answers a tap too
        Box(Modifier.fillMaxSize().padding(start = 66.dp).clip(RoundedCornerShape(33.dp)).clickable(onClick = onDone))
    }
}
