package com.tinride.core.di

import com.tinride.core.location.AndroidLocationSource
import com.tinride.core.location.LocationSource

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import com.tinride.core.util.AndroidAppVault
import com.tinride.core.util.AppVault
import com.tinride.data.local.db.AppDatabase
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single
import org.koin.core.scope.Scope

@Module
actual class NativeModule {
    @Single
    actual fun providesContextWrapper(scope: Scope): ContextWrapper = ContextWrapper(scope.get())

    @Factory
    actual fun provideVault(contextWrapper: ContextWrapper): AppVault = AndroidAppVault(contextWrapper.context)

    @Single
    actual fun provideDatabaseBuilder(contextWrapper: ContextWrapper): RoomDatabase.Builder<AppDatabase> {
        val context = contextWrapper.context
        return Room.databaseBuilder<AppDatabase>(context = context, name = context.getDatabasePath("tinride.db").absolutePath)
    }

    @Single
    actual fun provideLocationSource(contextWrapper: ContextWrapper): LocationSource = AndroidLocationSource(contextWrapper.context)
}

actual class ContextWrapper(val context: Context)
