package com.tinride.data.repositories

import com.tinride.core.di.HttpClientAuth
import com.tinride.core.util.networkErrorMessage
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.core.util.errorMessageOr
import com.tinride.shared.core.util.netWorkResponse
import com.tinride.shared.data.local.model.ApplyFare
import com.tinride.shared.data.local.model.DemandAction
import com.tinride.shared.data.local.model.NewDeparture
import com.tinride.shared.data.local.model.ParkDemand
import com.tinride.shared.data.local.model.ParkDeparture
import com.tinride.shared.data.local.model.ParkRoute
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.core.annotation.Single

/** The park's tabs: departures (13), demand radar (14), routes and fares (15). Endpoints: docs/api/park.md. */
@Single
class ParkWorkRepository(@HttpClientAuth private val httpClient: HttpClient) {

    private val _departures = MutableStateFlow<Map<String, UIResponse<List<ParkDeparture>>>>(emptyMap())
    val departures: StateFlow<Map<String, UIResponse<List<ParkDeparture>>>> = _departures.asStateFlow()

    private val _demand = MutableStateFlow<UIResponse<ParkDemand>>(UIResponse.Loading(false))
    val demand: StateFlow<UIResponse<ParkDemand>> = _demand.asStateFlow()

    private val _routes = MutableStateFlow<UIResponse<List<ParkRoute>>>(UIResponse.Loading(false))
    val routes: StateFlow<UIResponse<List<ParkRoute>>> = _routes.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    suspend fun loadDepartures(date: String) {
        if (_departures.value[date] !is UIResponse.Success) _departures.value += date to UIResponse.Loading(true)
        val result: UIResponse<List<ParkDeparture>> = call("load departures", "Couldn't load departures.") {
            httpClient.get("/park/departures") { parameter("date", date) }
        }
        _departures.value += date to result
    }

    /** Adds a departure; returns the error to show, or null. */
    suspend fun addDeparture(departure: NewDeparture): String? = send("add the departure", "Couldn't add the departure.") {
        httpClient.post("/park/departures") { contentType(ContentType.Application.Json); setBody(departure) }
    }.also { if (it == null) loadDepartures(departure.date) }

    suspend fun loadDemand() {
        if (_demand.value !is UIResponse.Success) _demand.value = UIResponse.Loading(true)
        _demand.value = call("load the demand radar", "Couldn't load the demand radar.") { httpClient.get("/park/demand") }
    }

    /** Add a bus, add a trip, open a route, open early sales: Tin Ride follows up. Returns the error, or null. */
    suspend fun demandAction(id: String, action: String): String? = send("send that", "Couldn't send that.") {
        httpClient.post("/park/demand/actions") { contentType(ContentType.Application.Json); setBody(DemandAction(id, action)) }
    }

    suspend fun applyFare(apply: ApplyFare): String? = send("apply the fare", "Couldn't apply the fare.") {
        httpClient.post("/park/fares/apply") { contentType(ContentType.Application.Json); setBody(apply) }
    }

    suspend fun loadRoutes() {
        if (_routes.value !is UIResponse.Success) _routes.value = UIResponse.Loading(true)
        _routes.value = call("load your routes", "Couldn't load your routes.") { httpClient.get("/park/routes") }
    }

    /** Saves a route's switch, fare or times. Shows the change at once and puts it back if the server says no. */
    suspend fun saveRoute(route: ParkRoute): String? {
        val before = _routes.value
        (before as? UIResponse.Success)?.data?.let { list -> _routes.value = UIResponse.Success(list.map { if (it.id == route.id) route else it }) }
        val error = send("save the route", "Couldn't save the route.") {
            httpClient.put("/park/routes/${route.id}") { contentType(ContentType.Application.Json); setBody(route) }
        }
        if (error != null) _routes.value = before
        return error
    }

    suspend fun addRoute(route: ParkRoute): String? = send("add the route", "Couldn't add the route.") {
        httpClient.post("/park/routes") { contentType(ContentType.Application.Json); setBody(route) }
    }.also { if (it == null) loadRoutes() }

    private suspend fun send(action: String, fallback: String, request: suspend () -> HttpResponse): String? {
        _busy.value = true
        val error = try {
            val response = request()
            if (response.status.isSuccess()) null else response.errorMessageOr(fallback)
        } catch (e: Exception) {
            networkErrorMessage(e, action = action)
        }
        _busy.value = false
        return error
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
