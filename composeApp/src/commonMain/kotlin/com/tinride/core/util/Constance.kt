package com.tinride.core.util

object Constance {
    const val APP_NAME = "Tinride"
    const val PACKAGE_NAME = "com.tinride"

    // Debug builds use the staging server, release builds production
    val BASE_URL = if (isDebugBuild) "https://api-staging.tinride.com" else "https://api.tinride.com"

    /**
     * Preview mode (debug builds only): there is no backend to log in against yet, so any code signs you in as the
     * role picked on Login, a server sign-out is ignored, and a "Screens" button opens any screen or switches role.
     * Set [OFFLINE_PREVIEW] to false once staging is up, to test the real login.
     */
    private const val OFFLINE_PREVIEW = true
    val PREVIEW_MODE = isDebugBuild && OFFLINE_PREVIEW
}
