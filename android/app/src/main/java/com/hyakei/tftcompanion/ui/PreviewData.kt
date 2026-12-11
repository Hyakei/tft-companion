package com.hyakei.tftcompanion.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import com.hyakei.tftcompanion.data.model.Comp
import com.hyakei.tftcompanion.data.model.Item
import com.hyakei.tftcompanion.data.model.ItemRef
import com.hyakei.tftcompanion.data.model.Tier
import com.hyakei.tftcompanion.data.model.TraitRef
import com.hyakei.tftcompanion.data.model.CompUnit
import com.hyakei.tftcompanion.ui.theme.TftCompanionTheme

private val previewItems = listOf(
    Item("DA_SpearOfShojin", "Spear Of Shojin", "items/DA_SpearOfShojin.webp"),
    Item("DA_RabadonsDeathcap", "Rabadons Deathcap", "items/DA_RabadonsDeathcap.webp"),
    Item("DA_JeweledGauntlet", "Jeweled Gauntlet", "items/DA_JeweledGauntlet.webp")
)

private val previewComp = Comp(
    id = "preview-ahri",
    name = "Ahri Alune",
    tier = Tier.A,
    playstyle = "Fast 8",
    units = listOf(
        CompUnit("garen", "Garen", cost = 4, star = 2, image = "units/DA_Garen19.webp", cellIndex = 4),
        CompUnit(
            "ahri", "Ahri", cost = 4, star = 3, image = "units/DA_Ahri19.webp",
            items = listOf(
                ItemRef("DA_SpearOfShojin"),
                ItemRef("DA_RabadonsDeathcap"),
                ItemRef("DA_JeweledGauntlet")
            ),
            cellIndex = 27
        ),
        CompUnit("alune", "Alune", cost = 4, star = 2, image = "units/DA_Alune19.webp", cellIndex = 25)
    ),
    traits = listOf(TraitRef("K/DA", 2), TraitRef("Prodigy", 2)),
    carouselPriority = listOf(ItemRef("DA_JeweledGauntlet"), ItemRef("DA_SpearOfShojin")),
    gameplan = listOf("Stage 2: Open with any upgraded AP opener and slam items for Ahri.")
)

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun AcademyPreview() {
    TftCompanionTheme {
        val state = remember { TierListState() }
        AcademyApp(
            comps = listOf(previewComp),
            items = previewItems,
            state = state,
            patchLabel = "Patch 19.1b",
            updatedLabel = "Updated recently"
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun CompDetailPreview() {
    TftCompanionTheme {
        val state = remember { TierListState() }
        CompDetailScreen(
            comp = previewComp,
            allComps = listOf(previewComp),
            itemsById = previewItems.associateBy { it.id },
            state = state,
            onSelectComp = {},
            onClose = {}
        )
    }
}
