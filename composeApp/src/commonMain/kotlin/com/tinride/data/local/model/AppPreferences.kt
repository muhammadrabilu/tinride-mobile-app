package com.tinride.data.local.model

import com.tinride.core.util.AppVault
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.core.annotation.Single

/**
 * Settings kept on this phone (designs 21 Settings, 29 Profile, 06 Language). Defaults are the designs' opening
 * states. Read them where they apply (location when finding the pickup, reminders when scheduling, ...).
 */
@Single
class AppPreferences(private val appVault: AppVault) {

    inner class Flag(private val key: String, default: Boolean) {
        private val state = MutableStateFlow(appVault.vault().bool(key) ?: default)
        val value: StateFlow<Boolean> = state.asStateFlow()
        fun set(on: Boolean) {
            appVault.vault().set(key, on)
            state.value = on
        }
    }

    inner class Choice(private val key: String, default: String) {
        private val state = MutableStateFlow(appVault.vault().string(key) ?: default)
        val value: StateFlow<String> = state.asStateFlow()
        fun set(choice: String) {
            appVault.vault().set(key, choice)
            state.value = choice
        }
    }

    // Profile (29)
    val useLocation = Flag("pref_use_location", true)
    val rideNotifications = Flag("pref_ride_notifications", true)

    // Settings (21)
    val calendarSync = Flag("pref_calendar_sync", true)
    val remindBefore = Flag("pref_remind_before", true)
    /** "google", "phone" or "outlook". */
    val calendarApp = Choice("pref_calendar_app", "google")
    val shareLocationTripsOnly = Flag("pref_share_location_trips_only", true)
    val hidePhone = Flag("pref_hide_phone", true)
    val personalisedOffers = Flag("pref_personalised_offers", false)
    val twoStep = Flag("pref_two_step", true)
    val biometric = Flag("pref_biometric", true)

    // Language (06): "en", "ha", "ig", "yo"
    val language = Choice("pref_language", "en")

    // Kept for the Profile screen's existing calls
    fun setUseLocation(on: Boolean) = useLocation.set(on)
    fun setRideNotifications(on: Boolean) = rideNotifications.set(on)
}
