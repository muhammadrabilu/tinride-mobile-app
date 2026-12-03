package com.tinride.data.repositories

import com.tinride.core.di.HttpClientAuth
import com.tinride.core.util.networkErrorMessage
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.core.util.errorMessageOr
import com.tinride.shared.core.util.netWorkResponse
import com.tinride.shared.data.local.model.ParkAccount
import com.tinride.shared.data.local.model.ParkDashboard
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.isSuccess
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.koin.core.annotation.Single

/**
 * Motor-park screens (designs 12 Park dashboard, 16 Park account).
 *
 * API (docs/api/park.md): GET /park/dashboard, POST /park/accepting, GET /park/account.
 */
@Single
class ParkRepository(@HttpClientAuth private val httpClient: HttpClient) {

    private val _dashboard = MutableStateFlow<ParkDashboard?>(null)
    /** Null until loaded; the screen shows "—" and empty sections until then. */
    val dashboard: StateFlow<ParkDashboard?> = _dashboard.asStateFlow()

    private val _account = MutableStateFlow<ParkAccount?>(null)
    val account: StateFlow<ParkAccount?> = _account.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    suspend fun loadDashboard() {
        try {
            val response = httpClient.get("/park/dashboard")
            if (response.status.isSuccess()) _dashboard.value = response.netWorkResponse<ParkDashboard>().data
        } catch (e: Exception) {
            println("ParkRepository: dashboard failed: ${e.message}")
        }
    }

    suspend fun loadAccount() {
        try {
            val response = httpClient.get("/park/account")
            if (response.status.isSuccess()) _account.value = response.netWorkResponse<ParkAccount>().data
        } catch (e: Exception) {
            println("ParkRepository: account failed: ${e.message}")
        }
    }

    /** Switches seat sales on or off; shows the change straight away and puts it back if the server refuses. */
    suspend fun setAccepting(accepting: Boolean) {
        val before = _dashboard.value
        _dashboard.update { it?.copy(acceptingBookings = accepting) ?: com.tinride.shared.data.local.model.ParkDashboard(acceptingBookings = accepting) }
        try {
            val response = httpClient.post("/park/accepting") { setBody(mapOf("accepting" to accepting)) }
            if (!response.status.isSuccess()) {
                _dashboard.value = before
                _error.value = response.errorMessageOr("Couldn't change bookings. Please try again.")
            }
        } catch (e: Exception) {
            _dashboard.value = before
            _error.value = networkErrorMessage(e, action = "change bookings")
        }
    }

    fun clearError() {
        _error.value = null
    }
}
