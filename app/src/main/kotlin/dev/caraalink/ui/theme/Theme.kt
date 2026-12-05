package dev.caraalink.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.caraalink.R

// IBRAE Auto Bridge (2026-12-05): "cable" redesign. Light technical-paper ground, asphalt-blue ink, and the two
// dashboard telltale colours (amber = needs you, green = live). Replaces the upstream dark "Dash" palette.
object Ink {
    val Paper = Color(0xFFE4E7EA)
    val Ink = Color(0xFF172133)
    val Muted = Color(0xFF4E5A6B)
    val Rule = Color(0xFFC5CBD2)
    val Wire = Color(0xFF8A95A3)
    val White = Color(0xFFFFFFFF)
    val Amber = Color(0xFFF0A020)
    val AmberHalo = Color(0xFFF6D9A0)
    val AmberWash = Color(0xFFFBE3B4)
    val Live = Color(0xFF3FD08A)
    val NightText = Color(0xFFC9D0D8)
    val NightMuted = Color(0xFFAEB8C4)
    val NightRule = Color(0xFF5B6B80)
}

/**
 * Archivo, one variable family; its width axis carries the personality: condensed and heavy for the one-word
 * status, normal for reading, expanded for the wordmark. Bundled in res/font (SIL OFL 1.1, see
 * assets/licenses/Archivo-OFL.txt), so the app never downloads fonts.
 */
@OptIn(ExperimentalTextApi::class)
private fun archivo(weight: Int, width: Float) = Font(
    R.font.archivo,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight), FontVariation.width(width)),
)

object Fonts {
    val Text = FontFamily(archivo(400, 100f), archivo(500, 100f), archivo(600, 100f), archivo(700, 100f))
    val Display = FontFamily(archivo(800, 62f))
    val Wordmark = FontFamily(archivo(700, 125f))
}

private val Scheme = lightColorScheme(
    primary = Ink.Ink, onPrimary = Ink.White,
    secondary = Ink.Amber, onSecondary = Ink.Ink,
    background = Ink.Paper, onBackground = Ink.Ink,
    surface = Ink.Paper, onSurface = Ink.Ink,
    surfaceVariant = Ink.Rule, onSurfaceVariant = Ink.Muted,
    surfaceContainerHigh = Ink.White, surfaceContainerHighest = Ink.White,
    outline = Ink.Wire, outlineVariant = Ink.Rule,
)

private val Base = TextStyle(fontFamily = Fonts.Text)
private val Type = Typography(
    bodyLarge = Base.copy(fontSize = 17.sp, lineHeight = 25.sp),
    bodyMedium = Base.copy(fontSize = 15.sp, lineHeight = 22.sp),
    bodySmall = Base.copy(fontSize = 14.sp, lineHeight = 21.sp),
    titleMedium = Base.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = Base.copy(fontSize = 19.sp, fontWeight = FontWeight.Bold),
    labelLarge = Base.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
)

@Composable
fun AaBridgeTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, typography = Type, content = content)
}
