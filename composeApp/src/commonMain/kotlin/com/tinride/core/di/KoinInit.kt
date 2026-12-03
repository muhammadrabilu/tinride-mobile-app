package com.tinride.core.di

import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration
import org.koin.ksp.generated.module
import org.koin.mp.KoinPlatformTools

/** Android: from the Application class. iOS: from the AppDelegate (initKoinIfNeeded). */
fun initKoin(configuration: KoinAppDeclaration? = null) {
    startKoin {
        configuration?.invoke(this)
        modules(AppModule().module)
    }
}

// Safe to call repeatedly: an iOS app extension can reuse one process, and starting Koin twice throws
fun initKoinIfNeeded() {
    if (KoinPlatformTools.defaultContext().getOrNull() == null) initKoin()
}
