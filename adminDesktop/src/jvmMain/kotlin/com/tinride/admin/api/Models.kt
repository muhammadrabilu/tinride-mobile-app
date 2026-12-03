package com.tinride.admin.api

import kotlinx.serialization.Serializable

// Everything has a default so a new or missing field never fails a screen.

@Serializable
data class Page<T>(
    val items: List<T> = emptyList(),
    val page: Int = 0,
    val size: Int = 50,
    val total: Long = 0,
)

@Serializable
data class OtpSent(
    // Milliseconds until another code can be requested
    val resentCount: Long? = null,
)
