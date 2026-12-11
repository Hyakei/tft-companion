package com.hyakei.tftcompanion.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * Room storage for the synced meta datasets.
 *
 * Comps keep indexed columns (tier/playstyle/name) for queries plus the
 * full serialized payload, so schema additions in the pipeline JSON do not
 * need a database migration. Items are stored fully normalized. Sync
 * metadata (manifest hashes, patch, timestamps) lives in key/value rows.
 */

@Entity(tableName = "comps")
data class CompEntity(
    @PrimaryKey val id: String,
    val name: String,
    val tier: String,
    val playstyle: String,
    val sortIndex: Int,
    val payloadJson: String
)

@Entity(tableName = "items")
data class ItemEntity(
    @PrimaryKey val id: String,
    val name: String,
    val image: String,
    val isComponent: Boolean
)

@Entity(tableName = "sync_meta")
data class SyncMetaEntity(
    @PrimaryKey val key: String,
    val value: String
)

@Dao
interface TftDao {
    @Query("SELECT * FROM comps ORDER BY sortIndex ASC")
    fun observeComps(): Flow<List<CompEntity>>

    @Query("SELECT * FROM items ORDER BY name ASC")
    fun observeItems(): Flow<List<ItemEntity>>

    @Query("SELECT COUNT(*) FROM comps")
    suspend fun compCount(): Int

    @Query("SELECT value FROM sync_meta WHERE key = :key")
    suspend fun metaValue(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComps(comps: List<CompEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<ItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeta(meta: List<SyncMetaEntity>)

    @Query("DELETE FROM comps")
    suspend fun clearComps()

    @Query("DELETE FROM items")
    suspend fun clearItems()

    @Transaction
    suspend fun replaceComps(comps: List<CompEntity>) {
        clearComps()
        insertComps(comps)
    }

    @Transaction
    suspend fun replaceItems(items: List<ItemEntity>) {
        clearItems()
        insertItems(items)
    }
}

@Database(
    entities = [CompEntity::class, ItemEntity::class, SyncMetaEntity::class],
    version = 1,
    exportSchema = false
)
abstract class TftDatabase : RoomDatabase() {
    abstract fun dao(): TftDao

    companion object {
        @Volatile
        private var instance: TftDatabase? = null

        fun get(context: Context): TftDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    TftDatabase::class.java,
                    "tft-companion.db"
                ).build().also { instance = it }
            }
    }
}

object SyncMetaKeys {
    const val SET_VERSION = "set_version"
    const val PATCH = "patch"
    const val UPDATED_AT = "updated_at"
    const val COMPS_SHA256 = "comps_sha256"
    const val ITEMS_SHA256 = "items_sha256"
    const val LAST_SYNC_AT = "last_sync_at"
}
