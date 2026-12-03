package com.tinride.data.repositories

import com.tinride.core.di.HttpClientAuth
import com.tinride.core.util.networkErrorMessage
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.core.util.errorMessageOr
import com.tinride.shared.core.util.netWorkResponse
import com.tinride.shared.data.local.model.BookSeatsRequest
import com.tinride.shared.data.local.model.ParkResult
import com.tinride.shared.data.local.model.ParkTrip
import com.tinride.shared.data.local.model.TravelBooking
import com.tinride.shared.data.local.model.TravelRoute
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate
import org.koin.core.annotation.Single

/** What the passenger is looking for on 07 Travel; carried to 08 and 09. */
data class TravelSearch(
    val from: String = "Jos",
    val to: String? = null,
    val date: LocalDate? = null,
    val seats: Int = 1,
    val parkId: String? = null,
    val departureId: String? = null,
    val chosenSeats: List<Int> = emptyList(),
)

/** Travel by park (07–10). Endpoints: docs/api/travel.md. */
@Single
class TravelRepository(@HttpClientAuth private val httpClient: HttpClient) {

    private val _search = MutableStateFlow(TravelSearch())
    val search: StateFlow<TravelSearch> = _search.asStateFlow()

    private val _routes = MutableStateFlow<UIResponse<List<TravelRoute>>>(UIResponse.Loading(false))
    val routes: StateFlow<UIResponse<List<TravelRoute>>> = _routes.asStateFlow()

    private val _results = MutableStateFlow<UIResponse<List<ParkResult>>>(UIResponse.Loading(false))
    val results: StateFlow<UIResponse<List<ParkResult>>> = _results.asStateFlow()

    private val _trip = MutableStateFlow<UIResponse<ParkTrip>>(UIResponse.Loading(false))
    val trip: StateFlow<UIResponse<ParkTrip>> = _trip.asStateFlow()

    private val _book = MutableStateFlow<UIResponse<TravelBooking>>(UIResponse.Loading(false))
    val book: StateFlow<UIResponse<TravelBooking>> = _book.asStateFlow()

    private val _bookings = MutableStateFlow<UIResponse<List<TravelBooking>>>(UIResponse.Loading(false))
    val bookings: StateFlow<UIResponse<List<TravelBooking>>> = _bookings.asStateFlow()

    fun update(change: (TravelSearch) -> TravelSearch) {
        val before = _search.value
        _search.update(change)
        // New route, day or seat count: old results no longer apply
        val after = _search.value
        if (before.to != after.to || before.date != after.date || before.seats != after.seats) _results.value = UIResponse.Loading(false)
    }

    suspend fun loadRoutes() {
        if (_routes.value !is UIResponse.Success) _routes.value = UIResponse.Loading(true)
        _routes.value = call("load popular routes", "Couldn't load routes.") {
            httpClient.get("/travel/routes") { parameter("from", _search.value.from) }
        }
    }

    suspend fun findParks() {
        val s = _search.value
        val to = s.to ?: return
        _results.value = UIResponse.Loading(true)
        _results.value = call("find parks", "Couldn't find parks for this route.") {
            httpClient.get("/travel/parks") {
                parameter("from", s.from); parameter("to", to); parameter("date", s.date?.toString()); parameter("seats", s.seats)
            }
        }
    }

    suspend fun loadTrip(parkId: String) {
        val s = _search.value
        if ((_trip.value as? UIResponse.Success)?.data?.park?.id != parkId) _trip.value = UIResponse.Loading(true)
        _trip.value = call("load this park", "Couldn't load this park.") {
            httpClient.get("/travel/parks/$parkId") {
                parameter("from", s.from); parameter("to", s.to); parameter("date", s.date?.toString())
            }
        }
    }

    suspend fun reserve(name: String, phone: String) {
        val s = _search.value
        _book.value = UIResponse.Loading(true)
        _book.value = call("reserve your seats", "Couldn't reserve your seats.") {
            httpClient.post("/travel/bookings") {
                contentType(ContentType.Application.Json)
                setBody(BookSeatsRequest(s.parkId.orEmpty(), s.departureId.orEmpty(), s.chosenSeats, name.trim(), phone))
            }
        }
        if (_book.value is UIResponse.Success) loadBookings()
    }

    fun resetBook() { _book.value = UIResponse.Loading(false) }

    suspend fun loadBookings() {
        if (_bookings.value !is UIResponse.Success) _bookings.value = UIResponse.Loading(true)
        _bookings.value = call("load your bookings", "Couldn't load your bookings.") { httpClient.get("/travel/bookings") }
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
