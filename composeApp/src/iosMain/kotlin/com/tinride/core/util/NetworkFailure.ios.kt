package com.tinride.core.util

import io.ktor.client.engine.darwin.DarwinHttpRequestException
import platform.Foundation.NSURLErrorDomain

internal actual fun platformNetworkFailure(e: Throwable): NetworkFailure? {
    val error = (e as? DarwinHttpRequestException)?.origin ?: return null
    if (error.domain != NSURLErrorDomain) return null
    return when (error.code) {
        // NSURLErrorTimedOut
        -1001L -> NetworkFailure.TIMEOUT
        // NotConnectedToInternet, CannotFindHost, CannotConnectToHost, NetworkConnectionLost,
        // DNSLookupFailed, InternationalRoamingOff, DataNotAllowed
        -1009L, -1003L, -1004L, -1005L, -1006L, -1018L, -1020L -> NetworkFailure.OFFLINE
        // SecureConnectionFailed and the server certificate errors (-1201 to -1206)
        in -1206L..-1200L -> NetworkFailure.INSECURE
        else -> null
    }
}
