package com.tinride.data.repositories

import com.tinride.core.di.HttpClientAuth
import com.tinride.core.util.networkErrorMessage
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.core.util.errorMessageOr
import com.tinride.shared.core.util.netWorkResponse
import com.tinride.shared.data.local.model.Aika
import com.tinride.shared.data.local.model.Errand
import com.tinride.shared.data.local.model.ErrandEstimate
import com.tinride.shared.data.local.model.ErrandRequest
import com.tinride.shared.data.local.model.RateRequest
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
import org.koin.core.annotation.Single

/** Aika errands (23–25). Endpoints: docs/api/errands.md. */
@Single
class ErrandRepository(@HttpClientAuth private val httpClient: HttpClient) {

    /** The errand being filled in; kept here so it survives choosing the address and the Aika. */
    private val _draft = MutableStateFlow(ErrandRequest())
    val draft: StateFlow<ErrandRequest> = _draft.asStateFlow()

    private val _estimate = MutableStateFlow<UIResponse<ErrandEstimate>>(UIResponse.Loading(false))
    val estimate: StateFlow<UIResponse<ErrandEstimate>> = _estimate.asStateFlow()

    private val _aikas = MutableStateFlow<UIResponse<List<Aika>>>(UIResponse.Loading(false))
    val aikas: StateFlow<UIResponse<List<Aika>>> = _aikas.asStateFlow()

    private val _request = MutableStateFlow<UIResponse<Errand>>(UIResponse.Loading(false))
    val request: StateFlow<UIResponse<Errand>> = _request.asStateFlow()

    private val _errand = MutableStateFlow<UIResponse<Errand>>(UIResponse.Loading(false))
    val errand: StateFlow<UIResponse<Errand>> = _errand.asStateFlow()

    fun update(change: (ErrandRequest) -> ErrandRequest) = _draft.update(change)

    fun reset() {
        _draft.value = ErrandRequest()
        _estimate.value = UIResponse.Loading(false)
        _request.value = UIResponse.Loading(false)
    }

    suspend fun estimate() {
        if (_estimate.value !is UIResponse.Success) _estimate.value = UIResponse.Loading(true)
        _estimate.value = call("work out the fare", "Couldn't work out the fare.") {
            httpClient.post("/errands/estimate") { contentType(ContentType.Application.Json); setBody(_draft.value) }
        }
    }

    suspend fun loadAikas(filter: String) {
        _aikas.value = UIResponse.Loading(true)
        _aikas.value = call("load Aikas", "Couldn't load Aikas.") {
            httpClient.get("/errands/aikas") { parameter("need", _draft.value.need.name); parameter("filter", filter) }
        }
    }

    /** Sends the errand to the chosen Aika. */
    suspend fun send(aikaId: String) {
        _request.value = UIResponse.Loading(true)
        val body = _draft.value.copy(aikaId = aikaId)
        _request.value = call("send your errand", "Couldn't send your errand.") {
            httpClient.post("/errands") { contentType(ContentType.Application.Json); setBody(body) }
        }
        (_request.value as? UIResponse.Success)?.let { _errand.value = it }
    }

    fun resetRequest() { _request.value = UIResponse.Loading(false) }

    suspend fun load(id: String) {
        if ((_errand.value as? UIResponse.Success)?.data?.id != id) _errand.value = UIResponse.Loading(true)
        val result: UIResponse<Errand> = call("load your errand", "Couldn't load your errand.") { httpClient.get("/errands/$id") }
        // Keep showing the last good state if a refresh fails
        if (result is UIResponse.Success || _errand.value !is UIResponse.Success) _errand.value = result
    }

    /** Rates the Aika; returns the server's message on failure, null on success. */
    suspend fun rate(id: String, stars: Int): String? {
        val result: UIResponse<Errand> = call("send your rating", "Couldn't send your rating.") {
            httpClient.post("/errands/$id/rate") { contentType(ContentType.Application.Json); setBody(RateRequest(stars)) }
        }
        return when (result) {
            is UIResponse.Success -> { _errand.value = result; null }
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
