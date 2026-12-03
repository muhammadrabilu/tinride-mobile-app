package com.tinride.core.util

import androidx.compose.runtime.Composable
import platform.UIKit.UIApplication
import platform.UIKit.UIStatusBarStyleDarkContent
import platform.UIKit.UIStatusBarStyleLightContent
import platform.UIKit.setStatusBarStyle

// The app-wide style works because Info.plist sets UIViewControllerBasedStatusBarAppearance to NO; Compose's
// single view controller can't vary it per screen otherwise.
@Suppress("DEPRECATION")
@Composable
internal actual fun rememberStatusBarIconsSetter(): (light: Boolean) -> Unit = { light ->
    UIApplication.sharedApplication.setStatusBarStyle(
        if (light) UIStatusBarStyleLightContent else UIStatusBarStyleDarkContent,
        animated = true,
    )
}
