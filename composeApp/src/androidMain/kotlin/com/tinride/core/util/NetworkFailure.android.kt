package com.tinride.core.util

import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

internal actual fun platformNetworkFailure(e: Throwable): NetworkFailure? = when (e) {
    // SSLHandshakeException, and SSLPeerUnverifiedException for an untrusted certificate
    is SSLException -> NetworkFailure.INSECURE
    // DNS failure: almost always no working connection
    is UnknownHostException,
    is ConnectException,
    is NoRouteToHostException -> NetworkFailure.OFFLINE
    // java.net.SocketTimeoutException and OkHttp's call timeout
    is InterruptedIOException -> NetworkFailure.TIMEOUT
    else -> null
}
