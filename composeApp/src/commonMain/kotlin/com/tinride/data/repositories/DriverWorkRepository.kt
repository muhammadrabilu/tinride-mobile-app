package com.tinride.data.repositories

import com.tinride.core.util.AppToast

import com.tinride.core.di.HttpClientAuth
import com.tinride.core.util.networkErrorMessage
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.core.util.errorMessageOr
import com.tinride.shared.core.util.netWorkResponse
import com.tinride.shared.data.local.model.DriverCommission
import com.tinride.shared.data.local.model.DriverEarnings
import com.tinride.shared.data.local.model.DriverIdCard
import com.tinride.shared.data.local.model.DriverOnboarding
import com.tinride.shared.data.local.model.DriverServices
import com.tinride.shared.data.local.model.DriverTools
import com.tinride.shared.data.local.model.DriverTrip
import com.tinride.shared.data.local.model.DriverTrips
import io.ktor.client.HttpClient
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.utils.io.errors.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.core.annotation.Single

/** The driver's work screens: trips (37), earnings (39), commission (40), ID card (38), tools (33), trip (36). */
@Single
class DriverWorkRepository(@HttpClientAuth private val httpClient: HttpClient) {

    private val _trips = MutableStateFlow<Map<String, UIResponse<DriverTrips>>>(emptyMap())
    val trips: StateFlow<Map<String, UIResponse<DriverTrips>>> = _trips.asStateFlow()

    private val _earnings = MutableStateFlow<Map<String, UIResponse<DriverEarnings>>>(emptyMap())
    val earnings: StateFlow<Map<String, UIResponse<DriverEarnings>>> = _earnings.asStateFlow()

    private val _commission = MutableStateFlow<UIResponse<DriverCommission>>(UIResponse.Loading(false))
    val commission: StateFlow<UIResponse<DriverCommission>> = _commission.asStateFlow()

    private val _idCard = MutableStateFlow<UIResponse<DriverIdCard>>(UIResponse.Loading(false))
    val idCard: StateFlow<UIResponse<DriverIdCard>> = _idCard.asStateFlow()

    private val _tools = MutableStateFlow<Map<String, UIResponse<DriverTools>>>(emptyMap())
    val tools: StateFlow<Map<String, UIResponse<DriverTools>>> = _tools.asStateFlow()

    private val _trip = MutableStateFlow<UIResponse<DriverTrip?>>(UIResponse.Loading(false))
    val trip: StateFlow<UIResponse<DriverTrip?>> = _trip.asStateFlow()

    private val _onboarding = MutableStateFlow<UIResponse<DriverOnboarding>>(UIResponse.Loading(false))
    val onboarding: StateFlow<UIResponse<DriverOnboarding>> = _onboarding.asStateFlow()

    private val _busy = MutableStateFlow(false)
    /** A trip step, receipt upload or services change is being sent. */
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    /** The first page of [filter] again (on opening, pull to refresh, after a trip). */
    suspend fun loadTrips(filter: String) {
        if (_trips.value[filter] !is UIResponse.Success) _trips.value += filter to UIResponse.Loading(true)
        val result: UIResponse<DriverTrips> = call("load your trips", "Couldn't load your trips.") {
            httpClient.get("/driver/trips") { parameter("filter", filter) }
        }
        // A failed refresh keeps the list on screen; the toast says why
        val shown = _trips.value[filter]
        if (result is UIResponse.Error && shown is UIResponse.Success) AppToast.showMessage(result.error, isError = true)
        else _trips.value += filter to result
    }

    private val loadingMore = mutableSetOf<String>()

    /** The next page of [filter], added below what's shown. */
    suspend fun loadMoreTrips(filter: String) {
        val shown = (_trips.value[filter] as? UIResponse.Success)?.data ?: return
        if (!shown.hasMore || !loadingMore.add(filter)) return
        try {
            val result: UIResponse<DriverTrips> = call("load more trips", "Couldn't load more trips.") {
                httpClient.get("/driver/trips") { parameter("filter", filter); parameter("page", shown.page + 1) }
            }
            when (result) {
                is UIResponse.Success -> result.data?.let { next ->
                    _trips.value += filter to UIResponse.Success(next.copy(items = (shown.items + next.items).distinctBy { it.id }))
                }
                is UIResponse.Error -> AppToast.showMessage(result.error, isError = true)
                else -> Unit
            }
        } finally {
            loadingMore.remove(filter)
        }
    }

    suspend fun tripDetails(rideId: String): UIResponse<com.tinride.shared.data.local.model.TripDetails> =
        call("load this trip", "Couldn't load this trip.") { httpClient.get("/driver/trips/$rideId") }

    suspend fun loadEarnings(period: String) {
        if (_earnings.value[period] !is UIResponse.Success) _earnings.value += period to UIResponse.Loading(true)
        val result: UIResponse<DriverEarnings> = call("load your earnings", "Couldn't load your earnings.") {
            httpClient.get("/driver/earnings") { parameter("period", period) }
        }
        _earnings.value += period to result
    }

