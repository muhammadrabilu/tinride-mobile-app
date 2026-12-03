package com.tinride.shared.core.util

import io.ktor.client.call.body
import io.ktor.client.statement.HttpResponse
import kotlinx.serialization.Serializable

@Serializable
data class NetworkResponse<T>(
    val message: String, val status: Int, val data: T? = null
)

suspend inline fun <reified T> HttpResponse.netWorkResponse(): NetworkResponse<T> {
    return this.body<NetworkResponse<T>>()
}


