package com.tinride.core.di

import com.tinride.core.location.LocationSource

import androidx.room.RoomDatabase
import com.tinride.core.util.AppVault
import com.tinride.data.local.db.AppDatabase
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single
import org.koin.core.scope.Scope

/** What each platform provides itself (NativeModule.android.kt, NativeModule.ios.kt). */
@Module
expect class NativeModule() {
    @Single
    fun providesContextWrapper(scope: Scope): ContextWrapper

    @Factory
    fun provideVault(contextWrapper: ContextWrapper): AppVault

    @Single
    fun provideDatabaseBuilder(contextWrapper: ContextWrapper): RoomDatabase.Builder<AppDatabase>

    @Single
    fun provideLocationSource(contextWrapper: ContextWrapper): LocationSource
}

/** The Android Context; nothing on iOS. */
expect class ContextWrapper
