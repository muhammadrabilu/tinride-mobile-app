package com.tinride.core.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Composable
internal actual fun rememberStatusBarIconsSetter(): (light: Boolean) -> Unit {
    val view = LocalView.current
    return remember(view) {
        { light ->
            view.context.findActivity()?.window?.let { window ->
                // "Appearance light status bars" means dark icons, for light backgrounds
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !light
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
