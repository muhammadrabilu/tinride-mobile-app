package com.tinride.data.repositories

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

/** Activity (design 18): GET /activity?tab=trips|aika|scheduled|receipts → [ActivityItem], newest first. */
@Single
class ActivityRepository(@HttpClientAuth private val httpClient: HttpClient) {

    private val _items = MutableStateFlow<Map<String, UIResponse<List<ActivityItem>>>>(emptyMap())
    val items: StateFlow<Map<String, UIResponse<List<ActivityItem>>>> = _items.asStateFlow()

    suspend fun load(tab: String) {
        if (_items.value[tab] !is UIResponse.Success) _items.value = _items.value + (tab to UIResponse.Loading(true))
        val result: UIResponse<List<ActivityItem>> = try {
            val response = httpClient.get("/activity") { parameter("tab", tab) }
            if (response.status.isSuccess()) UIResponse.Success(response.netWorkResponse<List<ActivityItem>>().data.orEmpty())
            else UIResponse.Error(response.errorMessageOr("Couldn't load your activity."))
        } catch (e: Exception) {
            UIResponse.Error(networkErrorMessage(e, action = "load your activity"))
        }
        _items.value = _items.value + (tab to result)
    }
}
