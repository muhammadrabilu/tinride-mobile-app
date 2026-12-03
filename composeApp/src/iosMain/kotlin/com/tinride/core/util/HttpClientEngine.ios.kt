package com.tinride.core.util

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin

actual class HttpClientEngineFactory {
    actual fun getHttpClientEngine(): HttpClientEngine = Darwin.create()
}
