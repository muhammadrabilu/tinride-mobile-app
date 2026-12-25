package com.tinride.data.repositories

import com.tinride.core.util.AppToast
import com.tinride.shared.data.local.model.TripDetails

import com.tinride.core.di.HttpClientAuth
import com.tinride.core.util.networkErrorMessage
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.core.util.errorMessageOr
import com.tinride.shared.core.util.netWorkResponse
import com.tinride.shared.data.local.model.ActivityItem
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.isSuccess
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.core.annotation.Single

/**
 * Activity (design 18): GET /activity?tab=trips|aika|scheduled|receipts&page= → [ActivityItem], newest first, 30 a
 * page. Trip details: GET /rides/{id}/details.
 */
@Single
class ActivityRepository(@HttpClientAuth private val httpClient: HttpClient) {

    private val _items = MutableStateFlow<Map<String, UIResponse<List<ActivityItem>>>>(emptyMap())
    val items: StateFlow<Map<String, UIResponse<List<ActivityItem>>>> = _items.asStateFlow()

    /** Pages loaded per tab, and whether the last one was full (so there may be more). */
    private val pages = mutableMapOf<String, Int>()
    private val more = mutableMapOf<String, Boolean>()
    private val loadingMore = mutableSetOf<String>()

    /** The first page again (on opening, pull to refresh, after a trip). */
    suspend fun load(tab: String) {
        if (_items.value[tab] !is UIResponse.Success) _items.value = _items.value + (tab to UIResponse.Loading(true))
        val result = page(tab, 0)
        val shown = _items.value[tab]
        if (result is UIResponse.Error && shown is UIResponse.Success) {
            AppToast.showMessage(result.error, isError = true)
            return
        }
        if (result is UIResponse.Success) {
            pages[tab] = 0
            more[tab] = result.data.orEmpty().size >= PAGE_SIZE
        }
        _items.value = _items.value + (tab to result)
    }

    /** The next page, added below what's shown. */
    suspend fun loadMore(tab: String) {
        val shown = (_items.value[tab] as? UIResponse.Success)?.data ?: return
        if (more[tab] != true || !loadingMore.add(tab)) return
        try {
            val next = (pages[tab] ?: 0) + 1
            when (val result = page(tab, next)) {
                is UIResponse.Success -> {
                    pages[tab] = next
                    val added = result.data.orEmpty()
                    more[tab] = added.size >= PAGE_SIZE
                    _items.value = _items.value + (tab to UIResponse.Success((shown + added).distinctBy { it.id }))
                }
                is UIResponse.Error -> AppToast.showMessage(result.error, isError = true)
                else -> Unit
            }
        } finally {
            loadingMore.remove(tab)
        }
    }

    private suspend fun page(tab: String, page: Int): UIResponse<List<ActivityItem>> = try {
        val response = httpClient.get("/activity") { parameter("tab", tab); parameter("page", page) }
        if (response.status.isSuccess()) UIResponse.Success(response.netWorkResponse<List<ActivityItem>>().data.orEmpty())
        else UIResponse.Error(response.errorMessageOr("Couldn't load your activity."))
    } catch (e: Exception) {
        UIResponse.Error(networkErrorMessage(e, action = "load your activity"))
    }

    suspend fun tripDetails(rideId: String): UIResponse<TripDetails> = try {
        val response = httpClient.get("/rides/$rideId/details")
        val data = if (response.status.isSuccess()) response.netWorkResponse<TripDetails>().data else null
        if (data != null) UIResponse.Success(data) else UIResponse.Error(response.errorMessageOr("Couldn't load this trip."))
    } catch (e: Exception) {
        UIResponse.Error(networkErrorMessage(e, action = "load this trip"))
    }

    private companion object {
        const val PAGE_SIZE = 30
    }
}
