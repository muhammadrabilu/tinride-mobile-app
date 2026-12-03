package com.tinride.core.util

import com.tinride.shared.core.util.NetworkResponse
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The `data` of GET /app/version and of a 426 answer. Contract: docs/force-update-frontend.md. */
@Serializable
data class AppVersionInfo(
    val platform: String? = null,
    val minBuild: Int = 0,
    val latestBuild: Int = 0,
    val storeUrl: String? = null,
    val message: String? = null,
) {
    val updateRequired get() = appBuildNumber < minBuild

    // Empty for iOS until the App Store id is set on the server
    val updateUrl get() = storeUrl?.takeIf { it.isNotBlank() } ?: storeFallbackUrl
}

/**
 * The builds the server supports, from GET /app/version or a 426 on any request. App shows the
 * blocking Update required screen while [AppVersionInfo.updateRequired]; AppVersionRepository saves
 * every value so the block holds offline.
 */
object ForceUpdate {
    private val _info = MutableStateFlow<AppVersionInfo?>(null)
    val info: StateFlow<AppVersionInfo?> = _info.asStateFlow()

    val isRequired get() = _info.value?.updateRequired == true

    fun update(info: AppVersionInfo) {
        _info.value = info
    }

    /** The server answered 426: this build is too old, even if the body can't be read. */
    suspend fun upgradeRequired(response: HttpResponse) {
        val sent = try {
            json.decodeFromString<NetworkResponse<AppVersionInfo>>(response.bodyAsText()).data
        } catch (e: Exception) {
            println("ForceUpdate: unreadable 426 body: ${e.message}")
            null
        }
        val known = sent ?: _info.value ?: AppVersionInfo()
        _info.value = known.copy(minBuild = maxOf(known.minBuild, appBuildNumber + 1))
    }

    private val json = Json { ignoreUnknownKeys = true }
}
