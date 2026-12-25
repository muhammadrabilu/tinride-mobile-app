package com.tinride

import com.tinride.core.push.AndroidPush
import android.app.Application
import com.tinride.core.di.initKoin
import org.koin.android.ext.koin.androidContext

class MainApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin {
            androidContext(this@MainApplication)
        }
        // Notification channels and this phone's push token
        AndroidPush.start(this)
    }
}
