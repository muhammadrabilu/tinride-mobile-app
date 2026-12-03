package com.tinride.data.local.db

import androidx.room.ConstructedBy
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.Upsert
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow

/**
 * The phone's own database (Room, shared by Android and iOS). Each feature adds its @Entity here and its DAO below.
 *
 * Changing an entity: raise DB_VERSION and add a Migration to buildAppDatabase(); the exported schema
 * (composeApp/schemas) shows what changed. Until the first release, fallbackToDestructiveMigration covers it.
 */
@Database(entities = [KeyValue::class], version = DB_VERSION, exportSchema = true)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun keyValueDao(): KeyValueDao
}

const val DB_VERSION = 1

fun RoomDatabase.Builder<AppDatabase>.buildAppDatabase(): AppDatabase =
    setDriver(BundledSQLiteDriver())
        .fallbackToDestructiveMigration(true)
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()

// Room generates the actual for each platform
@Suppress("KotlinNoActualForExpect")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}

/** Small values the app keeps between launches (last sync times, cursors). */
@Entity(tableName = "key_value")
data class KeyValue(
    @PrimaryKey val key: String,
    val value: String,
)

@Dao
interface KeyValueDao {
    @Upsert
    suspend fun put(item: KeyValue)

    @Query("SELECT value FROM key_value WHERE `key` = :key")
    suspend fun get(key: String): String?

    @Query("SELECT value FROM key_value WHERE `key` = :key")
    fun observe(key: String): Flow<String?>

    @Query("DELETE FROM key_value")
    suspend fun clear()
}
