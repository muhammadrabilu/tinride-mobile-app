package com.tinride

import com.tinride.core.push.PushEvents
import com.tinride.core.push.AndroidPush
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.tinride.ui.App
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.init

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // File and photo pickers (FileKit) need the activity
        FileKit.init(this)
        setContent { App() }
        // Opened by tapping a notification
        AndroidPush.tapData(intent)?.let(PushEvents::onTap)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        AndroidPush.tapData(intent)?.let(PushEvents::onTap)
    }

    // Pushes that arrive while the app is on screen are shown in it, not in the notification shade
    override fun onStart() {
        super.onStart()
        PushEvents.appInForeground = true
    }

    override fun onStop() {
        PushEvents.appInForeground = false
        super.onStop()
    }
}
