package com.tinride.core.auth

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Where the tokens live (CurrentUser: the encrypted vault). */
interface TokenStore {
    fun accessToken(): String
    fun refreshToken(): String
    fun saveAccessToken(token: String)
}

/** What a refresh came to. */
sealed interface RefreshResult {
    data class Renewed(val accessToken: String) : RefreshResult

    /** The server said no (expired after 30 days, another phone logged in, suspended): log out. */
    data object Refused : RefreshResult

    /** Couldn't ask (offline, timeout, server error): keep the tokens, the request fails as it would anyway. */
    data class Failed(val cause: Throwable) : RefreshResult
}

/**
 * The access token for each request, refreshed quietly so the person never sees a token error:
 *  - before a request, when the access token expires within [refreshBeforeSeconds] (read from its own `exp`);
 *  - after a 401, once, then the request is retried with the new token (TokenAuth);
 *  - one refresh at a time: requests that need one wait for it and use its result, so ten requests at once with an
 *    expired token make a single refresh call.
 * A refused refresh calls [onRefused] once (the app logs out to Login); a failed one throws its cause, so the request
 * fails like any offline request and the person stays logged in.
 */
class TokenManager(
    private val store: TokenStore,
    private val refresh: suspend (refreshToken: String) -> RefreshResult,
    private val onRefused: () -> Unit,
    private val nowSeconds: () -> Long,
    private val refreshBeforeSeconds: Long = 60,
) {
    private val mutex = Mutex()

    /** The token to send, refreshed first if it's about to expire; null when not logged in. */
    suspend fun tokenForRequest(): String? {
        val token = store.accessToken().ifEmpty { return null }
        if (!expiresSoon(token)) return token
        return refreshReplacing(token)
    }

    /** After a 401 with [rejected]: the new token to retry with, or null (logged out). */
    suspend fun tokenAfterRejection(rejected: String): String? = refreshReplacing(rejected)

    /** Refreshes unless another request already replaced [old] while this one waited for the lock. */
    private suspend fun refreshReplacing(old: String): String? = mutex.withLock {
        val current = store.accessToken()
        if (current.isEmpty()) return null
        if (current != old && !expiresSoon(current)) return current
        val refreshToken = store.refreshToken().ifEmpty {
            onRefused()
            return null
        }
        when (val result = refresh(refreshToken)) {
            is RefreshResult.Renewed -> {
                store.saveAccessToken(result.accessToken)
                result.accessToken
            }
            RefreshResult.Refused -> {
                onRefused()
                null
            }
            is RefreshResult.Failed -> throw result.cause
        }
    }

    private fun expiresSoon(token: String): Boolean {
        val exp = expiry(token) ?: return false
        return exp - nowSeconds() <= refreshBeforeSeconds
    }

    companion object {
        private val EXP = Regex("\"exp\"\\s*:\\s*(\\d+)")

        /** A JWT's `exp` (epoch seconds), or null when it can't be read (then only a 401 triggers a refresh). */
        @OptIn(ExperimentalEncodingApi::class)
        fun expiry(jwt: String): Long? = try {
            val payload = jwt.split('.').getOrNull(1) ?: return null
            val json = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT_OPTIONAL).decode(payload).decodeToString()
            EXP.find(json)?.groupValues?.get(1)?.toLongOrNull()
        } catch (e: IllegalArgumentException) {
            null
        }
    }
}
