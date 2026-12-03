package com.tinride.data.repositories

import com.tinride.core.di.HttpClientAuth
import com.tinride.core.util.networkErrorMessage
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.core.util.errorMessageOr
import com.tinride.shared.core.util.netWorkResponse
import com.tinride.shared.data.local.model.AdminErrand
import com.tinride.shared.data.local.model.Aika
import com.tinride.shared.data.local.model.AikaAvailability
import com.tinride.shared.data.local.model.DispatchSummary
import com.tinride.shared.data.local.model.ReassignRequest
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

/** Admin on the phone: the overview numbers and Aika dispatch (41). Endpoints: docs/api/admin.md. */
@Single
class AdminRepository(@HttpClientAuth private val httpClient: HttpClient) {

    private val _overview = MutableStateFlow<UIResponse<Map<String, Double>>>(UIResponse.Loading(false))
    val overview: StateFlow<UIResponse<Map<String, Double>>> = _overview.asStateFlow()

    private val _summary = MutableStateFlow<DispatchSummary?>(null)
    val summary: StateFlow<DispatchSummary?> = _summary.asStateFlow()

    private val _errands = MutableStateFlow<Map<String, UIResponse<List<AdminErrand>>>>(emptyMap())
    val errands: StateFlow<Map<String, UIResponse<List<AdminErrand>>>> = _errands.asStateFlow()

    private val _roster = MutableStateFlow<UIResponse<List<Aika>>>(UIResponse.Loading(false))
    val roster: StateFlow<UIResponse<List<Aika>>> = _roster.asStateFlow()

    private val _busy = MutableStateFlow<String?>(null)
    /** The errand or Aika being changed. */
    val busy: StateFlow<String?> = _busy.asStateFlow()

    suspend fun loadOverview() {
        if (_overview.value !is UIResponse.Success) _overview.value = UIResponse.Loading(true)
        _overview.value = call("load the overview", "Couldn't load the overview.") { httpClient.get("/admin/overview") }
    }

    /** Summary, both lists and the roster: dispatch refreshes them together. */
    suspend fun loadDispatch() {
        (call<DispatchSummary>("load dispatch", "") { httpClient.get("/admin/dispatch/summary") } as? UIResponse.Success)?.data?.let { _summary.value = it }
        listOf("requests", "active").forEach { tab ->
            if (_errands.value[tab] !is UIResponse.Success) _errands.value += tab to UIResponse.Loading(true)
            val result: UIResponse<List<AdminErrand>> = call("load errands", "Couldn't load errands.") {
                httpClient.get("/admin/errands") { parameter("tab", tab) }
            }
            if (result is UIResponse.Success || _errands.value[tab] !is UIResponse.Success) _errands.value += tab to result
        }
        val roster: UIResponse<List<Aika>> = call("load Aikas", "Couldn't load Aikas.") { httpClient.get("/admin/aikas") }
        if (roster is UIResponse.Success || _roster.value !is UIResponse.Success) _roster.value = roster
    }

    /** confirm, decline or reassign (with [aikaId]); returns the error to show, or null. */
    suspend fun act(errandId: String, verb: String, aikaId: String? = null): String? = change(errandId) {
        httpClient.post("/admin/errands/$errandId/$verb") { aikaId?.let { contentType(ContentType.Application.Json); setBody(ReassignRequest(it)) } }
    }

    suspend fun setAvailable(aikaId: String, available: Boolean): String? = change(aikaId) {
        httpClient.put("/admin/aikas/$aikaId") { contentType(ContentType.Application.Json); setBody(AikaAvailability(available)) }
    }

    private suspend fun change(id: String, request: suspend () -> HttpResponse): String? {
        _busy.value = id
        val error = try {
            val response = request()
            if (response.status.isSuccess()) null else response.errorMessageOr("That didn't go through. Please try again.")
        } catch (e: Exception) {
            networkErrorMessage(e, action = "update dispatch")
        }
        _busy.value = null
        if (error == null) loadDispatch()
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
