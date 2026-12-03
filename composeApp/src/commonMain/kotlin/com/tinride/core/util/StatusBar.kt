package com.tinride.core.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect

/**
 * Light status-bar icons while the calling screen is shown, for screens that start with a dark (ink) header such
 * as Driver Home and Profile. The app's default is dark icons on white.
 *
 * Counted rather than save-and-restore: during navigation the next screen's effect starts before the previous
 * screen's is disposed, so two dark-header screens in a row must not switch the icons back in between.
 */
@Composable
fun LightStatusBarIcons() {
    val setIcons = rememberStatusBarIconsSetter()
    DisposableEffect(Unit) {
        LightStatusBarRequests.count++
        setIcons(true)
        onDispose {
            LightStatusBarRequests.count--
            setIcons(LightStatusBarRequests.count > 0)
        }
    }
}

private object LightStatusBarRequests {
    var count = 0
}

/** Platform switch for the status-bar icons: true for light icons (on dark), false for dark icons (on light). */
@Composable
internal expect fun rememberStatusBarIconsSetter(): (light: Boolean) -> Unit
