package com.tinride.admin.api

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.tinride.admin.AdminConfig
import java.time.Duration
import java.time.Instant

/**
 * The logged-in admin. The token is only ever kept in memory: closing the app logs out, and the server
 * ends admin sessions after a few hours anyway.
 */
class Session {
    var token by mutableStateOf<String?>(null)
        private set
    var phoneNumber by mutableStateOf<String?>(null)
        private set
    var startedAt by mutableStateOf<Instant?>(null)
        private set

    // Why the last session ended, for the login screen; null after a normal logout
    var endedBecause by mutableStateOf<String?>(null)
        private set

    val endsAt: Instant? get() = startedAt?.plus(Duration.ofHours(AdminConfig.SESSION_HOURS))

    fun start(token: String, phoneNumber: String) {
        this.token = token
        this.phoneNumber = phoneNumber
        startedAt = Instant.now()
        endedBecause = null
    }

    fun end(reason: String? = null) {
        token = null
        startedAt = null
        endedBecause = reason
    }
}
