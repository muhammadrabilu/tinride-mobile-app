package com.tinride.ui.screens.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.tinride.core.util.AppToast
import com.tinride.shared.ui.theme.Danger
import com.tinride.shared.ui.theme.Ink
import kotlinx.coroutines.delay

/** Shows AppToast's messages above everything, near the bottom. App() puts it on top of the NavHost. */
@Composable
fun ToastHost() {
    val toast by AppToast.current.collectAsState()
    LaunchedEffect(toast?.id) {
        val shown = toast ?: return@LaunchedEffect
        delay(shown.millis)
        AppToast.dismiss(shown.id)
    }
    Box(Modifier.fillMaxSize().navigationBarsPadding().padding(bottom = 96.dp), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(
            visible = toast != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
        ) {
            val shown = toast ?: return@AnimatedVisibility
            Surface(
                color = if (shown.isError) Danger else Ink,
                shape = RoundedCornerShape(14.dp),
                shadowElevation = 4.dp,
                modifier = Modifier.padding(horizontal = 24.dp).widthIn(max = 420.dp),
            ) {
                Text(
                    shown.text,
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
        }
    }
}
