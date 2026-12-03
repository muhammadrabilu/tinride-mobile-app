package com.tinride.data.repositories

import com.tinride.core.di.HttpClientNoAuth
import com.tinride.core.util.AppVersionInfo
import com.tinride.core.util.ForceUpdate
import com.tinride.core.util.AppVault
import com.tinride.core.util.SharedScope.appScope
import com.tinride.core.util.appBuildNumber
import com.tinride.core.util.appPlatform
import com.tinride.shared.core.util.netWorkResponse
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.isSuccess
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.serialization.json.Json
import org.koin.core.annotation.Single

/**
 * Force update: the oldest and newest builds the server supports for this platform, checked on
 * launch and on resume without a token. API contract: docs/force-update-frontend.md.
 */
@Single
class AppVersionRepository(
    @HttpClientNoAuth private val httpClient: HttpClient,
    private val appVault: AppVault,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val checking = Mutex()

    init {
        // Saved values first, so an outdated build is blocked straight away, even offline
        appVault.vault().string(VERSION_INFO)?.let { saved ->
            try {
                ForceUpdate.update(json.decodeFromString<AppVersionInfo>(saved))
            } catch (e: Exception) {
                println("AppVersion: unreadable saved values: ${e.message}")
            }
        }
        // Keep whatever arrives, from check() or from a 426 on any request
        appScope.launch {
            ForceUpdate.info.filterNotNull().collect {
                appVault.vault().set(VERSION_INFO, json.encodeToString(it))
            }
        }
    }

    suspend fun check() {
        if (!checking.tryLock()) return
        try {
            val response = httpClient.get("/app/version") {
                parameter("platform", appPlatform)
                parameter("build", appBuildNumber)
            }
            // A failed check keeps the saved values: it never blocks by itself
            if (response.status.isSuccess()) {
                response.netWorkResponse<AppVersionInfo>().data?.let(ForceUpdate::update)
            } else {
                println("AppVersion: check failed: ${response.status}")
            }
        } catch (e: Exception) {
            println("AppVersion: check failed: ${e.message}")
        } finally {
            checking.unlock()
        }
    }

    private companion object {
        const val VERSION_INFO = "app_version_info"
    }
}
