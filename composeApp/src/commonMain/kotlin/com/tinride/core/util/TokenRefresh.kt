package com.tinride.core.util

import com.tinride.core.auth.RefreshResult
import com.tinride.shared.core.util.netWorkResponse
import com.tinride.shared.data.local.model.LoginResponse
import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.HttpStatusCode

/**
 * POST /auth/refresh with the refresh token (on the no-token client). A 4xx means the server won't renew it: 30 days
 * since login, another phone logged in (x-session-replaced, seen by NetworkInterceptor), logged out or suspended.
 * Timeouts, rate limits, 5xx and no connection are Failed: the person stays logged in. A 426 is the Update required
 * screen's business, not the session's.
 */
suspend fun HttpClient.refreshAccessToken(refreshToken: String): RefreshResult = try {
    val response = post("/auth/refresh") { setBody(mapOf("token" to refreshToken)) }
    val status = response.status
    when {
        status.value in 200..299 -> response.netWorkResponse<LoginResponse>().data?.token
            ?.let { RefreshResult.Renewed(it) } ?: RefreshResult.Failed(IllegalStateException("No token in the refresh reply"))
        status.value in 400..499 && status != HttpStatusCode.RequestTimeout && status != HttpStatusCode.TooManyRequests &&
            status != HttpStatusCode.UpgradeRequired -> RefreshResult.Refused
        else -> RefreshResult.Failed(IllegalStateException("Refresh failed: $status"))
    }
} catch (e: kotlinx.coroutines.CancellationException) {
    throw e
} catch (e: Exception) {
    RefreshResult.Failed(e)
}
