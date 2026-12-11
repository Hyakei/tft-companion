package com.hyakei.tftcompanion.data.sync

import android.content.Context
import com.hyakei.tftcompanion.data.local.CompEntity
import com.hyakei.tftcompanion.data.local.ItemEntity
import com.hyakei.tftcompanion.data.local.SyncMetaEntity
import com.hyakei.tftcompanion.data.local.SyncMetaKeys
import com.hyakei.tftcompanion.data.local.TftDao
import com.hyakei.tftcompanion.data.local.TftDatabase
import com.hyakei.tftcompanion.data.model.Comp
import com.hyakei.tftcompanion.data.model.CompDataset
import com.hyakei.tftcompanion.data.model.Item
import com.hyakei.tftcompanion.data.model.ItemDataset
import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class MetaState(
    val comps: List<Comp> = emptyList(),
    val items: List<Item> = emptyList(),
    val setVersion: String = "19",
    val patch: String = "",
    val updatedAt: String = ""
)

/**
 * Single source of truth for meta data: Room first (offline), seeded from
 * bundled assets on first launch, refreshed by [SyncManager] when the
 * remote manifest hashes change.
 */
class MetaRepository(
    private val context: Context,
    private val database: TftDatabase = TftDatabase.get(context),
    private val dao: TftDao = database.dao()
) {
    private val json = Json { ignoreUnknownKeys = true }

    val comps: Flow<List<Comp>> = dao.observeComps().map { rows ->
        rows.mapNotNull { row ->
            runCatching { json.decodeFromString<Comp>(row.payloadJson) }.getOrNull()
        }
    }

    val items: Flow<List<Item>> = dao.observeItems().map { rows ->
        rows.map { Item(it.id, it.name, it.image, it.isComponent) }
    }

    suspend fun metaValue(key: String): String? = dao.metaValue(key)

    /** First-launch seed from bundled pipeline output in assets. */
    suspend fun seedIfEmpty() {
        if (dao.compCount() > 0) return
        val compsText = context.assets.open("comps.min.json")
            .bufferedReader().use { it.readText() }
        val itemsText = context.assets.open("items.min.json")
            .bufferedReader().use { it.readText() }
        val comps = json.decodeFromString<CompDataset>(compsText)
        val items = json.decodeFromString<ItemDataset>(itemsText)
        database.withTransaction {
            storeComps(comps)
            storeItems(items)
        }
    }

    suspend fun storeComps(dataset: CompDataset) {
        dao.replaceComps(
            dataset.comps.mapIndexed { index, comp ->
                CompEntity(
                    id = comp.id,
                    name = comp.name,
                    tier = comp.tier.name,
                    playstyle = comp.playstyle,
                    sortIndex = index,
                    payloadJson = json.encodeToString(comp)
                )
            }
        )
        dao.insertMeta(
            listOf(
                SyncMetaEntity(SyncMetaKeys.SET_VERSION, dataset.setVersion),
                SyncMetaEntity(SyncMetaKeys.PATCH, dataset.patch)
            )
        )
    }

    suspend fun storeItems(dataset: ItemDataset) {
        dao.replaceItems(
            dataset.items.map { ItemEntity(it.id, it.name, it.image, it.isComponent) }
        )
    }

    /**
     * Apply a downloaded sync atomically: comps, items and sync metadata
     * commit together inside one Room transaction, so an interruption
     * (process death, crash) mid-sync can never leave new comps paired
     * with old items or hashes that claim data Room does not hold.
     */
    suspend fun applySync(
        comps: CompDataset?,
        items: ItemDataset?,
        updatedAt: String,
        compsSha256: String,
        itemsSha256: String,
        lastSyncAt: String
    ) {
        database.withTransaction {
            if (comps != null) storeComps(comps)
            if (items != null) storeItems(items)
            storeSyncMeta(updatedAt, compsSha256, itemsSha256, lastSyncAt)
        }
    }

    suspend fun storeSyncMeta(
        updatedAt: String,
        compsSha256: String,
        itemsSha256: String,
        lastSyncAt: String
    ) {
        dao.insertMeta(
            listOf(
                SyncMetaEntity(SyncMetaKeys.UPDATED_AT, updatedAt),
                SyncMetaEntity(SyncMetaKeys.COMPS_SHA256, compsSha256),
                SyncMetaEntity(SyncMetaKeys.ITEMS_SHA256, itemsSha256),
                SyncMetaEntity(SyncMetaKeys.LAST_SYNC_AT, lastSyncAt)
            )
        )
    }
}
