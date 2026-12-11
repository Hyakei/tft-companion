package com.hyakei.tftcompanion.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyakei.tftcompanion.data.model.Item
import com.hyakei.tftcompanion.data.model.CompUnit
import com.hyakei.tftcompanion.ui.theme.TftColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

const val BOARD_ROWS = 4
const val BOARD_COLS = 7

/**
 * Positioning board 4x7: pointy-top hexes with odd-row offset, champion
 * portraits clipped inside their hex, gold stars above, item icons below,
 * and the gold "Show names" toggle directly under the board.
 */
@Composable
fun HexBoard(
    units: List<CompUnit>,
    itemsById: Map<String, Item>,
    showNames: Boolean,
    onShowNamesChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val byCell = units.mapNotNull { unit -> unit.cellIndex?.let { it to unit } }.toMap()
    Column(modifier = modifier.fillMaxWidth()) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val density = LocalDensity.current
            val widthPx = with(density) { maxWidth.toPx() }
            val radiusPx = widthPx / ((BOARD_COLS + 0.5f) * sqrt(3f))
            val boardHeight: Dp = with(density) { (radiusPx * 6.5f).toDp() }
            val portraitHeight: Dp = with(density) { (radiusPx * 2f * 0.92f).toDp() }

            fun centerPx(cellIndex: Int): Offset {
                val row = cellIndex / BOARD_COLS
                val col = cellIndex % BOARD_COLS
                val pitchX = sqrt(3f) * radiusPx
                val offsetX = if (row % 2 == 1) pitchX / 2f else 0f
                return Offset(
                    x = pitchX / 2f + offsetX + col * pitchX,
                    y = radiusPx + row * 1.5f * radiusPx
                )
            }

            Box(modifier = Modifier.fillMaxWidth().height(boardHeight)) {
                Canvas(modifier = Modifier.fillMaxWidth().height(boardHeight)) {
                    for (cell in 0 until BOARD_ROWS * BOARD_COLS) {
                        if (byCell.containsKey(cell)) continue
                        val hex = hexPath(centerPx(cell), radiusPx * 0.96f)
                        drawPath(path = hex, color = TftColors.Background)
                        drawPath(
                            path = hex,
                            color = TftColors.Border,
                            style = Stroke(width = 2f)
                        )
                    }
                }
                byCell.forEach { (cell, unit) ->
                    val center = centerPx(cell)
                    val x: Dp = with(density) { center.x.toDp() } - hexWidth(portraitHeight) / 2
                    val y: Dp = with(density) { center.y.toDp() } - portraitHeight / 2 - 13.dp
                    HexPortrait(
                        unit = unit,
                        itemsById = itemsById,
                        height = portraitHeight,
                        showStars = true,
                        showItems = true,
                        showName = showNames,
                        modifier = Modifier.offset(x = x, y = y)
                    )
                }
            }
        }
        Row(
            modifier = Modifier.padding(top = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Show names",
                color = TftColors.TextPrimary,
                fontSize = 14.sp
            )
            Switch(
                checked = showNames,
                onCheckedChange = onShowNamesChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.Black,
                    checkedTrackColor = TftColors.Gold,
                    uncheckedThumbColor = TftColors.TextSecondary,
                    uncheckedTrackColor = TftColors.Border
                ),
                modifier = Modifier.padding(start = 10.dp)
            )
        }
    }
}

private fun hexPath(center: Offset, radius: Float): Path {
    val path = Path()
    for (corner in 0 until 6) {
        val angle = (PI / 180.0) * (60.0 * corner - 90.0)
        val x = center.x + radius * cos(angle).toFloat()
        val y = center.y + radius * sin(angle).toFloat()
        if (corner == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}
