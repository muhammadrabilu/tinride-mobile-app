package com.tinride.core.util

import platform.Foundation.NSBundle
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.Platform

actual val appPlatform: String = "ios"

actual val appBuildNumber: Int =
    (NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleVersion") as? String)?.toIntOrNull() ?: 0

actual val appVersionName: String =
    NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: ""

// No App Store id yet: search for the app instead. Becomes "https://apps.apple.com/app/id<APP_ID>"
actual val storeFallbackUrl: String = "https://apps.apple.com/search?term=Tinride"

// The Kotlin framework is built as debug for Xcode's Debug configuration
@OptIn(ExperimentalNativeApi::class)
actual val isDebugBuild: Boolean = Platform.isDebugBinary
