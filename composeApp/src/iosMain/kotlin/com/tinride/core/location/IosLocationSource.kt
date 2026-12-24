package com.tinride.core.location

import kotlin.coroutines.resume
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.Foundation.NSDate
import platform.Foundation.NSError
import platform.Foundation.timeIntervalSinceDate
import platform.darwin.NSObject

/** Core Location: the last fix if under a minute old, otherwise a fresh one, or null within 10 s. */
@OptIn(ExperimentalForeignApi::class)
class IosLocationSource : LocationSource {

    // Core Location wants its manager on the main thread
    private val manager by lazy { CLLocationManager() }
    // Kept here: the manager holds its delegate weakly
    private var delegate: OneFix? = null

    override fun allowed(): Boolean {
        val status = manager.authorizationStatus
        return status == kCLAuthorizationStatusAuthorizedWhenInUse || status == kCLAuthorizationStatusAuthorizedAlways
    }

    override suspend fun current(): GeoPoint? = withContext(Dispatchers.Main) {
        if (!allowed()) return@withContext null
        manager.location?.takeIf { NSDate().timeIntervalSinceDate(it.timestamp) < 60.0 }?.let { return@withContext it.point() }
        withTimeoutOrNull(10_000) {
            suspendCancellableCoroutine { cont ->
                val fix = OneFix { location ->
                    delegate = null
                    if (cont.isActive) cont.resume(location?.point())
                }
                delegate = fix
                manager.delegate = fix
                manager.requestLocation()
                cont.invokeOnCancellation { delegate = null }
            }
        }
    }

    private class OneFix(val done: (CLLocation?) -> Unit) : NSObject(), CLLocationManagerDelegateProtocol {
        override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) {
            done(didUpdateLocations.lastOrNull() as? CLLocation)
        }

        override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) {
            done(null)
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun CLLocation.point(): GeoPoint = coordinate.useContents { GeoPoint(latitude, longitude) }
