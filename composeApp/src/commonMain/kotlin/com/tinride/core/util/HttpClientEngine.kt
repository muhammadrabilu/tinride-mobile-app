package com.tinride.core.util

import io.ktor.client.engine.HttpClientEngine

expect class HttpClientEngineFactory() {
    fun getHttpClientEngine(): HttpClientEngine
}
