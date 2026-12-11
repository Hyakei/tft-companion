package com.hyakei.tftcompanion.overlay

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.hyakei.tftcompanion.ui.TierListState

/**
 * Overlay UI + window state, owned by OverlayService so minimize and
 * portrait/landscape rotation never reset scroll, search, the open comp,
 * or the window geometry.
 *
 * Position is stored as a ratio of the usable screen (xPercent/yPercent)
 * so the window lands in the equivalent spot after rotation; size is
 * stored in pixels and re-clamped to the new bounds.
 */
class OverlayStateHolder {
    val tierListState: TierListState = TierListState()

    var minimized: Boolean by mutableStateOf(false)
    var searchFocused: Boolean by mutableStateOf(false)

    /** Window position as 0..1 ratio of (screen - window) travel. */
    var xPercent: Float by mutableFloatStateOf(0.5f)
    var yPercent: Float by mutableFloatStateOf(0.08f)

    /** Window size in pixels; 0 = not placed yet, manager applies defaults. */
    var widthPx: Int by mutableIntStateOf(0)
    var heightPx: Int by mutableIntStateOf(0)

    /** Bubble position ratio, kept separately from the main window. */
    var bubbleXPercent: Float by mutableFloatStateOf(0.92f)
    var bubbleYPercent: Float by mutableFloatStateOf(0.35f)
}
