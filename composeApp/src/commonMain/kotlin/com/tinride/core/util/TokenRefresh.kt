package com.tinride.core.util

import com.tinride.shared.core.util.netWorkResponse
import com.tinride.data.local.model.CurrentUser
import com.tinride.shared.data.local.model.LoginResponse
import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess

/**
 * POST /auth/refresh with the stored refresh token, saving the new access token.
 *
 * The request must not carry the expired access token: the backend's auth filter runs on
 * /auth/refresh too and rejects it before the refresh happens. Inside Ktor's bearer
 * refreshTokens block, pass `{ markAsRefreshTokenRequest() }` so the plugin doesn't add it.
 *
 * Returns null when there is no refresh token, or the server refuses (e.g. the session ended).
 */
suspend fun HttpClient.refreshSession(
    currentUser: CurrentUser,
    configure: HttpRequestBuilder.() -> Unit = {}
): LoginResponse? {
    val refreshToken = currentUser.getRefreshToken().ifEmpty { return null }
    val response = post("/auth/refresh") {
        configure()
        contentType(ContentType.Application.Json)
        setBody(mapOf("token" to refreshToken))
    }
    if (!response.status.isSuccess()) {
        println("refreshSession: refresh failed: ${response.status}")
        // A refused refresh token (400 "Invalid token" when suspended, 401/403 otherwise) won't work
        // again: sign out. Server errors, timeouts and rate limits are left to retry. A 426 isn't
        // about the session: the Update required screen shows instead (NetworkInterceptor).
        if (response.status.value in 400..499 &&
            response.status != HttpStatusCode.RequestTimeout && response.status != HttpStatusCode.TooManyRequests &&
            response.status != HttpStatusCode.UpgradeRequired
        ) SessionEnd.signal()
        return null
    }
    val data = response.netWorkResponse<LoginResponse>().data
    val accessToken = data?.token ?: return null
    // Refresh tokens don't rotate, but keep a new one if the server sends it
    currentUser.saveToken(accessToken, data.refreshToken)
    return data
}
