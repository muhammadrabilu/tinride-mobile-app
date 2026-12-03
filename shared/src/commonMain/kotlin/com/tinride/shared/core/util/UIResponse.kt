package com.tinride.shared.core.util

sealed class UIResponse<T> {
    data class Loading<T>(val isLoading: Boolean = false) : UIResponse<T>()
    data class Success<T>(val data: T? = null) : UIResponse<T>()
    data class Error<T>(val error: String) : UIResponse<T>()
}