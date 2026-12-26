package com.tinride.core.util

object Constance {
    const val APP_NAME = "Tinride"
    const val PACKAGE_NAME = "com.tinride"

    /** Tin HQ's WhatsApp: complaints and questions go here until there's a support service (wa.me format, no +). */
    const val supportWhatsApp = "2348167717499"

    /** Debug builds use staging: the dev profile, where 123456 logs anyone in and no codes are sent. */
    private const val DEBUG_BASE_URL = "https://staging.tinride.com"

    // Debug builds use staging (above), release builds production
    val BASE_URL = if (isDebugBuild) DEBUG_BASE_URL else "https://api.tinride.com"
}
