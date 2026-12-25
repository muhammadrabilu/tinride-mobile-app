package com.tinride.core.di

import androidx.room.RoomDatabase
import com.tinride.core.util.Constance.BASE_URL
import com.tinride.core.util.HttpClientEngineFactory
import com.tinride.core.util.NetworkInterceptor
import com.tinride.core.util.NetworkMonitor
import com.tinride.core.util.isDebugBuild
import com.tinride.core.auth.TokenAuth
import com.tinride.core.auth.TokenManager
import com.tinride.core.util.SessionEnd
import com.tinride.core.util.refreshAccessToken
import com.tinride.data.local.db.AppDatabase
import com.tinride.data.local.db.buildAppDatabase
import com.tinride.data.local.model.CurrentUser
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.accept
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Module
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single

/**
 * Everything Koin provides. Classes annotated @Single / @Factory / @KoinViewModel anywhere under com.tinride are
 * found by @ComponentScan; platform pieces (secure storage, the database file) come from [NativeModule].
 *
 * Three HTTP clients, picked with a qualifier in a constructor:
 *  - @HttpClientAuth: our API with the user's bearer token, refreshed on a 401 (most repositories)
 *  - @HttpClientNoAuth: our API without a token (login, sending the code, version check)
 *  - @HttpClientPlain: anything that isn't our API (file storage links)
 */
@Module(includes = [NativeModule::class])
@ComponentScan("com.tinride")
class AppModule {

    @Single
    @HttpClientAuth
    fun httpClientAuth(engine: HttpClientEngine, tokens: TokenManager): HttpClient =
        HttpClient(engine) {
            installDefaults()
            install(TokenAuth) { manager = tokens }
        }

    /**
     * The access token for each request, refreshed quietly (TokenManager). The refresh goes on the no-token client,
     * so it never carries an expired token; NetworkInterceptor there sees "logged in on another phone".
     */
    @Single
    fun tokenManager(currentUser: CurrentUser, @HttpClientNoAuth plain: HttpClient): TokenManager = TokenManager(
        store = currentUser,
        refresh = { refreshToken -> plain.refreshAccessToken(refreshToken) },
        // The App signs out and shows Login (with "on another phone" when the server said so)
        onRefused = { SessionEnd.signal() },
        nowSeconds = { kotlin.time.Clock.System.now().epochSeconds },
    )

    @Single
    @HttpClientNoAuth
    fun httpClientNoAuth(engine: HttpClientEngine): HttpClient =
        HttpClient(engine) { installDefaults() }

    @Single
    @HttpClientPlain
    fun httpClientPlain(engine: HttpClientEngine): HttpClient =
        HttpClient(engine) {
            installTimeouts()
            install(ContentNegotiation) { json(lenientJson) }
            install(NetworkInterceptor(NetworkMonitor()).customHeaderPlugin)
        }

    @Single
    fun httpClientEngine(): HttpClientEngine = HttpClientEngineFactory().getHttpClientEngine()

    @Single
    fun provideAppDatabase(builder: RoomDatabase.Builder<AppDatabase>): AppDatabase = builder.buildAppDatabase()
}

@Named
annotation class HttpClientAuth

@Named
annotation class HttpClientNoAuth

@Named
annotation class HttpClientPlain

// The server may add fields the app doesn't know yet; never fail on them
private val lenientJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
    explicitNulls = false
}

/** Our API: base URL, JSON both ways, timeouts, the platform/build headers and (debug only) logging. */
private fun HttpClientConfig<*>.installDefaults() {
    installTimeouts()
    defaultRequest {
        url(BASE_URL)
        contentType(ContentType.Application.Json)
        accept(ContentType.Application.Json)
    }
    install(ContentNegotiation) { json(lenientJson) }
    install(NetworkInterceptor(NetworkMonitor()).customHeaderPlugin)
    if (isDebugBuild) {
        install(Logging) {
            logger = object : Logger {
                override fun log(message: String) = println(message)
            }
            level = LogLevel.ALL
        }
    }
}

/**
 * Fails slow requests instead of hanging (e.g. on 2G): 15 s to connect, 30 s without any data. No limit on the
 * whole request, so big uploads and downloads still finish on slow networks. Timeouts show as "The network is too
 * slow" (NetworkFailure.kt).
 */
private fun HttpClientConfig<*>.installTimeouts() {
    install(HttpTimeout) {
        connectTimeoutMillis = 15_000
        socketTimeoutMillis = 30_000
    }
}
