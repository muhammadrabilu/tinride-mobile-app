package com.tinride.core.util

import com.tinride.BuildConfig

actual val appPlatform: String = "android"

actual val appBuildNumber: Int = BuildConfig.VERSION_CODE

actual val appVersionName: String = BuildConfig.VERSION_NAME

actual val isDebugBuild: Boolean = BuildConfig.DEBUG

actual val storeFallbackUrl: String = "https://play.google.com/store/apps/details?id=${Constance.PACKAGE_NAME}"
