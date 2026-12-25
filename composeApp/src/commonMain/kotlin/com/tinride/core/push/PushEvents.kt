package com.tinride.core.push

import com.tinride.core.util.SessionEnd

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * A push notification's data, as the backend sends it (push/Notifier there): [type] ride_request (drivers),
 * trip_update (passengers) or trip_cancelled (drivers), and the ride.
 */
data class PushData(val type: String, val rideId: String?, val title: String?, val body: String?) {
    companion object {
        fun of(data: Map<String, String>) = PushData(data["type"].orEmpty(), data["rideId"], data["title"], data["body"])
    }
}

/**
 * Where the platforms hand pushes to the shared app: the Firebase token, a tapped notification, and messages that
 * arrive while the app is open (shown in the app, not as a system notification). Fed by TinMessagingService on
 * Android and by Swift (AppDelegate) on iOS.
 */
object PushEvents {
    private val _token = MutableStateFlow<String?>(null)
    /** This phone's Firebase token; sent to the backend while someone is logged in. */
    val token: StateFlow<String?> = _token.asStateFlow()

    // Replayed: a tap that opened the app arrives before the app collects it
    private val _taps = MutableSharedFlow<PushData>(replay = 1, extraBufferCapacity = 4)
    val taps: SharedFlow<PushData> = _taps.asSharedFlow()

    private val _received = MutableSharedFlow<PushData>(extraBufferCapacity = 8)
    /** Pushes that arrived while the app was open. */
    val received: SharedFlow<PushData> = _received.asSharedFlow()

    /** Set by the platform: in the foreground, pushes go to [received] instead of the notification shade. */
    var appInForeground: Boolean = false

    fun onToken(token: String) {
        if (token.isNotBlank()) _token.value = token
    }

    fun onTap(data: Map<String, String>) {
        _taps.tryEmit(PushData.of(data))
    }

    /**
     * A push while the app runs. The silent account pushes log out at once (the old phone after a login elsewhere,
     * or a suspended account); the rest go to [received].
     */
    fun onReceived(data: Map<String, String>) {
        when (data["type"]) {
            LOGGED_IN_ELSEWHERE -> SessionEnd.signalReplaced()
            ACCOUNT_STOPPED -> SessionEnd.signal()
            else -> _received.tryEmit(PushData.of(data))
        }
    }

    /** Silent pushes: nothing to show, only for the app to act on. */
    fun isSilent(data: Map<String, String>) = data["type"] == LOGGED_IN_ELSEWHERE || data["type"] == ACCOUNT_STOPPED

    const val LOGGED_IN_ELSEWHERE = "logged_in_elsewhere"
    const val ACCOUNT_STOPPED = "account_stopped"

    /** The tap has been handled; a later collector mustn't act on it again. */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun tapHandled() = _taps.resetReplayCache()
}

/** A short ring and vibration for a new ride request on screen (Android: notification sound; iOS: a system sound). */
expect fun alertRideRequest()
