package com.tinride.core.util

object Constance {
    const val APP_NAME = "Tinride"
    const val PACKAGE_NAME = "com.tinride"

    // Debug builds use the staging server, release builds production
    val BASE_URL = if (isDebugBuild) "https://api-staging.tinride.com" else "https://api.tinride.com"
}
