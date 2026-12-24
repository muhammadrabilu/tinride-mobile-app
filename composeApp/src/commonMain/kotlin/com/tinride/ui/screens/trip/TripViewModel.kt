package com.tinride.ui.screens.trip

import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import com.tinride.shared.data.local.model.Ride
import com.tinride.shared.core.util.UIResponse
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

    private val _retryQuote = MutableStateFlow<UIResponse<Long>>(UIResponse.Loading(false))
    /** Today's price for booking the same trip again after "no drivers". */
    val retryQuote: StateFlow<UIResponse<Long>> = _retryQuote.asStateFlow()

    private val _retry = MutableStateFlow<UIResponse<Ride>>(UIResponse.Loading(false))
    /** The new ride once Try again has booked it. */
    val retry: StateFlow<UIResponse<Ride>> = _retry.asStateFlow()

    fun quoteAgain(ride: Ride) {
        viewModelScope.launch {
            _retryQuote.value = UIResponse.Loading(true)
            _retryQuote.value = rides.quoteFor(ride)
        }
    }

    fun tryAgain(ride: Ride, fare: Long) {
        viewModelScope.launch {
            _retry.value = UIResponse.Loading(true)
            val result = rides.rebook(ride, fare)
            _retry.value = result
            // A different price (high demand started): show it and let them tap again
            if (result is UIResponse.Error) quoteAgain(ride)
        }
    }

    fun resetRetry() {
        _retry.value = UIResponse.Loading(false)
    }
}
