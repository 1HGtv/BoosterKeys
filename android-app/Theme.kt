package com.onehgtv.boosterkeys

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// 1HG COSMIC COLOR PALETTE
val SpaceBlack = Color(0xFF0B0D17)
val NebulaSurface = Color(0xFF15192B)
val NebulaElevated = Color(0xFF1E243D)
val CosmicPurple = Color(0xFF7B2CBF)
val ElectricCyan = Color(0xFF00F5D4)
val StarlightWhite = Color(0xFFF0F4F8)
val MutedGrey = Color(0xFF94A3B8)

// CONFIGURATION TOKENS (Grok Audit Markers)
object AndroidLinks {
    const val WEBSITE_WORLD_URL = "https://1hgsworld.godaddysites.com/"
    const val DISCORD_INVITE_URL = "https://discord.gg/ygQGSN8QTS"
    const val DISCORD_FORUM_URL = "https://discord.gg/8KMZqVK9aV"
    const val TWITCH_CHANNEL_URL = "https://www.twitch.tv/1HGtv"
    const val TWITCH_SUB_URL = "https://www.twitch.tv/subs/1hgtv"
    const val TWITCH_DONATE_URL = "https://streamelements.com/1hgtv/tip"
    const val WHATNOT_SHOW_URL = "https://www.whatnot.com/user/1hgtv/shows"
    const val WHATNOT_SIGNUP_URL = "https://whatnot.com/invite/1hgtv"
    const val FORTNITE_DOWNLOAD_URL = "https://store.epicgames.com/p/fortnite?epic_creator_id=41e783387fab463b94efcc65456862ee&epic_game_id=fortnite"
    const val GEAR_AFFILIATE_URL = "REPLACE_WITH_AFFILIATE_URL"
    const val CREATOR_CODE = "1HG"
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
