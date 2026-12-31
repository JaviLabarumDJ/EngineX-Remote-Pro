package com.enginex.remote.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Authentic Denon DJ Prime 4 / Engine OS hardware visual system:
 * matte obsidian chassis, machined gunmetal surfaces, crisp 1dp steel dividers,
 * Engine OS green primary LEDs, and real Prime 4 deck layer colors.
 */
object BoothColors {
    // Hardware chassis & machined surfaces
    val Bg          = Color(0xFF050608)
    val BgElevated  = Color(0xFF0B0D11)
    val Surface     = Color(0xFF101318)
    val SurfaceCard = Color(0xFF13161D)
    val SurfaceHi   = Color(0xFF1C2029)
    val Border      = Color(0xFF252A34)
    val BorderHi    = Color(0xFF383F4E)

    // Typography hierarchy
    val TextPrimary = Color(0xFFF5F7FA)
    val TextSec     = Color(0xFFB8C0CE)
    val TextMuted   = Color(0xFF778090)

    // Denon DJ Engine OS LEDs
    val EngineGreen = Color(0xFF00E676)
    val DeckBlue    = Color(0xFF0A84FF)
    val CueAmber    = Color(0xFFFF9F0A)
    val AlertRed    = Color(0xFFFF3B30)
    val DeckOrange  = Color(0xFFFF6D00)
    val DeckSilver  = Color(0xFFE5E7EB)
    val StemPurple  = Color(0xFFBF5AF2)

    // Backwards-compatible aliases mapped to Denon palette
    val Cyan        = DeckBlue
    val Teal        = EngineGreen
    val Gold        = CueAmber
    val Orange      = DeckOrange
    val Coral       = AlertRed
    val Violet      = StemPurple
    val Green       = EngineGreen
    val Red         = AlertRed

    // Real Denon Prime 4 physical deck layer LEDs (1=Blue, 2=Green, 3=White, 4=Orange)
    fun deckAccent(deck: Int): Color = when (deck) {
        1 -> DeckBlue
        2 -> EngineGreen
        3 -> DeckSilver
        4 -> DeckOrange
        else -> EngineGreen
    }

    fun sourceColor(source: String): Color = when (source.lowercase()) {
        "tidal"      -> DeckBlue
        "spotify"    -> EngineGreen
        "deezer"     -> StemPurple
        "soundcloud" -> DeckOrange
        "beatport"   -> Color(0xFF00E676)
        "applemusic" -> AlertRed
        "offline"    -> DeckSilver
        else         -> CueAmber
    }
}

private val DenonHardwareScheme = darkColorScheme(
    primary = BoothColors.EngineGreen,
    secondary = BoothColors.DeckBlue,
    tertiary = BoothColors.CueAmber,
    background = BoothColors.Bg,
    surface = BoothColors.Surface,
    surfaceVariant = BoothColors.SurfaceHi,
    onPrimary = Color(0xFF040705),
    onSecondary = Color(0xFFFFFFFF),
    onBackground = BoothColors.TextPrimary,
    onSurface = BoothColors.TextPrimary,
    onSurfaceVariant = BoothColors.TextMuted,
    outline = BoothColors.Border,
    error = BoothColors.AlertRed
)

@Composable
fun EngineXRemoteTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DenonHardwareScheme,
        content = content
    )
}
