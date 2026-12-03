package com.tinride.core.util

import androidx.compose.runtime.Composable

/** The system share sheet for a piece of text (a live-trip link, a booking code). */
@Composable
expect fun rememberShareText(): (text: String) -> Unit
