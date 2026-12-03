package com.tinride.ui.screens.booking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tinride.data.repositories.PlacesRepository
import com.tinride.data.repositories.RideRepository
import com.tinride.shared.data.local.model.Place
import kotlinx.coroutines.launch
import org.koin.android.annotation.KoinViewModel

@KoinViewModel
class PlacesViewModel(private val places: PlacesRepository, private val rides: RideRepository) : ViewModel() {
    val saved = places.saved
    val recent = places.recent
    val results = places.results
    val draft = rides.draft

    fun load() {
        viewModelScope.launch { places.loadSaved() }
        viewModelScope.launch { places.loadRecent() }
    }

    fun search(query: String) {
        viewModelScope.launch { places.search(query) }
    }

    fun setPickup(place: Place) = rides.setPickup(place)
    fun setDropoff(place: Place) = rides.setDropoff(place)
    fun swap() = rides.swapRoute()
}
