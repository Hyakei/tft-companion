package com.hyakei.tftcompanion.ui

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.hyakei.tftcompanion.data.model.Comp
import com.hyakei.tftcompanion.data.model.Tier
import com.hyakei.tftcompanion.data.model.CompUnit

enum class AcademyTab { Comps, Items, Augments, Bis }

enum class CompViewMode { Grid, List }

/**
 * UI state owned outside the composables so the Stage 4 OverlayStateHolder
 * can hold the same instance across minimize/rotation without scroll,
 * search or the open comp resetting.
 */
class TierListState {
    var activeTab: AcademyTab by mutableStateOf(AcademyTab.Comps)
    var viewMode: CompViewMode by mutableStateOf(CompViewMode.Grid)
    var selectedPlaystyle: String? by mutableStateOf(null) // null = ALL
    var showNames: Boolean by mutableStateOf(true)
    var searchQuery: String by mutableStateOf("")
    var selectedCompId: String? by mutableStateOf(null)
    var augmentRarity: String by mutableStateOf("Prismatic")
    val listState: LazyListState = LazyListState()

    fun filter(comps: List<Comp>): List<Comp> {
        val query = searchQuery.trim().lowercase()
        return comps.filter { comp ->
            (selectedPlaystyle == null || comp.playstyle == selectedPlaystyle) &&
                (query.isEmpty() ||
                    comp.name.lowercase().contains(query) ||
                    comp.units.any { it.name.lowercase().contains(query) })
        }
    }
}

/** Main carry: most items, then highest cost, then highest star. */
fun Comp.carry(): CompUnit =
    units.maxWith(compareBy({ it.items.size }, { it.cost }, { it.star }))

/** Comps grouped by tier, preserving dataset order inside each tier. */
fun List<Comp>.byTier(): Map<Tier, List<Comp>> =
    Tier.entries.associateWith { tier -> filter { it.tier == tier } }
        .filterValues { it.isNotEmpty() }
