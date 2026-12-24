package com.tinride.data.repositories

import com.tinride.core.location.GeoPoint
import com.tinride.core.di.HttpClientAuth
import com.tinride.core.util.networkErrorMessage
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.core.util.errorMessageOr
import com.tinride.shared.core.util.netWorkResponse
import com.tinride.shared.data.local.model.Place
import com.tinride.shared.data.local.model.SavedPlace
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.isSuccess
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.core.annotation.Single

/**
 * Places for the route screen (spec 19): the passenger's saved and recent places, and search.
 *
 * API (docs/api/rides.md): GET /places/saved → [SavedPlace]; GET /places/recent → [Place];
 * GET /places/search?q= → [Place]; GET /places/reverse?lat=&lng= → the named [Place] at a position (Google).
 */
@Single
class PlacesRepository(@HttpClientAuth private val httpClient: HttpClient) {

    private val _saved = MutableStateFlow<UIResponse<List<SavedPlace>>>(UIResponse.Loading(false))
    val saved: StateFlow<UIResponse<List<SavedPlace>>> = _saved.asStateFlow()

    private val _recent = MutableStateFlow<UIResponse<List<Place>>>(UIResponse.Loading(false))
    val recent: StateFlow<UIResponse<List<Place>>> = _recent.asStateFlow()

    private val _results = MutableStateFlow<UIResponse<List<Place>>>(UIResponse.Loading(false))
    val results: StateFlow<UIResponse<List<Place>>> = _results.asStateFlow()

    suspend fun loadSaved() {
        if (_saved.value !is UIResponse.Success) _saved.value = UIResponse.Loading(true)
        _saved.value = fetch("/places/saved", "Couldn't load your saved places.")
    }

    suspend fun loadRecent() {
        if (_recent.value !is UIResponse.Success) _recent.value = UIResponse.Loading(true)
        _recent.value = fetch("/places/recent", "Couldn't load your recent places.")
    }

    /** Blank [query] clears the results (the screen then shows saved and recent places). */
    suspend fun search(query: String) {
        val q = query.trim()
        if (q.isEmpty()) {
            _results.value = UIResponse.Loading(false)
            return
        }
        _results.value = UIResponse.Loading(true)
        _results.value = fetch("/places/search", "Couldn't search for places.") { parameter("q", q) }
    }

    /** The street or landmark at the phone's position, for the pickup; null when it can't be named. */
    suspend fun reverse(point: GeoPoint): Place? = try {
        val response = httpClient.get("/places/reverse") {
            parameter("lat", point.lat)
            parameter("lng", point.lng)
        }
        if (response.status.isSuccess()) response.netWorkResponse<Place>().data else null
    } catch (e: Exception) {
        null
    }

    private suspend inline fun <reified T> fetch(
        path: String,
        failed: String,
        crossinline block: io.ktor.client.request.HttpRequestBuilder.() -> Unit = {},
    ): UIResponse<List<T>> = try {
        val response = httpClient.get(path) { block() }
        if (response.status.isSuccess()) {
            UIResponse.Success(response.netWorkResponse<List<T>>().data.orEmpty())
        } else {
            UIResponse.Error(response.errorMessageOr(failed))
        }
    } catch (e: Exception) {
        UIResponse.Error(networkErrorMessage(e, action = "load places"))
    }
}
