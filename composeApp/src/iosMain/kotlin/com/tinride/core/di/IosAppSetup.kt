package com.tinride.core.di

// Called from the AppDelegate at launch, before any Compose screen
fun setUpMainApp() {
    initKoinIfNeeded()
}
