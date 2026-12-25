package com.tinride.core.push

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.messaging.FirebaseMessaging
import com.tinride.MainActivity
import com.tinride.R

/** The app's Context for push code that runs outside an Activity (set in MainApplication). */
object AndroidPush {
    lateinit var context: Context

    /** Must match the backend (PushMessage.REQUESTS_CHANNEL / TRIP_CHANNEL). */
    const val REQUESTS = "ride_requests"
    const val TRIP = "trip_updates"

    /** Intent extras that carry a tapped notification's data to MainActivity. */
    const val EXTRA_PREFIX = "push."

    fun start(context: Context) {
        this.context = context.applicationContext
        createChannels(context)
        // The current token (onNewToken only fires when it changes)
        runCatching { FirebaseMessaging.getInstance().token.addOnSuccessListener { PushEvents.onToken(it) } }
    }

    private fun createChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        // Requests ring like a call so they're not missed; drivers can change it in Settings
        val requests = NotificationChannel(REQUESTS, "Ride requests", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "New rides offered to you while you're online"
            setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE).build())
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 600, 300, 600, 300, 600)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        val trip = NotificationChannel(TRIP, "Trip updates", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "Your driver accepted, arrived, or your trip ended"
        }
        manager.createNotificationChannels(listOf(requests, trip))
    }

    /** Shows a push in the notification shade; tapping it opens the app on its screen. */
    fun show(context: Context, data: Map<String, String>) {
        val channel = if (data["channel"] == REQUESTS) REQUESTS else TRIP
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            data.forEach { (k, v) -> putExtra(EXTRA_PREFIX + k, v) }
        }
        val id = (data["rideId"] ?: data["type"]).hashCode()
        val tap = PendingIntent.getActivity(context, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.mipmap.ic_launcher_monochrome)
            .setContentTitle(data["title"])
            .setContentText(data["body"])
            .setStyle(NotificationCompat.BigTextStyle().bigText(data["body"]))
            .setPriority(if (channel == REQUESTS) NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(if (channel == REQUESTS) NotificationCompat.CATEGORY_CALL else NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setContentIntent(tap)
            // A request is only open for 20 s
            .apply { if (channel == REQUESTS) setTimeoutAfter(20_000) }
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (e: SecurityException) {
            // Notifications not allowed (Android 13+): the app still works, requests show while it's open
        }
    }

    /** The data of a notification that opened [intent], or null. */
    fun tapData(intent: Intent?): Map<String, String>? {
        val extras = intent?.extras ?: return null
        val data = extras.keySet().filter { it.startsWith(EXTRA_PREFIX) }
            .associate { it.removePrefix(EXTRA_PREFIX) to (extras.getString(it) ?: "") }
        return data.takeIf { it.isNotEmpty() }
    }
}

actual fun alertRideRequest() {
    val context = AndroidPush.context
    runCatching { RingtoneManager.getRingtone(context, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))?.play() }
    runCatching {
        val vibrator = context.getSystemService(Vibrator::class.java)
        if (Build.VERSION.SDK_INT >= 26) vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 300, 150, 300), -1))
    }
}
