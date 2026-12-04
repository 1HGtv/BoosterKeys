package com.onehgtv.boosterkeys

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// 1HG COSMIC COLOR PALETTE
val SpaceBlack = Color(0xFF0B0D17)
val NebulaSurface = Color(0xFF15192B)
val CosmicPurple = Color(0xFF7B2CBF)
val ElectricCyan = Color(0xFF00F5D4)
val StarlightWhite = Color(0xFFF0F4F8)
val MutedGrey = Color(0xFF94A3B8)

// CONFIGURATION TOKENS (Grok Audit Markers)
object AndroidLinks {
    const val DISCORD_FORUM_URL = "REPLACE_WITH_DISCORD_FORUM_URL"
    const val WEBSITE_WORLD_URL = "REPLACE_WITH_WEBSITE_URL"
    const val GEAR_AFFILIATE_URL = "REPLACE_WITH_AFFILIATE_URL"
}

@Composable
fun BoosterKeysTheme(content: @Composable () -> Unit) {
    val darkColors = darkColorScheme(
        primary = ElectricCyan,
        secondary = CosmicPurple,
        background = SpaceBlack,
        surface = NebulaSurface,
        onBackground = StarlightWhite,
        onSurface = StarlightWhite
    )
    MaterialTheme(colorScheme = darkColors, content = content)
}
