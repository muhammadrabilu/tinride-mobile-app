package com.tinride.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tinride.data.local.model.AppPreferences
import com.tinride.data.repositories.ProfileRepository
import kotlinx.coroutines.launch
import org.koin.android.annotation.KoinViewModel

@KoinViewModel
class ProfileViewModel(private val profile: ProfileRepository, private val prefs: AppPreferences) : ViewModel() {
    val save = profile.save
    val useLocation = prefs.useLocation.value
    val rideNotifications = prefs.rideNotifications.value

    fun save(name: String, avatar: String?) {
        viewModelScope.launch { profile.save(name, avatar) }
    }

    fun resetSave() = profile.resetSave()

    val photo = profile.photo
    fun uploadPhoto(fileName: String, bytes: ByteArray) {
        viewModelScope.launch { profile.uploadPhoto(fileName, bytes) }
    }
    fun removePhoto() {
        viewModelScope.launch { profile.removePhoto() }
    }
    fun resetPhoto() = profile.resetPhoto()
    fun setUseLocation(on: Boolean) = prefs.setUseLocation(on)
    fun setRideNotifications(on: Boolean) = prefs.setRideNotifications(on)
}
