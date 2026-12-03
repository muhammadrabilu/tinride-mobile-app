package com.tinride.core.util

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp

actual class HttpClientEngineFactory {
    actual fun getHttpClientEngine(): HttpClientEngine = OkHttp.create()
}
