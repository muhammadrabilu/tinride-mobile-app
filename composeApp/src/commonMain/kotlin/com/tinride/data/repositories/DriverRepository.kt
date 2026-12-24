package com.tinride.data.repositories

import com.tinride.core.location.LocationSource
import com.tinride.core.di.HttpClientAuth
import com.tinride.core.util.networkErrorMessage
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.core.util.errorMessageOr
import com.tinride.shared.core.util.netWorkResponse
import com.tinride.shared.data.local.model.DriverSummary
import com.tinride.shared.data.local.model.RideRequest
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.isSuccess
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.core.annotation.Single

/**
 * Driver home (design 35): today's numbers and availability, and the ride request offered right now.
 *
 * API (docs/api/driver.md): GET /driver/summary, POST /driver/availability, GET /driver/requests/next,
 * POST /driver/requests/{id}/accept, POST /driver/requests/{id}/skip.
 */
/** The message after accepting a request; Driver Home opens the trip when it sees it. */
const val ACCEPTED = "Ride accepted. Head to the pickup."

@Single
class DriverRepository(
    @HttpClientAuth private val httpClient: HttpClient,
    private val location: LocationSource,
) {

    private val _summary = MutableStateFlow<DriverSummary?>(null)
    /** Null until loaded; the screen shows "—" for anything missing. */
    val summary: StateFlow<DriverSummary?> = _summary.asStateFlow()

    private val _request = MutableStateFlow<RideRequest?>(null)
    val request: StateFlow<RideRequest?> = _request.asStateFlow()

    private val _action = MutableStateFlow<UIResponse<String>>(UIResponse.Loading(false))
    /** Result of going online/offline, accepting or skipping; Success carries a message for a toast. */
    val action: StateFlow<UIResponse<String>> = _action.asStateFlow()

    suspend fun loadSummary() {
        try {
            val response = httpClient.get("/driver/summary")
            if (response.status.isSuccess()) _summary.value = response.netWorkResponse<DriverSummary>().data
        } catch (e: Exception) {
            println("DriverRepository: summary failed: ${e.message}")
        }
    }

    /**
     * Sends the driver's position (POST /driver/location) while online, for the passenger's map and nearest-driver
     * dispatch. Quiet on failure: the next one, a few seconds later, will do.
     */
    suspend fun reportLocation() {
        val point = location.current() ?: return
        try {
            httpClient.post("/driver/location") { setBody(mapOf("lat" to point.lat, "lng" to point.lng)) }
        } catch (e: Exception) {
            println("DriverRepository: location not sent: ${e.message}")
        }
    }

    suspend fun setOnline(online: Boolean) {
        _action.value = UIResponse.Loading(true)
        _action.value = try {
            val response = httpClient.post("/driver/availability") { setBody(mapOf("online" to online)) }
            if (response.status.isSuccess()) {
                response.netWorkResponse<DriverSummary>().data?.let { _summary.value = it }
                if (!online) _request.value = null
                UIResponse.Success(if (online) "You're online." else "You're offline.")
            } else {
                UIResponse.Error(response.errorMessageOr("Couldn't change your status. Please try again."))
            }
        } catch (e: Exception) {
            UIResponse.Error(networkErrorMessage(e, action = "change your status"))
        }
    }

    /** Polled while the driver is online (no realtime yet); null data means no request right now. */
    suspend fun loadNextRequest() {
        try {
            val response = httpClient.get("/driver/requests/next")
            if (response.status.isSuccess()) _request.value = response.netWorkResponse<RideRequest>().data
        } catch (e: Exception) {
            println("DriverRepository: request poll failed: ${e.message}")
        }
    }

    suspend fun accept(requestId: String) = answer(requestId, "accept", ACCEPTED)

    suspend fun skip(requestId: String) = answer(requestId, "skip", "Request skipped.")

    private suspend fun answer(requestId: String, verb: String, done: String) {
        _action.value = UIResponse.Loading(true)
        _action.value = try {
            val response = httpClient.post("/driver/requests/$requestId/$verb")
            if (response.status.isSuccess()) {
                _request.value = null
                UIResponse.Success(done)
            } else {
                UIResponse.Error(response.errorMessageOr("Couldn't answer the request. Please try again."))
            }
        } catch (e: Exception) {
            UIResponse.Error(networkErrorMessage(e, action = "answer the request"))
        }
    }

    fun resetAction() {
        _action.value = UIResponse.Loading(false)
    }
}
