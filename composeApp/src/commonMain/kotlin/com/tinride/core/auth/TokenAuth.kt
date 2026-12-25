package com.tinride.core.auth

import io.ktor.client.plugins.api.Send
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode

class TokenAuthConfig {
    lateinit var manager: TokenManager
}

/**
 * Puts the access token on every request (refreshed first when about to expire) and, on a 401, refreshes once and
 * sends the same request again: the screen only ever sees the retried result. Replaces Ktor's bearer plugin, which
 * only refreshed after a 401 and cached tokens across logins.
 */
val TokenAuth = createClientPlugin("TokenAuth", ::TokenAuthConfig) {
    val manager = pluginConfig.manager
    on(Send) { request ->
        val token = manager.tokenForRequest()
        request.headers.remove(HttpHeaders.Authorization)
        token?.let { request.headers.append(HttpHeaders.Authorization, "Bearer $it") }
        val call = proceed(request)
        if (call.response.status != HttpStatusCode.Unauthorized || token == null) return@on call
        val fresh = manager.tokenAfterRejection(token) ?: return@on call
        request.headers.remove(HttpHeaders.Authorization)
        request.headers.append(HttpHeaders.Authorization, "Bearer $fresh")
        proceed(request)
    }
}
