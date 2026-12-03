package com.tinride

import androidx.compose.ui.window.ComposeUIViewController
import com.tinride.core.util.IOSAppVault
import com.tinride.ui.App
import platform.Foundation.NSUserDefaults
import platform.UIKit.UIViewController

fun MainViewController(): UIViewController {
    // The Keychain survives deleting the app; UserDefaults doesn't. A fresh install starts signed out.
    val defaults = NSUserDefaults.standardUserDefaults
    if (!defaults.boolForKey("alreadyInstalled")) {
        IOSAppVault().vault().clear()
        defaults.setBool(true, "alreadyInstalled")
    }
    return ComposeUIViewController { App() }
}
