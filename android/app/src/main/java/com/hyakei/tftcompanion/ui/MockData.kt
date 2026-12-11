package com.hyakei.tftcompanion.ui

import com.hyakei.tftcompanion.data.model.Comp
import com.hyakei.tftcompanion.data.model.Item
import com.hyakei.tftcompanion.data.model.Tier
import com.hyakei.tftcompanion.data.model.CompUnit

/**
 * UI-layer mock/derived data for tabs the pipeline does not export yet
 * (item tiers, augment catalog). Stage 3 sync can replace these with real
 * datasets without touching the composables.
 */

data class AugmentEntry(
    val name: String,
    val image: String,
    val rarity: String, // Silver | Gold | Prismatic
    val compName: String
)

/** Required/hero augments present in the live comp data, with bundled icons. */
val augmentCatalog: List<AugmentEntry> = listOf(
    AugmentEntry("Early Learnings", "augments/DA_EarlyLearnings.webp", "Silver", "Kaynarina"),
    AugmentEntry("Lifeguard on Duty", "augments/DA_Renekton19_HeroAugment.webp", "Prismatic", "Lifeguard On Duty Renekton"),
    AugmentEntry("Axe Crescendo", "augments/DA_Olaf19_HeroAugment.webp", "Prismatic", "Axe Crescendo Olaf"),
    AugmentEntry("The Immortal Journey", "augments/DA_Heavenscale19_TheImmortalJourney.webp", "Prismatic", "Gu Feng"),
    AugmentEntry("Dancin' n' Prancin'", "augments/DA_Lillia19_HeroAugment.webp", "Prismatic", "Dancin' n' Prancin' Lillia"),
    AugmentEntry("He's Electric", "augments/DA_Kennen19_HeroAugment.webp", "Prismatic", "He's Electric Kennen"),
    AugmentEntry("Punch Line", "augments/DA_Sett19_HeroAugment.webp", "Prismatic", "Punch Line Sett"),
    AugmentEntry("Bite Marks", "augments/DA_Elise19_HeroAugment.webp", "Prismatic", "Bite Marks Elise"),
    AugmentEntry("Tibbers! I Can't See the Stage", "augments/DA_Annie19_HeroAugment.webp", "Prismatic", "Tibbers I Can't See The Stage Annie")
)

/**
 * Mock item tiers derived from how often an item is built across the live
 * comps (most-built = S). Components are excluded.
 */
fun itemTiers(comps: List<Comp>, items: List<Item>): Map<Tier, List<Item>> {
    val usage = mutableMapOf<String, Int>()
    comps.forEach { comp ->
        comp.units.forEach { unit ->
            unit.items.forEach { usage.merge(it.itemId, 1, Int::plus) }
        }
    }
    val ranked = items
        .filter { !it.isComponent }
        .sortedByDescending { usage[it.id] ?: 0 }
    if (ranked.isEmpty()) return emptyMap()
    val quarter = (ranked.size + 3) / 4
    return listOf(Tier.S, Tier.A, Tier.B, Tier.C)
        .mapIndexed { index, tier ->
            tier to ranked.drop(index * quarter).take(quarter)
        }
        .filter { it.second.isNotEmpty() }
        .toMap()
}

data class BisEntry(val unit: CompUnit, val compName: String)

/**
 * Real BiS sets, deduplicated per champion_id: when a champion appears in
 * several comps with different 3-item builds, only the most popular
 * combination (built in the most comps) is kept, so no champion shows
 * twice in a cost group.
 */
fun bisByCost(comps: List<Comp>): Map<Int, List<BisEntry>> {
    data class Candidate(val entry: BisEntry, val comboKey: List<String>)

    val comboCounts = mutableMapOf<Pair<String, List<String>>, Int>()
    val candidates = mutableListOf<Candidate>()
    comps.forEach { comp ->
        comp.units.filter { it.items.size == 3 }.forEach { unit ->
            val comboKey = unit.items.map { it.itemId }.sorted()
            val key = unit.championId to comboKey
            comboCounts.merge(key, 1, Int::plus)
            candidates += Candidate(BisEntry(unit, comp.name), comboKey)
        }
    }
    val bestPerChampion = candidates
        .groupBy { it.entry.unit.championId }
        .values
        .map { championCandidates ->
            championCandidates.maxBy { candidate ->
                comboCounts[candidate.entry.unit.championId to candidate.comboKey] ?: 0
            }.entry
        }
    return bestPerChampion
        .groupBy { it.unit.cost.coerceIn(1, 5) }
        .toSortedMap()
}