    suspend fun loadCommission() {
        if (_commission.value !is UIResponse.Success) _commission.value = UIResponse.Loading(true)
        _commission.value = call("load your commission", "Couldn't load your commission.") { httpClient.get("/driver/commission") }
    }

    /** Uploads the bank-transfer receipt; returns the error to show, or null. */
    suspend fun uploadReceipt(name: String, bytes: ByteArray): String? {
        _busy.value = true
        // A streamed upload can't be replayed on a stale kept-alive connection, so try once more (as for complaints)
        val upload: suspend () -> HttpResponse = {
            httpClient.submitFormWithBinaryData(
                url = "/driver/commission/receipt",
                formData = formData {
                    append("file", bytes, Headers.build {
                        append(HttpHeaders.ContentType, if (name.endsWith(".pdf", true)) "application/pdf" else "image/jpeg")
                        append(HttpHeaders.ContentDisposition, "filename=\"${name.replace("\"", "")}\"")
                    })
                },
            )
        }
        val result: UIResponse<DriverCommission> = call("upload your receipt", "Couldn't upload your receipt.") {
            try { upload() } catch (e: IOException) { upload() }
        }
        _busy.value = false
        return when (result) {
            is UIResponse.Success -> { _commission.value = result; null }
            is UIResponse.Error -> result.error
            else -> null
        }
    }

    suspend fun loadIdCard() {
        if (_idCard.value !is UIResponse.Success) _idCard.value = UIResponse.Loading(true)
        _idCard.value = call("load your ID card", "Couldn't load your ID card.") { httpClient.get("/driver/id-card") }
    }

    suspend fun loadTools(window: String) {
        if (_tools.value[window] !is UIResponse.Success) _tools.value += window to UIResponse.Loading(true)
        val result: UIResponse<DriverTools> = call("load driver tools", "Couldn't load driver tools.") {
            httpClient.get("/driver/tools") { parameter("window", window) }
        }
        _tools.value += window to result
    }

    /** Saves the services; shows them at once and puts them back if the server says no. */
    suspend fun setServices(window: String, services: DriverServices): String? {
        val before = _tools.value[window]
        (before as? UIResponse.Success)?.data?.let { _tools.value += window to UIResponse.Success(it.copy(services = services)) }
        val result: UIResponse<DriverServices> = call("save your services", "Couldn't save your services.") {
            httpClient.put("/driver/services") { contentType(ContentType.Application.Json); setBody(services) }
        }
        if (result is UIResponse.Error) { before?.let { _tools.value += window to it }; return result.error }
        // Every time window shows the same services
        (result as? UIResponse.Success)?.data?.let { saved ->
            _tools.value = _tools.value.mapValues { (_, v) -> (v as? UIResponse.Success)?.data?.let { UIResponse.Success(it.copy(services = saved)) } ?: v }
        }
        return null
    }

    suspend fun loadOnboarding() {
        if (_onboarding.value !is UIResponse.Success) _onboarding.value = UIResponse.Loading(true)
        _onboarding.value = call("load your registration", "Couldn't load your registration.") { httpClient.get("/driver/onboarding") }
    }

    suspend fun loadTrip() {
        if (_trip.value !is UIResponse.Success) _trip.value = UIResponse.Loading(true)
        val result: UIResponse<DriverTrip?> = try {
            val response = httpClient.get("/driver/trip")
            if (response.status.isSuccess()) UIResponse.Success(response.netWorkResponse<DriverTrip>().data)
            else UIResponse.Error(response.errorMessageOr("Couldn't load your trip."))
        } catch (e: Exception) {
            UIResponse.Error(networkErrorMessage(e, action = "load your trip"))
        }
        if (result is UIResponse.Success || _trip.value !is UIResponse.Success) _trip.value = result
    }

    /** A trip step: arrived, start, complete, cancel or sos. Returns the error to show, or null. */
    suspend fun step(tripId: String, verb: String, pin: String? = null): String? {
        _busy.value = true
        val result: UIResponse<DriverTrip> = call("update the trip", "Couldn't update the trip.") {
            httpClient.post("/driver/trip/$tripId/$verb") { pin?.let { contentType(ContentType.Application.Json); setBody(mapOf("pin" to it)) } }
        }
        _busy.value = false
        return when (result) {
            is UIResponse.Success -> { _trip.value = UIResponse.Success(result.data); null }
            is UIResponse.Error -> result.error
            else -> null
        }
    }

    private suspend inline fun <reified T> call(action: String, fallback: String, request: () -> HttpResponse): UIResponse<T> = try {
        val response = request()
        if (response.status.isSuccess()) {
            val data = response.netWorkResponse<T>().data
            if (data != null) UIResponse.Success(data) else UIResponse.Error(fallback)
        } else UIResponse.Error(response.errorMessageOr(fallback))
    } catch (e: Exception) {
        UIResponse.Error(networkErrorMessage(e, action = action))
    }
}
