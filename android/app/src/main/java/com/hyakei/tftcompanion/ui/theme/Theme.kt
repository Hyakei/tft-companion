package com.hyakei.tftcompanion.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.hyakei.tftcompanion.data.model.Tier

/** TFTAcademy mobile palette: pitch black + gold. */
object TftColors {
    val Background = Color(0xFF000000)
    val Surface = Color(0xFF121214)
    val Card = Color(0xFF121214)
    val Border = Color(0xFF262629)
    val Gold = Color(0xFFFACC15)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFA1A1AA)
    val Star = Color(0xFFFACC15)

    fun tier(tier: Tier): Color = when (tier) {
        Tier.S -> Color(0xFFE11D48)
        Tier.A -> Color(0xFFF97316)
        Tier.B -> Color(0xFFEAB308)
        Tier.C -> Color(0xFFA3E635)
        Tier.X -> Color(0xFF22D3EE)
    }

    /** Champion border by shop cost; special costs clamp to 1 / 5. */
    fun cost(cost: Int): Color = when (cost.coerceIn(1, 5)) {
        1 -> Color(0xFF808E9B)
        2 -> Color(0xFF1DD1A1)
        3 -> Color(0xFF2E86DE)
        4 -> Color(0xFF9B59B6)
        else -> Color(0xFFF1C40F)
    }
}

private val TftColorScheme = darkColorScheme(
    primary = TftColors.Gold,
    onPrimary = Color.Black,
    background = TftColors.Background,
    surface = TftColors.Surface,
    surfaceVariant = TftColors.Card,
    onBackground = TftColors.TextPrimary,
    onSurface = TftColors.TextPrimary,
    onSurfaceVariant = TftColors.TextSecondary,
    outline = TftColors.Border
)

@Composable
fun TftCompanionTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TftColorScheme,
        typography = Typography(),
        content = content
    )
}
