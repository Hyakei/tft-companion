package com.hyakei.tftcompanion.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyakei.tftcompanion.data.model.Comp
import com.hyakei.tftcompanion.data.model.Item
import com.hyakei.tftcompanion.ui.components.HexagonShape
import com.hyakei.tftcompanion.ui.theme.TftColors

/**
 * TFTAcademy-style shell: black header with gold hex logo, meta pills,
 * COMPS ▶ TIERLIST title, 4 pill tabs, filter pill bar, list/grid toggle.
 * The same composable renders full-screen now and in the Stage 4 overlay.
 */
@Composable
fun AcademyApp(
    comps: List<Comp>,
    items: List<Item>,
    state: TierListState,
    patchLabel: String,
    updatedLabel: String,
    modifier: Modifier = Modifier,
    onSearchFocusChanged: (Boolean) -> Unit = {}
) {
    val itemsById = remember(items) { items.associateBy { it.id } }
    val selectedComp = comps.firstOrNull { it.id == state.selectedCompId }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TftColors.Background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Header(patchLabel = patchLabel, updatedLabel = updatedLabel, activeTab = state.activeTab)
            TabRow(state = state)
            FilterBar(comps = comps, state = state, onSearchFocusChanged = onSearchFocusChanged)
            when (state.activeTab) {
                AcademyTab.Comps -> CompsTab(
                    comps = state.filter(comps),
                    itemsById = itemsById,
                    state = state,
                    modifier = Modifier.weight(1f)
                )
                AcademyTab.Items -> ItemsTab(
                    comps = comps,
                    items = items,
                    modifier = Modifier.weight(1f)
                )
                AcademyTab.Augments -> AugmentsTab(
                    state = state,
                    modifier = Modifier.weight(1f)
                )
                AcademyTab.Bis -> BisTab(
                    comps = comps,
                    itemsById = itemsById,
                    state = state,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        if (selectedComp != null) {
            CompDetailScreen(
                comp = selectedComp,
                allComps = comps,
                itemsById = itemsById,
                state = state,
                onSelectComp = { state.selectedCompId = it },
                onClose = { state.selectedCompId = null }
            )
        }
    }
}

@Composable
private fun Header(patchLabel: String, updatedLabel: String, activeTab: AcademyTab) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 30.dp, height = 34.dp)
                    .clip(HexagonShape)
                    .background(TftColors.Gold),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "T",
                    color = Color.Black,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Text(
                text = "TFTAcademy",
                color = TftColors.TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.weight(1f))
            MetaPill(patchLabel)
            MetaPill(updatedLabel)
        }
        Text(
            text = when (activeTab) {
                AcademyTab.Comps -> "COMPS ▶ TIERLIST"
                AcademyTab.Items -> "ITEMS ▶ TIERLIST"
                AcademyTab.Augments -> "AUGMENTS ▶ TIERLIST"
                AcademyTab.Bis -> "BIS ▶ CHAMPIONS"
            },
            color = TftColors.TextPrimary,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.5.sp
        )
    }
}

@Composable
private fun MetaPill(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(TftColors.Surface)
            .border(1.dp, TftColors.Border, RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(text = text, color = TftColors.TextSecondary, fontSize = 12.sp)
    }
}

@Composable
private fun TabRow(state: TierListState) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        AcademyTab.entries.forEach { tab ->
            val active = state.activeTab == tab
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (active) TftColors.Gold else Color.Transparent)
                    .clickable { state.activeTab = tab }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = if (tab == AcademyTab.Bis) "BIS" else tab.name,
                    color = if (active) Color.Black else TftColors.TextSecondary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        ViewToggle(state = state)
    }
}

@Composable
private fun ViewToggle(state: TierListState) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(TftColors.Surface)
            .border(1.dp, TftColors.Border, RoundedCornerShape(999.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        listOf(
            CompViewMode.List to Icons.AutoMirrored.Filled.List,
            CompViewMode.Grid to Icons.Filled.GridView
        ).forEach { (mode, icon) ->
            val active = state.viewMode == mode
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(if (active) TftColors.Gold else Color.Transparent)
                    .clickable { state.viewMode = mode },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = mode.name,
                    tint = if (active) Color.Black else TftColors.TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun FilterBar(
    comps: List<Comp>,
    state: TierListState,
    onSearchFocusChanged: (Boolean) -> Unit
) {
    var styleMenuOpen by remember { mutableStateOf(false) }
    var setMenuOpen by remember { mutableStateOf(false) }
    val playstyles = remember(comps) { comps.map { it.playstyle }.distinct().sorted() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Search pill with inline query field
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(TftColors.Surface)
                .border(1.dp, TftColors.Border, RoundedCornerShape(999.dp))
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = TftColors.Gold,
                modifier = Modifier.size(18.dp)
            )
            Box {
                if (state.searchQuery.isEmpty()) {
                    Text(text = "Search", color = TftColors.TextSecondary, fontSize = 14.sp)
                }
                BasicTextField(
                    value = state.searchQuery,
                    onValueChange = { state.searchQuery = it },
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(
                        color = TftColors.TextPrimary,
                        fontSize = 14.sp
                    ),
                    modifier = Modifier
                        .width(110.dp)
                        .onFocusChanged { onSearchFocusChanged(it.isFocused) }
                )
            }
        }
        if (state.activeTab == AcademyTab.Comps) Box {
            FilterPill(
                label = state.selectedPlaystyle ?: "Comp Style",
                onClick = { styleMenuOpen = true }
            )
            DropdownMenu(
                expanded = styleMenuOpen,
                onDismissRequest = { styleMenuOpen = false }
            ) {
                DropdownMenuItem(
                    text = { Text("All Styles") },
                    onClick = {
                        state.selectedPlaystyle = null
                        styleMenuOpen = false
                    }
                )
                playstyles.forEach { style ->
                    DropdownMenuItem(
                        text = { Text(style) },
                        onClick = {
                            state.selectedPlaystyle = style
                            styleMenuOpen = false
                        }
                    )
                }
            }
        }
        Box {
            FilterPill(label = "Set 19", onClick = { setMenuOpen = true })
            DropdownMenu(
                expanded = setMenuOpen,
                onDismissRequest = { setMenuOpen = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Set 19") },
                    onClick = { setMenuOpen = false }
                )
            }
        }
    }
    Spacer(modifier = Modifier.height(2.dp))
}

@Composable
private fun FilterPill(label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(TftColors.Surface)
            .border(1.dp, TftColors.Border, RoundedCornerShape(999.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(text = label, color = TftColors.TextPrimary, fontSize = 14.sp)
        Icon(
            imageVector = Icons.Filled.KeyboardArrowDown,
            contentDescription = null,
            tint = TftColors.TextSecondary,
            modifier = Modifier.size(18.dp)
        )
    }
}
