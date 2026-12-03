package com.tinride.ui.screens.booking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tinride.data.repositories.RideRepository
import com.tinride.shared.data.local.model.Vehicle
import kotlinx.coroutines.launch
import org.koin.android.annotation.KoinViewModel

@KoinViewModel
class BookViewModel(private val rides: RideRepository) : ViewModel() {
    val draft = rides.draft
    val estimate = rides.estimate
    val booking = rides.booking

    fun estimate(goAndCome: Boolean) {
        viewModelScope.launch { rides.estimate(goAndCome) }
    }

    fun book(vehicle: Vehicle, goAndCome: Boolean, quotedFare: Long) {
        viewModelScope.launch { rides.book(vehicle, goAndCome, quotedFare) }
    }

    fun resetBooking() = rides.resetBooking()
}
