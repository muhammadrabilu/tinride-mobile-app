package com.tinride.ui.screens.component

import platform.UIKit.UIView

/**
 * The Google map on iOS is made in Swift (iosApp/iosApp/GoogleMapBridge.swift), because the Google Maps SDK is a Swift
 * package Kotlin can't call. Swift implements these and registers a factory at launch, when it has a key.
 */
interface NativeMap {
    fun view(): UIView

    /** What to show: pins, route, my location, colours and style, as JSON (see [encodeForSwift]). */
    fun show(json: String)
}

interface NativeMapFactory {
    fun create(): NativeMap
}

/** Set from Swift in the AppDelegate: `IosMaps.shared.factory = GoogleMapFactory()`. */
object IosMaps {
    var factory: NativeMapFactory? = null
}
