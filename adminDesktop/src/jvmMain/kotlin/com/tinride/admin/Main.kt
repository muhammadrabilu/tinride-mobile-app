package com.tinride.admin

import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.tinride.admin.api.AdminApi
import com.tinride.admin.api.Session
import com.tinride.admin.ui.AdminApp
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.skia.Image

fun main() = application {
    val session = remember { Session() }
    val api = remember { AdminApi(session) }
    // The window's own icon (resources/admin_icon.png, if there is one): the Dock and taskbar use it when running
    // from the IDE, where there's no app bundle
    val icon = remember {
        Thread.currentThread().contextClassLoader.getResourceAsStream("admin_icon.png")
            ?.use { BitmapPainter(Image.makeFromEncoded(it.readBytes()).toComposeImageBitmap()) }
    }
    Window(
        title = "Tinride Admin",
        icon = icon,
        state = rememberWindowState(width = 1320.dp, height = 860.dp),
        onCloseRequest = {
            // Ends the session on the server too, so the token can't be used after the app is closed
            if (session.token != null) runBlocking { withTimeoutOrNull(2_000) { api.logout() } }
            exitApplication()
        },
    ) {
        AdminApp(api, session)
    }
}
