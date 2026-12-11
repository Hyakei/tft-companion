package com.hyakei.tftcompanion.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyakei.tftcompanion.data.model.Comp
import com.hyakei.tftcompanion.data.model.Item
import com.hyakei.tftcompanion.data.model.CompUnit
import com.hyakei.tftcompanion.ui.components.CardTitle
import com.hyakei.tftcompanion.ui.components.DetailCard
import com.hyakei.tftcompanion.ui.components.HexBoard
import com.hyakei.tftcompanion.ui.components.HexPortrait
import com.hyakei.tftcompanion.ui.components.TftImage
import com.hyakei.tftcompanion.ui.components.hexWidth
import com.hyakei.tftcompanion.ui.theme.TftColors

/**
 * Full-screen comp detail modal, TFTAcademy order top to bottom:
 * action bar, hero banner, augments, tips, units strip, early units,
 * positioning board, flex units, stage-by-stage cards.
 */
@Composable
fun CompDetailScreen(
    comp: Comp,
    allComps: List<Comp>,
    itemsById: Map<String, Item>,
    state: TierListState,
    onSelectComp: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val carry = comp.carry()
    val variations = remember(allComps, carry.name) {
        allComps.filter { it.carry().name == carry.name }
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(TftColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ActionBar(
            comp = comp,
            variations = variations,
            onSelectComp = onSelectComp,
            onClose = onClose
        )
        HeroBanner(comp = comp, itemsById = itemsById)
        AugmentsCard(comp = comp)
        GeneralTipsCard(comp = comp)
        UnitsStripCard(
            title = "Comp Units",
            units = comp.units,
            itemsById = itemsById,
            showItems = true
        )
        if (comp.earlyUnits.isNotEmpty()) {
            UnitsStripCard(
                title = "Early Units",
                units = comp.earlyUnits,
                itemsById = itemsById,
                showItems = false
            )
        }
        DetailCard {
            CardTitle("Positioning")
            Spacer(modifier = Modifier.height(10.dp))
            HexBoard(
                units = comp.units,
                itemsById = itemsById,
                showNames = state.showNames,
                onShowNamesChange = { state.showNames = it }
            )
        }
        if (comp.flexUnits.isNotEmpty()) {
            UnitsStripCard(
                title = "Flex Units & Alt Builds",
                units = comp.flexUnits,
                itemsById = itemsById,
                showItems = true
            )
        }
        StageCards(comp = comp)
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun ActionBar(
    comp: Comp,
    variations: List<Comp>,
    onSelectComp: (String) -> Unit,
    onClose: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(TftColors.Surface)
                    .border(1.dp, TftColors.Gold, RoundedCornerShape(999.dp))
                    .clickable { menuOpen = true }
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "[${comp.tier.name}]",
                    color = TftColors.tier(comp.tier),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = comp.name,
                    color = TftColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = "Comp variations",
                    tint = TftColors.Gold,
                    modifier = Modifier.size(18.dp)
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                variations.forEach { variation ->
                    DropdownMenuItem(
                        text = { Text("[${variation.tier.name}] ${variation.name}") },
                        onClick = {
                            onSelectComp(variation.id)
                            menuOpen = false
                        }
                    )
                }
            }
        }
        RoundAction(icon = Icons.Filled.Share, description = "Share") {
            clipboard.setText(
                AnnotatedString("https://tftacademy.com/tierlist/comps/${comp.id}")
            )
        }
        RoundAction(icon = Icons.Filled.OpenInNew, description = "Open") {
            clipboard.setText(
                AnnotatedString("https://tftacademy.com/tierlist/comps/${comp.id}")
            )
        }
        RoundAction(icon = Icons.Filled.ContentCopy, description = "Copy team code") {
            comp.teamCode?.let { clipboard.setText(AnnotatedString(it)) }
        }
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(TftColors.Gold)
                .clickable { onClose() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Close",
                tint = Color.Black,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun RoundAction(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(TftColors.Surface)
            .border(1.dp, TftColors.Border, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = TftColors.Gold,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun HeroBanner(comp: Comp, itemsById: Map<String, Item>) {
    val tierColor = TftColors.tier(comp.tier)
    val carry = comp.carry()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.verticalGradient(
                    listOf(tierColor.copy(alpha = 0.28f), TftColors.Surface)
                )
            )
            .border(1.dp, TftColors.Border, RoundedCornerShape(12.dp))
            .padding(vertical = 20.dp, horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = comp.tier.name,
            color = tierColor.copy(alpha = 0.16f),
            fontSize = 190.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = 18.dp)
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            HexPortrait(
                unit = carry,
                itemsById = itemsById,
                height = 132.dp,
                showStars = true,
                showItems = true
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = comp.name,
                color = TftColors.TextPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Text(
                text = "${carry.cost}-COST ${comp.playstyle.uppercase()}",
                color = Color(0xFFF97316),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
            if (comp.traits.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .padding(top = 14.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    comp.traits.take(6).forEach { trait ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.Black.copy(alpha = 0.55f))
                                .border(1.dp, TftColors.Border, RoundedCornerShape(999.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = trait.name.take(1).uppercase(),
                                color = TftColors.Gold,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = trait.count.toString(),
                                color = TftColors.TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = trait.name,
                                color = TftColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AugmentsCard(comp: Comp) {
    val augment = augmentCatalog.firstOrNull { it.name == comp.requiredAugment }
    DetailCard {
        CardTitle("Augments")
        Spacer(modifier = Modifier.height(12.dp))
        if (augment != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TftImage(
                    image = augment.image,
                    contentDescription = augment.name,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, TftColors.Gold, RoundedCornerShape(8.dp))
                        .background(TftColors.Background)
                )
                Column {
                    Text(
                        text = augment.name,
                        color = TftColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Required · ${augment.rarity}",
                        color = TftColors.Gold,
                        fontSize = 12.sp
                    )
                }
            }
        } else if (comp.augmentPriority.isNotEmpty()) {
            comp.augmentPriority.forEach { name ->
                Text(text = "• $name", color = TftColors.TextPrimary, fontSize = 14.sp)
            }
        } else {
            Text(
                text = "No required augment — pick by priority below.",
                color = TftColors.TextSecondary,
                fontSize = 14.sp
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = TftColors.Border)
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf("Econ", "Items", "Combat").forEachIndexed { index, label ->
                if (index > 0) {
                    Text(
                        text = "  →  ",
                        color = TftColors.Gold,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = label,
                    color = TftColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun GeneralTipsCard(comp: Comp) {
    val tip = comp.gameplan.firstOrNull() ?: return
    DetailCard {
        Text(
            text = "General Tips",
            color = TftColors.TextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = tip.substringAfter(": ", tip),
            color = TftColors.TextSecondary,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** One full row of small hexagons; height shrinks so no unit is cut off. */
@Composable
private fun UnitsStripCard(
    title: String,
    units: List<CompUnit>,
    itemsById: Map<String, Item>,
    showItems: Boolean
) {
    DetailCard {
        CardTitle(title)
        Spacer(modifier = Modifier.height(12.dp))
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val count = units.size.coerceAtLeast(1)
            val gap = 6.dp
            val hexH = ((maxWidth - gap * (count - 1)) / count) / 0.866f
            val height = hexH.coerceIn(44.dp, 84.dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.Top
            ) {
                units.forEachIndexed { index, unit ->
                    if (index > 0 && unit.items.isEmpty() && showItems) {
                        // separator before add-on units without items
                    }
                    HexPortrait(
                        unit = unit,
                        itemsById = itemsById,
                        height = height,
                        showStars = true,
                        showItems = showItems,
                        showName = true,
                        modifier = Modifier.width(hexWidth(height))
                    )
                }
            }
        }
    }
}

@Composable
private fun StageCards(comp: Comp) {
    if (comp.gameplan.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CardTitle("Stage by Stage")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            comp.gameplan.forEach { bullet ->
                val heading = bullet.substringBefore(": ", "Guide")
                val body = bullet.substringAfter(": ", bullet)
                Column(
                    modifier = Modifier
                        .width(272.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(TftColors.Surface)
                        .border(1.dp, TftColors.Border, RoundedCornerShape(12.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = heading,
                        color = TftColors.Gold,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = body,
                        color = TftColors.TextSecondary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                }
            }
        }
    }
}
