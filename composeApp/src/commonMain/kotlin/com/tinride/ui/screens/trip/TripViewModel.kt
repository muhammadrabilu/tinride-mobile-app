package com.tinride.ui.screens.trip

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tinride.data.repositories.RideRepository
import kotlinx.coroutines.launch
import org.koin.android.annotation.KoinViewModel

@KoinViewModel
class TripViewModel(private val rides: RideRepository) : ViewModel() {
    val ride = rides.ride
    val cancel = rides.cancel
    val driverCheck = rides.driverCheck

    /** One fetch; the screen repeats it while the ride is going (no realtime updates yet). */
    suspend fun refresh(rideId: String) = rides.refresh(rideId)

    fun cancel(rideId: String) {
        viewModelScope.launch { rides.cancel(rideId) }
    }

    fun resetCancel() = rides.resetCancel()

    fun verifyDriver(rideId: String, code: String) {
        viewModelScope.launch { rides.verifyDriver(rideId, code) }
    }

    fun resetDriverCheck() = rides.resetDriverCheck()
}
