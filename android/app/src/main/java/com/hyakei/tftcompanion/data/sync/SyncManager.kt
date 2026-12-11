package com.hyakei.tftcompanion.data.sync

import com.hyakei.tftcompanion.data.local.SyncMetaKeys
import com.hyakei.tftcompanion.data.model.CompDataset
import com.hyakei.tftcompanion.data.model.ItemDataset
import com.hyakei.tftcompanion.data.model.Manifest
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsBytes
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

sealed interface SyncResult {
    data class Updated(val patch: String, val downloaded: List<String>) : SyncResult
    data object UpToDate : SyncResult
    data class Failed(val message: String) : SyncResult
}

/**
 * Manifest-driven sync: download manifest.json, compare sha256 per file
 * with what Room recorded, download only changed datasets, verify their
 * hashes before storing. Any failure leaves the cached data untouched.
 */
class SyncManager(
    private val repository: MetaRepository,
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val client: HttpClient = HttpClient(CIO)
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun sync(): SyncResult = runCatching {
        val manifestResponse = client.get(baseUrl + "manifest.json")
        check(manifestResponse.status.isSuccess()) {
            "manifest HTTP ${manifestResponse.status.value}"
        }
        val manifest = json.decodeFromString<Manifest>(manifestResponse.bodyAsText())
        val downloaded = mutableListOf<String>()

        val compsFile = manifest.files["comps"]
            ?: error("manifest missing comps entry")
        val itemsFile = manifest.files["items"]
            ?: error("manifest missing items entry")

        // Download and verify everything BEFORE touching Room, then apply
        // in a single withTransaction (see MetaRepository.applySync).
        var newComps: CompDataset? = null
        if (repository.metaValue(SyncMetaKeys.COMPS_SHA256) != compsFile.sha256) {
            val bytes = downloadVerified(baseUrl + compsFile.path, compsFile.sha256)
            newComps = json.decodeFromString<CompDataset>(bytes.decodeToString())
            downloaded += compsFile.path
        }
        var newItems: ItemDataset? = null
        if (repository.metaValue(SyncMetaKeys.ITEMS_SHA256) != itemsFile.sha256) {
            val bytes = downloadVerified(baseUrl + itemsFile.path, itemsFile.sha256)
            newItems = json.decodeFromString<ItemDataset>(bytes.decodeToString())
            downloaded += itemsFile.path
        }

        repository.applySync(
            comps = newComps,
            items = newItems,
            updatedAt = manifest.updatedAt,
            compsSha256 = compsFile.sha256,
            itemsSha256 = itemsFile.sha256,
            lastSyncAt = isoNowUtc()
        )
        if (downloaded.isEmpty()) SyncResult.UpToDate
        else SyncResult.Updated(manifest.patch, downloaded)
    }.getOrElse { error ->
        SyncResult.Failed(error.message ?: "sync failed")
    }

    private suspend fun downloadVerified(url: String, expectedSha256: String): ByteArray {
        val response = client.get(url)
        check(response.status.isSuccess()) { "$url HTTP ${response.status.value}" }
        val bytes = response.bodyAsBytes()
        val actual = MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }
        check(actual == expectedSha256) {
            "sha256 mismatch for $url (manifest $expectedSha256, got $actual)"
        }
        return bytes
    }

    /** ISO-8601 UTC without java.time (minSdk 24 has no core library desugaring). */
    private fun isoNowUtc(): String =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
            .apply { timeZone = TimeZone.getTimeZone("UTC") }
            .format(Date())

    companion object {
        /**
         * data-dist/ of the monorepo on GitHub. Point this at the real
         * repo once it is pushed; until then sync fails soft and the
         * bundled seed / Room cache keeps the app fully usable offline.
         */
        const val DEFAULT_BASE_URL =
            "https://raw.githubusercontent.com/Hyakei/tft-companion/main/data-dist/"
    }
}
