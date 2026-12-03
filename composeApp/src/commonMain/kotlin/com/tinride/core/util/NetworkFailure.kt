package com.tinride.core.util

import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException

/** Thrown by [NetworkInterceptor] when the phone reports no network, before anything is sent. */
class NoConnectionException : IllegalStateException("No internet connection")

/** Why a request got no answer from the server, so the user can be told something useful. */
enum class NetworkFailure {
    /** No network, or the server's address couldn't be reached. */
    OFFLINE,

    /** The network is there but too slow. */
    TIMEOUT,

    /**
     * The HTTPS handshake failed: the phone doesn't trust the certificate (old Android), its date
     * and time are wrong, or something on the network (e.g. a Wi-Fi login page) intercepts it.
     */
    INSECURE,

    /** Anything else, e.g. a response that couldn't be read. */
    OTHER,
}

/** Platform exceptions (OkHttp / NSURLSession) this can recognise; null if it isn't one of them. */
internal expect fun platformNetworkFailure(e: Throwable): NetworkFailure?

/** Classifies this exception, looking through its causes since Ktor wraps engine errors. */
fun Throwable.networkFailure(): NetworkFailure {
    var current: Throwable? = this
    var depth = 0
    while (current != null && depth < 10) {
        when (current) {
            is NoConnectionException -> return NetworkFailure.OFFLINE
            is HttpRequestTimeoutException,
            is ConnectTimeoutException,
            is SocketTimeoutException -> return NetworkFailure.TIMEOUT
        }
        platformNetworkFailure(current)?.let { return it }
        current = current.cause
        depth++
    }
    return NetworkFailure.OTHER
}

/** The message for a code request ([action], e.g. "send the code") that failed with [e]. */
fun networkErrorMessage(e: Throwable, action: String = "send the code"): String {
    val failure = e.networkFailure()
    println("Network request failed ($failure): ${e::class.simpleName}: ${e.message}")
    return when (failure) {
        NetworkFailure.OFFLINE ->
            "Couldn't $action. You're not connected to the internet. Check your data or Wi-Fi and try again."
        NetworkFailure.TIMEOUT ->
            "Couldn't $action. The network is too slow right now. Try again, or switch to Wi-Fi."
        NetworkFailure.INSECURE ->
            "Couldn't $action. A secure connection couldn't be made. Make sure your phone's date and time are set automatically, then try again."
        NetworkFailure.OTHER ->
            "Couldn't $action. Something went wrong. Please try again."
    }
}
