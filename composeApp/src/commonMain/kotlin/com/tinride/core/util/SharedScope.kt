package com.tinride.core.util

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** For work that must outlive a screen (syncing, saving what the server sent). Screens use viewModelScope. */
object SharedScope {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
}
