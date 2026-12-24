package com.tinride.core.di

import com.tinride.core.location.IosLocationSource
import com.tinride.core.location.LocationSource

import androidx.room.Room
import androidx.room.RoomDatabase
import com.tinride.core.util.AppVault
import com.tinride.core.util.IOSAppVault
import com.tinride.data.local.db.AppDatabase
import kotlinx.cinterop.ExperimentalForeignApi
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single
import org.koin.core.scope.Scope
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

@Module
actual class NativeModule {
    @Single
    actual fun providesContextWrapper(scope: Scope): ContextWrapper = ContextWrapper()

    @Factory
    actual fun provideVault(contextWrapper: ContextWrapper): AppVault = IOSAppVault()

    // In the app's Documents folder. An app extension that must read it too needs the App Group container instead.
    @OptIn(ExperimentalForeignApi::class)
    @Single
    actual fun provideDatabaseBuilder(contextWrapper: ContextWrapper): RoomDatabase.Builder<AppDatabase> {
        val documents = NSFileManager.defaultManager.URLForDirectory(
            directory = NSDocumentDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = true,
            error = null,
        )
        val path = requireNotNull(documents?.path) { "No Documents folder" } + "/tinride.db"
        return Room.databaseBuilder<AppDatabase>(name = path)
    }

    @Single
    actual fun provideLocationSource(contextWrapper: ContextWrapper): LocationSource = IosLocationSource()
}

actual class ContextWrapper
