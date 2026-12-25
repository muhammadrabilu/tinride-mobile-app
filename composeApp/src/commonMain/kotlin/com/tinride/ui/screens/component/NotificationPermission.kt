package com.tinride.ui.screens.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import dev.icerock.moko.permissions.Permission
import dev.icerock.moko.permissions.compose.BindEffect
import dev.icerock.moko.permissions.compose.rememberPermissionsControllerFactory
import dev.icerock.moko.permissions.notifications.REMOTE_NOTIFICATION

/** Asks to show notifications (Android 13+, iOS). True when allowed; asked at most once by the system. */
fun interface NotificationPermission {
    suspend fun request(): Boolean
}

@Composable
fun rememberNotificationPermission(): NotificationPermission {
    val factory = rememberPermissionsControllerFactory()
    val controller = remember(factory) { factory.createPermissionsController() }
    BindEffect(controller)
    return remember(controller) {
        NotificationPermission {
            try {
                controller.providePermission(Permission.REMOTE_NOTIFICATION)
                true
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                // Denied, denied for good, or dismissed: the app works, without pushes
                false
            }
        }
    }
}
