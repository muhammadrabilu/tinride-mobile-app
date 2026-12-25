package com.tinride.core.push

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Firebase messages. The backend sends data-only messages to Android, so this runs for every push: with the app open
 * it's handed to the app (shown in it); otherwise it becomes a notification on its channel.
 */
class TinMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        PushEvents.onToken(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val data = message.data
        if (data.isEmpty()) return
        // Silent account pushes never show; they log out even with the app in the background
        if (PushEvents.appInForeground || PushEvents.isSilent(data)) PushEvents.onReceived(data) else AndroidPush.show(this, data)
    }
}
