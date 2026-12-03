package com.tinride.core.util

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ToastMessage(val text: String, val isError: Boolean, val millis: Long, val id: Long)

/**
 * A short message at the bottom of the screen, from anywhere (a view model, a repository). App() shows it with
 * ToastHost. Errors are red.
 */
object AppToast {
    private val _current = MutableStateFlow<ToastMessage?>(null)
    val current: StateFlow<ToastMessage?> = _current.asStateFlow()
    private var next = 0L

    fun showMessage(text: String, isError: Boolean = false, time: Long = 2_000) {
        _current.value = ToastMessage(text, isError, time, next++)
    }

    fun dismiss(id: Long) {
        if (_current.value?.id == id) _current.value = null
    }
}
