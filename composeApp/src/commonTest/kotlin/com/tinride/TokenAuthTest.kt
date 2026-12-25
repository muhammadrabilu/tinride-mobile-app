package com.tinride

import com.tinride.core.auth.RefreshResult
import com.tinride.core.auth.TokenAuth
import com.tinride.core.auth.TokenManager
import com.tinride.core.auth.TokenStore
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest

/** The quiet refresh: the person never sees a token error, and only one refresh runs at a time. */
class TokenAuthTest {

    private val now = 1_000_000L

    @OptIn(ExperimentalEncodingApi::class)
    private fun jwt(exp: Long, name: String) =
        "h." + Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT).encode("""{"sub":"$name","exp":$exp}""".encodeToByteArray()) + ".s"

    private class Store(var access: String, var refresh: String = "refresh") : TokenStore {
        override fun accessToken() = access
        override fun refreshToken() = refresh
        override fun saveAccessToken(token: String) {
            access = token
        }
    }

    private inner class Setup(access: String, private val refreshWith: suspend () -> RefreshResult) {
        val store = Store(access)
        var refreshes = 0
        var loggedOut = 0
        val seen = mutableListOf<String?>()
        val manager = TokenManager(
            store,
            refresh = { refreshes++; refreshWith() },
            onRefused = { loggedOut++ },
            nowSeconds = { now },
        )

        /** The server: accepts only [valid] tokens, 401 for the rest. */
        fun client(valid: (String?) -> Boolean) = HttpClient(MockEngine { request ->
            val token = request.headers[HttpHeaders.Authorization]?.removePrefix("Bearer ")
            seen += token
            if (valid(token)) respond("ok") else respond("expired", HttpStatusCode.Unauthorized)
        }) { install(TokenAuth) { manager = this@Setup.manager } }
    }

    private val fresh = jwt(now + 900, "fresh")

    @Test
    fun aTokenAboutToExpireIsRefreshedBeforeTheRequest() = runTest {
        val s = Setup(jwt(now + 30, "old")) { RefreshResult.Renewed(fresh) }
        val reply = s.client { it == fresh }.get("/users/me")
        assertEquals("ok", reply.bodyAsText())
        assertEquals(listOf<String?>(fresh), s.seen, "never sent the old token, so no 401")
        assertEquals(fresh, s.store.access)
    }

    @Test
    fun aRejectedTokenIsRefreshedAndTheRequestRetried() = runTest {
        // Looks valid for 10 more minutes, but the server says no (e.g. the server's clock is ahead)
        val s = Setup(jwt(now + 600, "old")) { RefreshResult.Renewed(fresh) }
        val reply = s.client { it == fresh }.get("/rides")
        assertEquals(HttpStatusCode.OK, reply.status)
        assertEquals(1, s.refreshes)
        assertEquals(2, s.seen.size)
    }

    @Test
    fun tenRequestsAtOnceMakeOneRefresh() = runTest {
        val s = Setup(jwt(now - 5, "expired")) {
            delay(100)
            RefreshResult.Renewed(fresh)
        }
        val client = s.client { it == fresh }
        val replies = (1..10).map { async { client.get("/rides/$it").bodyAsText() } }.awaitAll()
        assertEquals(List(10) { "ok" }, replies)
        assertEquals(1, s.refreshes)
        assertEquals(0, s.loggedOut)
    }

    @Test
    fun tenRejectedAtOnceAlsoMakeOneRefresh() = runTest {
        val s = Setup(jwt(now + 600, "revoked")) {
            delay(100)
            RefreshResult.Renewed(fresh)
        }
        val client = s.client { it == fresh }
        val replies = (1..10).map { async { client.get("/rides/$it").status } }.awaitAll()
        assertEquals(List(10) { HttpStatusCode.OK }, replies)
        assertEquals(1, s.refreshes)
    }

    @Test
    fun noConnectionDuringRefreshKeepsThePersonLoggedIn() = runTest {
        val old = jwt(now - 5, "expired")
        val s = Setup(old) { RefreshResult.Failed(IllegalStateException("offline")) }
        assertFailsWith<IllegalStateException> { s.client { it == fresh }.get("/rides") }
        assertEquals(0, s.loggedOut)
        assertEquals(old, s.store.access, "tokens kept for the next try")
    }

    @Test
    fun aRefusedRefreshLogsOutOnceAndTheRequestGetsTheServersReply() = runTest {
        val s = Setup(jwt(now + 600, "old")) { RefreshResult.Refused }
        val reply = s.client { it == fresh }.get("/rides")
        assertEquals(HttpStatusCode.Unauthorized, reply.status)
        assertEquals(1, s.loggedOut)
    }

    @Test
    fun noTokenNoHeaderAndNoRefresh() = runTest {
        val s = Setup("") { RefreshResult.Renewed(fresh) }
        s.client { it == null }.get("/auth/login")
        assertEquals(listOf<String?>(null), s.seen)
        assertEquals(0, s.refreshes)
    }

    @Test
    fun readsTheExpiryFromTheToken() {
        assertEquals(now + 900, TokenManager.expiry(fresh))
        assertNull(TokenManager.expiry("not-a-jwt"))
    }
}
