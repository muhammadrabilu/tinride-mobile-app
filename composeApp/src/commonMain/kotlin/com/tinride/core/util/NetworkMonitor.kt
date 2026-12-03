package com.tinride.core.util

import com.plusmobileapps.konnectivity.Konnectivity
import com.plusmobileapps.konnectivity.NetworkConnection
import kotlinx.coroutines.flow.StateFlow
import org.koin.core.annotation.Single

//interface NetworkMonitor {
//    fun isOnline(): Boolean
//}

class NetworkMonitor {
    private val konnectivity = Konnectivity()

    val networkMonitor: NetworkConnection = konnectivity.currentNetworkConnection

    fun hasConnection() = konnectivity.isConnected

    // True while the device has a working connection (on Android: one checked to reach the internet)
    val isConnectedState: StateFlow<Boolean> = konnectivity.isConnectedState

}