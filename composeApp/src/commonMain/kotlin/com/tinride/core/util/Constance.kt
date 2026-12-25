package com.tinride.core.util

object Constance {
    const val APP_NAME = "Tinride"
    const val PACKAGE_NAME = "com.tinride"

    /** Tin HQ's WhatsApp: complaints and questions go here until there's a support service (wa.me format, no +). */
    const val supportWhatsApp = "2348167717499"

    /**
     * For now, debug builds talk to the backend on the developer's Mac over the local network (docker compose up in
     * tinride-backend), so phones on the same Wi-Fi can test. Plain http is allowed only to this address and only in
     * debug builds (androidDebug network_security_config, iOS Info.plist). Change back to
     * "https://api-staging.tinride.com" once staging runs the backend.
     */
    private const val DEBUG_BASE_URL = "http://192.168.1.44:8080"

    // Debug builds use the local backend (above), release builds production
    val BASE_URL = if (isDebugBuild) DEBUG_BASE_URL else "https://api.tinride.com"
}
