package com.tinride.ui.screens.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tinride.shared.ui.theme.DisabledText
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.TravelButtonEdge
import com.tinride.shared.ui.theme.TravelButtonLight
import com.tinride.shared.ui.theme.Yellow
import com.tinride.ui.TopLevelDestination

/**
 * The bottom navigation, measured on the designs (17, 29, 35, 12): ink bar 70 tall (to the screen bottom) in five equal columns, 22 px
 * icons 16.5 below the bar's top, 10 px ExtraBold labels on a baseline 51.5 below it; yellow for the open tab,
 * disabled text for the rest. The raised Travel tab: a 74 yellow ring around a 66 gradient circle with a 4 px ink
 * edge, its top 24.5 above the bar, the coloured bus inside, and a yellow label 7 lower than the others.
 */
@Composable
fun BottomBar(
    tabs: List<TopLevelDestination>,
    isSelected: (TopLevelDestination) -> Boolean,
    onSelect: (TopLevelDestination) -> Unit,
) {
    // The design's bar is 70 tall to the very bottom of the screen (home indicator over it); keep that, growing only
    // if the system bar needs more room below the labels
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Box(Modifier.fillMaxWidth().background(Ink)) {
        Row(Modifier.fillMaxWidth().height(maxOf(70.dp, 46.dp + navInset))) {
            tabs.forEach { tab ->
                val selected = isSelected(tab)
                val color = if (selected || tab.raised) Yellow else DisabledText
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                        ) { onSelect(tab) },
                    contentAlignment = Alignment.TopCenter,
                ) {
                    if (tab.raised) {
                        Box(
                            Modifier
                                .offset(y = (-24.5).dp)
                                .shadow(20.dp, CircleShape, ambientColor = Yellow.copy(alpha = 0.5f), spotColor = Yellow.copy(alpha = 0.5f))
                                .size(74.dp)
                                .clip(CircleShape)
                                .background(Ink)
                                .border(2.dp, Yellow, CircleShape)
                                .padding(4.dp)
                                .clip(CircleShape)
                                .background(Brush.radialGradient(listOf(TravelButtonLight, Yellow, TravelButtonEdge)))
                                .border(4.dp, Ink, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(tab.icon, contentDescription = null, modifier = Modifier.offset(y = 3.2.dp).size(32.dp))
                        }
                        Text(tab.text, style = labelStyle(), color = color, modifier = Modifier.padding(top = 49.dp))
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                if (selected) tab.selectedIcon else tab.icon,
                                contentDescription = null,
                                tint = color,
                                modifier = Modifier.padding(top = 16.5.dp).size(22.dp),
                            )
                            Text(tab.text, style = labelStyle(), color = color, modifier = Modifier.padding(top = 2.6.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun labelStyle(): TextStyle = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 13.sp)
