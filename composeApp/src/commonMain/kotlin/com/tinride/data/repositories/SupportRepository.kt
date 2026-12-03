package com.tinride.data.repositories

import com.tinride.core.di.HttpClientAuth
import com.tinride.core.util.networkErrorMessage
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.core.util.errorMessageOr
import com.tinride.shared.core.util.netWorkResponse
import com.tinride.shared.data.local.model.AskReply
import com.tinride.shared.data.local.model.AskRequest
import com.tinride.shared.data.local.model.ChatThread
import com.tinride.shared.data.local.model.Complaint
import com.tinride.shared.data.local.model.Faq
import com.tinride.shared.data.local.model.SendMessageRequest
import io.ktor.client.HttpClient
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.request.get
import io.ktor.client.request.post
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

/** A photo or file to send with a complaint. */
class Attachment(val name: String, val bytes: ByteArray, val isImage: Boolean)

/** Ride chat (28), complaints (30), help assistant and FAQ (31). Endpoints: docs/api/support.md. */
@Single
class SupportRepository(@HttpClientAuth private val httpClient: HttpClient) {

    private val _chat = MutableStateFlow<UIResponse<ChatThread>>(UIResponse.Loading(false))
    val chat: StateFlow<UIResponse<ChatThread>> = _chat.asStateFlow()

    private val _faq = MutableStateFlow<UIResponse<List<Faq>>>(UIResponse.Loading(false))
    val faq: StateFlow<UIResponse<List<Faq>>> = _faq.asStateFlow()

    private val _complaint = MutableStateFlow<UIResponse<Complaint>>(UIResponse.Loading(false))
    val complaint: StateFlow<UIResponse<Complaint>> = _complaint.asStateFlow()

    private var chatRide: String? = null

    suspend fun loadChat(rideId: String) {
        if (chatRide != rideId) { chatRide = rideId; _chat.value = UIResponse.Loading(true) }
        val result: UIResponse<ChatThread> = call("load the chat", "Couldn't load the chat.") { httpClient.get("/rides/$rideId/chat") }
        // A failed refresh keeps the messages on screen
        if (result is UIResponse.Success || _chat.value !is UIResponse.Success) _chat.value = result
    }

    /** Sends a message; returns the error to show, or null. The thread comes back with it. */
    suspend fun send(rideId: String, body: SendMessageRequest): String? {
        val result: UIResponse<ChatThread> = call("send your message", "Couldn't send your message.") {
            httpClient.post("/rides/$rideId/chat") { contentType(ContentType.Application.Json); setBody(body) }
        }
        return when (result) {
            is UIResponse.Success -> { _chat.value = result; null }
            is UIResponse.Error -> result.error
            else -> null
        }
    }

    suspend fun loadFaq() {
        if (_faq.value is UIResponse.Success) return
        _faq.value = UIResponse.Loading(true)
        _faq.value = call("load the questions", "Couldn't load the questions.") { httpClient.get("/support/faq") }
    }

    /** Asks the assistant; the reply, or an error message to show in the chat. */
    suspend fun ask(message: String): UIResponse<AskReply> = call("reach the assistant", "The assistant couldn't answer. Try again.") {
        httpClient.post("/support/assistant") { contentType(ContentType.Application.Json); setBody(AskRequest(message)) }
    }

    suspend fun sendComplaint(topic: String, rideId: String?, text: String, callbackPhone: String?, files: List<Attachment>) {
        _complaint.value = UIResponse.Loading(true)
        _complaint.value = call("send your complaint", "Couldn't send your complaint.") {
            // A streamed upload can't be replayed by the HTTP client when a kept-alive connection turns out to be
            // closed ("unexpected end of stream"), so try once more on a fresh connection
            try { postComplaint(topic, rideId, text, callbackPhone, files) } catch (e: IOException) { postComplaint(topic, rideId, text, callbackPhone, files) }
        }
    }

    private suspend fun postComplaint(topic: String, rideId: String?, text: String, callbackPhone: String?, files: List<Attachment>): HttpResponse =
            httpClient.submitFormWithBinaryData(
                url = "/support/complaints",
                formData = formData {
                    append("topic", topic)
                    rideId?.let { append("rideId", it) }
                    append("text", text.trim())
                    callbackPhone?.let { append("callbackPhone", it) }
                    files.forEach { file ->
                        append("files", file.bytes, Headers.build {
                            append(HttpHeaders.ContentType, if (file.isImage) "image/jpeg" else "application/octet-stream")
                            append(HttpHeaders.ContentDisposition, "filename=\"${file.name.replace("\"", "")}\"")
                        })
                    }
                },
            )

    fun resetComplaint() { _complaint.value = UIResponse.Loading(false) }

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
