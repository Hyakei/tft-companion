package com.hyakei.tftcompanion.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyakei.tftcompanion.data.model.Comp
import com.hyakei.tftcompanion.data.model.Item
import com.hyakei.tftcompanion.ui.components.HexPortrait
import com.hyakei.tftcompanion.ui.components.TftImage
import com.hyakei.tftcompanion.ui.components.TierBox
import com.hyakei.tftcompanion.ui.theme.TftColors

// ---------------------------------------------------------------- Comps tab

@Composable
fun CompsTab(
    comps: List<Comp>,
    itemsById: Map<String, Item>,
    state: TierListState,
    modifier: Modifier = Modifier
) {
    val grouped = remember(comps) { comps.byTier() }
    if (grouped.isEmpty()) {
        Text(
            text = "No comps match the current filters.",
            color = TftColors.TextSecondary,
            modifier = modifier.padding(16.dp)
        )
        return
    }
    LazyColumn(
        state = state.listState,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = modifier.fillMaxSize()
    ) {
        items(grouped.entries.toList(), key = { it.key }) { (tier, tierComps) ->
            TierBox(tier = tier) {
                if (state.viewMode == CompViewMode.Grid) {
                    CompHexGrid(
                        comps = tierComps,
                        itemsById = itemsById,
                        onOpen = { state.selectedCompId = it }
                    )
                } else {
                    CompListRows(
                        comps = tierComps,
                        itemsById = itemsById,
                        onOpen = { state.selectedCompId = it }
                    )
                }
            }
        }
    }
}

