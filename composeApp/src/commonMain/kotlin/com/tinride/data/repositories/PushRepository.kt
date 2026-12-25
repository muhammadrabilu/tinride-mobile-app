package com.tinride.data.repositories

import kotlinx.serialization.Serializable
import com.tinride.core.di.HttpClientAuth
import com.tinride.core.util.appPlatform
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import org.koin.core.annotation.Single

/**
 * This phone's push token on the backend (docs/api/notifications.md): POST /devices after login and whenever the token
 * or the Profile "Ride notifications" switch changes; DELETE /devices/{token} at logout. Quiet on failure: the next app
 * start sends it again.
 */
@Single
class PushRepository(@HttpClientAuth private val httpClient: HttpClient) {

    suspend fun register(token: String, rideUpdates: Boolean) {
        try {
            httpClient.post("/devices") { setBody(Device(token, appPlatform, rideUpdates)) }
        } catch (e: Exception) {
            println("PushRepository: token not registered: ${e.message}")
        }
    }

    @Serializable
    private data class Device(val token: String, val platform: String, val rideUpdates: Boolean)

    suspend fun unregister(token: String) {
        try {
            httpClient.delete("/devices/$token")
        } catch (e: Exception) {
            println("PushRepository: token not removed: ${e.message}")
        }
    }
}
