package com.spendly.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import com.spendly.app.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spendly.app.data.ThemeMode

// ---- Midnight Teal + Lime palette
private val Ink = Color(0xFF0B1115)
private val Teal = Color(0xFF4FD1C5)
private val TealDeep = Color(0xFF0F766E)
private val Lime = Color(0xFFC6F36B)
private val Coral = Color(0xFFFF7A6B)
private val Sky = Color(0xFF8AB4FF)

private val DarkColors = darkColorScheme(
    primary = Teal,
    onPrimary = Color(0xFF00302B),
    primaryContainer = Color(0xFF0F4A46),
    onPrimaryContainer = Color(0xFFA7F3EA),
    secondary = Lime,
    onSecondary = Color(0xFF1F2A00),
    secondaryContainer = Color(0xFF2F3C10),
    onSecondaryContainer = Color(0xFFDDF5B0),
    tertiary = Sky,
    onTertiary = Color(0xFF0A2A5C),
    tertiaryContainer = Color(0xFF1B3456),
    onTertiaryContainer = Color(0xFFD6E3FF),
    error = Coral,
    onError = Color(0xFF4A0D06),
    errorContainer = Color(0xFF5A1F18),
    onErrorContainer = Color(0xFFFFDAD4),
    background = Ink,
    onBackground = Color(0xFFE3ECEA),
    surface = Ink,
    onSurface = Color(0xFFE3ECEA),
    surfaceVariant = Color(0xFF1E2C33),
    onSurfaceVariant = Color(0xFF94A9A6),
    surfaceContainerLowest = Color(0xFF080D10),
    surfaceContainerLow = Color(0xFF111A1F),
    surfaceContainer = Color(0xFF152026),
    surfaceContainerHigh = Color(0xFF1B282F),
    surfaceContainerHighest = Color(0xFF223139),
    outline = Color(0xFF3A4C52),
    outlineVariant = Color(0xFF223139),
    inverseSurface = Color(0xFFE3ECEA),
    inverseOnSurface = Color(0xFF152026),
    inversePrimary = TealDeep,
)

private val LightColors = lightColorScheme(
    primary = TealDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB8F0E8),
    onPrimaryContainer = Color(0xFF00201D),
    secondary = Color(0xFF4D7C0F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDF5B0),
    onSecondaryContainer = Color(0xFF142000),
    tertiary = Color(0xFF2F5FB3),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD6E3FF),
    onTertiaryContainer = Color(0xFF001B3E),
    error = Color(0xFFD64545),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD4),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF3F7F6),
    onBackground = Color(0xFF111A1F),
    surface = Color(0xFFF3F7F6),
    onSurface = Color(0xFF111A1F),
    surfaceVariant = Color(0xFFDCE6E4),
    onSurfaceVariant = Color(0xFF52625F),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFEAF1EF),
    surfaceContainerHigh = Color(0xFFE2EBE9),
    surfaceContainerHighest = Color(0xFFD9E4E1),
    outline = Color(0xFF9AAEAB),
    outlineVariant = Color(0xFFD3DEDC),
    inverseSurface = Color(0xFF152026),
    inverseOnSurface = Color(0xFFE3ECEA),
    inversePrimary = Teal,
)

/** Semantic money colours. */
@Immutable
data class FinanceColors(val income: Color, val expense: Color, val transfer: Color, val warn: Color, val dark: Boolean)

val LocalFinance = staticCompositionLocalOf {
    FinanceColors(Lime, Coral, Sky, Color(0xFFFFC46B), true)
}

@OptIn(ExperimentalTextApi::class)
private fun variable(res: Int, vararg weights: FontWeight) = FontFamily(
    weights.map { w -> Font(res, w, variationSettings = FontVariation.Settings(FontVariation.weight(w.weight))) },
)

/** UI text: Plus Jakarta Sans (OFL). Numbers/money: Space Grotesk (OFL). Both bundled — no network fonts. */
@OptIn(ExperimentalTextApi::class)
val Jakarta = variable(R.font.plus_jakarta_sans, FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold)
@OptIn(ExperimentalTextApi::class)
val Grotesk = variable(R.font.space_grotesk, FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)

private val base = Typography()
private fun TextStyle.j(w: FontWeight, ls: Float = 0f) = copy(fontFamily = Jakarta, fontWeight = w, letterSpacing = ls.sp)
private val AppTypography = Typography(
    displayLarge = base.displayLarge.copy(fontFamily = Grotesk, fontWeight = FontWeight.Bold, letterSpacing = (-2).sp),
    displayMedium = base.displayMedium.copy(fontFamily = Grotesk, fontWeight = FontWeight.Bold, letterSpacing = (-1.5).sp),
    displaySmall = base.displaySmall.copy(fontFamily = Grotesk, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp),
    headlineLarge = base.headlineLarge.j(FontWeight.ExtraBold, -0.8f),
    headlineMedium = base.headlineMedium.j(FontWeight.ExtraBold, -0.6f),
    headlineSmall = base.headlineSmall.j(FontWeight.Bold, -0.4f),
    titleLarge = base.titleLarge.j(FontWeight.Bold, -0.2f),
    titleMedium = base.titleMedium.j(FontWeight.Bold),
    titleSmall = base.titleSmall.j(FontWeight.SemiBold),
    bodyLarge = base.bodyLarge.j(FontWeight.Medium),
    bodyMedium = base.bodyMedium.j(FontWeight.Medium),
    bodySmall = base.bodySmall.j(FontWeight.Medium),
    labelLarge = base.labelLarge.j(FontWeight.Bold),
    labelMedium = base.labelMedium.j(FontWeight.SemiBold),
    labelSmall = base.labelSmall.j(FontWeight.SemiBold),
)

val MoneyStyle = TextStyle(fontFamily = Grotesk, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

@Composable
fun SpendlyTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val finance = if (dark) FinanceColors(Lime, Coral, Sky, Color(0xFFFFC46B), true)
    else FinanceColors(Color(0xFF3F8F1F), Color(0xFFD64545), Color(0xFF2F5FB3), Color(0xFFB7791F), false)
    CompositionLocalProvider(LocalFinance provides finance) {
        MaterialTheme(
            colorScheme = if (dark) DarkColors else LightColors,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}

/** Heatmap / chart accent ramp built from the primary colour. */
@Composable
fun heatColor(level: Float): Color {
    val cs = MaterialTheme.colorScheme
    if (level <= 0f) return cs.surfaceContainerHighest
    val l = level.coerceIn(0.15f, 1f)
    return androidx.compose.ui.graphics.lerp(cs.primaryContainer, if (LocalFinance.current.dark) Lime else TealDeep, l)
}