/** 3-column grid of big carry hexagons inside the tier box. */
@Composable
private fun CompHexGrid(
    comps: List<Comp>,
    itemsById: Map<String, Item>,
    onOpen: (String) -> Unit
) {
    Column(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        comps.chunked(3).forEach { rowComps ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                rowComps.forEach { comp ->
                    val carry = comp.carry()
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpen(comp.id) }
                    ) {
                        HexPortrait(
                            unit = carry,
                            itemsById = itemsById,
                            height = 104.dp,
                            topBadge = if (comp.tier == com.hyakei.tftcompanion.data.model.Tier.X) "X" else null,
                            topBadgeColor = TftColors.tier(comp.tier),
                            bottomBadge = comp.traits.firstOrNull()
                                ?.name?.take(1)?.uppercase()
                        )
                        Text(
                            text = comp.name,
                            color = TftColors.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                        Text(
                            text = comp.playstyle,
                            color = TftColors.TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    }
                }
                repeat(3 - rowComps.size) { Box(modifier = Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun CompListRows(
    comps: List<Comp>,
    itemsById: Map<String, Item>,
    onOpen: (String) -> Unit
) {
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        comps.forEach { comp ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpen(comp.id) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                HexPortrait(
                    unit = comp.carry(),
                    itemsById = itemsById,
                    height = 62.dp,
                    topBadge = if (comp.tier == com.hyakei.tftcompanion.data.model.Tier.X) "X" else null,
                    topBadgeColor = TftColors.tier(comp.tier)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = comp.name,
                        color = TftColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = comp.playstyle,
                        color = TftColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
                Text(
                    text = "›",
                    color = TftColors.Gold,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Items tab

@Composable
fun ItemsTab(
    comps: List<Comp>,
    items: List<Item>,
    modifier: Modifier = Modifier
) {
    val grouped = remember(comps, items) { itemTiers(comps, items) }
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = modifier.fillMaxSize()
    ) {
        items(grouped.entries.toList(), key = { it.key }) { (tier, tierItems) ->
            TierBox(tier = tier, headerBadge = true) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    tierItems.chunked(4).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            rowItems.forEach { item ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    TftImage(
                                        image = item.image,
                                        contentDescription = item.name,
                                        modifier = Modifier
                                            .size(58.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(
                                                1.dp,
                                                TftColors.Border,
                                                RoundedCornerShape(8.dp)
                                            )
                                            .background(TftColors.Background)
                                    )
                                    Text(
                                        text = item.name,
                                        color = TftColors.TextSecondary,
                                        fontSize = 10.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(top = 5.dp)
                                    )
                                }
                            }
                            repeat(4 - rowItems.size) { Box(modifier = Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------- Augments tab

@Composable
fun AugmentsTab(
    state: TierListState,
    modifier: Modifier = Modifier
) {
    val rarities = listOf("Silver", "Gold", "Prismatic")
    val rarityColor = mapOf(
        "Silver" to Color(0xFFC0C0C0),
        "Gold" to TftColors.Gold,
        "Prismatic" to Color(0xFF22D3EE)
    )
    val visible = augmentCatalog.filter { it.rarity == state.augmentRarity }
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            rarities.forEach { rarity ->
                val active = state.augmentRarity == rarity
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (active) TftColors.Gold else TftColors.Surface)
                        .border(
                            1.dp,
                            if (active) TftColors.Gold else TftColors.Border,
                            RoundedCornerShape(999.dp)
                        )
                        .clickable { state.augmentRarity = rarity }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = rarity,
                        color = if (active) Color.Black else rarityColor[rarity] ?: TftColors.Gold,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(TftColors.Surface)
                        .border(
                            1.dp,
                            rarityColor[state.augmentRarity] ?: TftColors.Border,
                            RoundedCornerShape(12.dp)
                        )
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (visible.isEmpty()) {
                        Text(
                            text = "No ${state.augmentRarity} augments in the current data yet.",
                            color = TftColors.TextSecondary,
                            fontSize = 14.sp
                        )
                    }
                    visible.chunked(4).forEach { rowAugments ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            rowAugments.forEach { augment ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    TftImage(
                                        image = augment.image,
                                        contentDescription = augment.name,
                                        modifier = Modifier
                                            .size(58.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(
                                                1.dp,
                                                TftColors.Border,
                                                RoundedCornerShape(8.dp)
                                            )
                                            .background(TftColors.Background)
                                    )
                                    Text(
                                        text = augment.name,
                                        color = TftColors.TextPrimary,
                                        fontSize = 11.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(top = 5.dp)
                                    )
                                }
                            }
                            repeat(4 - rowAugments.size) {
                                Box(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ BIS tab

@Composable
fun BisTab(
    comps: List<Comp>,
    itemsById: Map<String, Item>,
    state: TierListState,
    modifier: Modifier = Modifier
) {
    val grouped = remember(comps) { bisByCost(comps) }
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Best in Slot by champion cost",
                color = TftColors.TextSecondary,
                fontSize = 13.sp,
                modifier = Modifier.weight(1f)
            )
            Text(text = "Names", color = TftColors.TextPrimary, fontSize = 14.sp)
            Switch(
                checked = state.showNames,
                onCheckedChange = { state.showNames = it },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.Black,
                    checkedTrackColor = TftColors.Gold,
                    uncheckedThumbColor = TftColors.TextSecondary,
                    uncheckedTrackColor = TftColors.Border
                ),
                modifier = Modifier.padding(start = 8.dp)
            )
        }
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(grouped.entries.toList(), key = { it.key }) { (cost, entries) ->
                val costColor = TftColors.cost(cost)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(costColor.copy(alpha = 0.10f))
                        .border(1.dp, costColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "$cost-COST",
                        color = costColor,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                    entries.chunked(4).forEach { rowEntries ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            rowEntries.forEach { entry ->
                                Box(modifier = Modifier.weight(1f)) {
                                    HexPortrait(
                                        unit = entry.unit,
                                        itemsById = itemsById,
                                        height = 84.dp,
                                        showItems = true,
                                        showName = state.showNames,
                                        modifier = Modifier.align(Alignment.Center)
                                    )
                                }
                            }
                            repeat(4 - rowEntries.size) { Box(modifier = Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
    }
}
