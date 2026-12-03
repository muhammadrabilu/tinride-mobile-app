package com.tinride.shared.data.local.model


import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@Serializable
data class LoginResponse @OptIn(ExperimentalSerializationApi::class) constructor(
    val refreshToken: String? = null,
    val token: String? = null,
    val user: User? = null
)