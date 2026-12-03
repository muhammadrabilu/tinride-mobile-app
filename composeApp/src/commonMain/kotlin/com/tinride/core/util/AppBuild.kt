package com.tinride.core.util

/** "android" or "ios", as the backend expects in X-Platform and GET /app/version. */
expect val appPlatform: String

/** This build's number: Android versionCode, iOS CFBundleVersion (CURRENT_PROJECT_VERSION). */
expect val appBuildNumber: Int

/** This build's version name, e.g. "1.0.3": Android versionName, iOS CFBundleShortVersionString. */
expect val appVersionName: String

/** Where Update goes when the server sends no store link. */
expect val storeFallbackUrl: String

/** True for debug builds (Android debug, Xcode Debug), which talk to the staging server (backend docs/staging.md). */
expect val isDebugBuild: Boolean
