package com.tinride.admin

import java.util.UUID
import java.util.prefs.Preferences

object AdminConfig {
    // The admin API: staging for now. Override with -Dtinride.admin.baseUrl (or ADMIN_BASE_URL), e.g.
    // http://localhost:8080 for a local backend, or https://api.tinride.com for production
    val baseUrl: String = (System.getProperty("tinride.admin.baseUrl")
        ?: System.getenv("ADMIN_BASE_URL")
        ?: "https://staging.tinride.com").trimEnd('/')

    // Admin sessions end on the server after this long
    const val SESSION_HOURS = 8L

    private val prefs = Preferences.userRoot().node("com/tinride/admin")

    // Sent as deviceID when logging in; stable per computer. Not a secret.
    val deviceId: String by lazy {
        prefs.get("deviceId", null) ?: ("admin-desktop-" + UUID.randomUUID()).also { prefs.put("deviceId", it) }
    }

    // The last phone number used, to prefill the login screen
    var lastPhoneNumber: String
        get() = prefs.get("lastPhoneNumber", "")
        set(value) = prefs.put("lastPhoneNumber", value)
}
