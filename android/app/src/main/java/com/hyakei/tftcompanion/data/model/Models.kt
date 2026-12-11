package com.hyakei.tftcompanion.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Kotlin mirror of the pipeline schema
 * (pipeline/src/tft_pipeline/validators/models.py). Field names match the
 * exported JSON exactly; the pipeline is the side that validates domains
 * (tier S|A|B|C|X, star 1..3, cell_index 0..27, max 3 items per unit).
 */

@Serializable
enum class Tier {
    @SerialName("S") S,
    @SerialName("A") A,
    @SerialName("B") B,
    @SerialName("C") C,
    @SerialName("X") X
}

@Serializable
data class ItemRef(
    @SerialName("item_id") val itemId: String
)

@Serializable
data class Item(
    val id: String,
    val name: String,
    /** Relative asset path ("items/DA_SpearOfShojin.webp") or absolute URL. */
    val image: String,
    @SerialName("is_component") val isComponent: Boolean = false
)

@Serializable
data class CompUnit(
    @SerialName("champion_id") val championId: String,
    val name: String,
    /** Shop cost 1..5; 0 and 6..7 are special/unlock units in current sets. */
    val cost: Int,
    val star: Int = 2,
    /** Relative asset path ("units/DA_Ahri19.webp") or absolute URL. */
    val image: String,
    val items: List<ItemRef> = emptyList(),
    /** Row-major board cell, 0..27 on the 4x7 board; null off-board. */
    @SerialName("cell_index") val cellIndex: Int? = null
)

@Serializable
data class TraitRef(
    val name: String,
    val count: Int
)

@Serializable
data class Unlock(
    @SerialName("champion_name") val championName: String,
    val condition: String
)

@Serializable
data class Comp(
    val id: String,
    val name: String,
    val tier: Tier,
    val playstyle: String,
    val units: List<CompUnit>,
    @SerialName("early_units") val earlyUnits: List<CompUnit> = emptyList(),
    @SerialName("flex_units") val flexUnits: List<CompUnit> = emptyList(),
    val traits: List<TraitRef> = emptyList(),
    @SerialName("carousel_priority") val carouselPriority: List<ItemRef> = emptyList(),
    @SerialName("augment_priority") val augmentPriority: List<String> = emptyList(),
    @SerialName("required_augment") val requiredAugment: String? = null,
    val gameplan: List<String> = emptyList(),
    val unlocks: List<Unlock> = emptyList(),
    @SerialName("team_code") val teamCode: String? = null
)

@Serializable
data class CompDataset(
    @SerialName("set_version") val setVersion: String,
    val patch: String,
    val comps: List<Comp>
)

@Serializable
data class ItemDataset(
    @SerialName("set_version") val setVersion: String,
    val patch: String,
    val items: List<Item>
)

@Serializable
data class ManifestFile(
    val path: String,
    val sha256: String,
    val bytes: Long,
    val count: Int
)

@Serializable
data class Manifest(
    @SerialName("set_version") val setVersion: String,
    val patch: String,
    @SerialName("updated_at") val updatedAt: String,
    val files: Map<String, ManifestFile>
)
