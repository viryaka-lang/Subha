package com.subha.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.Typography
import com.subha.app.R
import com.subha.app.data.AppTheme
import kotlin.math.roundToInt

val Tajawal = FontFamily(
    Font(R.font.tajawal_regular, FontWeight.Normal),
    Font(R.font.tajawal_medium, FontWeight.Medium),
    Font(R.font.tajawal_bold, FontWeight.Bold),
    Font(R.font.tajawal_extrabold, FontWeight.ExtraBold),
    Font(R.font.tajawal_black, FontWeight.Black)
)

val Amiri = FontFamily(
    Font(R.font.amiri_regular, FontWeight.Normal),
    Font(R.font.amiri_bold, FontWeight.Bold)
)

private fun rgba(r: Int, g: Int, b: Int, a: Float) = Color(r, g, b, (a * 255).roundToInt())

@Immutable
data class Palette(
    val bgPrimary: Color,
    val bgSecondary: Color,
    val card: Color,
    val glass: Color,
    val borderGlass: Color,
    val goldLight: Color,
    val goldMain: Color,
    val goldDark: Color,
    val accentGradient: List<Color>,
    val onAccent: Color,
    val textMain: Color,
    val textMuted: Color,
    val textGold: Color,
    val surface: Color,
    val surfaceBorder: Color,
    val inset: Color,
    val divider: Color,
    val ringTrack: Color,
    val danger: Color,
    val isLight: Boolean
) {
    val bgBrush get() = Brush.verticalGradient(listOf(bgSecondary, bgPrimary))
    val accentBrush get() = Brush.linearGradient(accentGradient)
    fun accent(alpha: Float) = goldMain.copy(alpha = alpha)
}

private val darkSurfaces = Palette(
    bgPrimary = Color.Black, bgSecondary = Color.Black, card = Color.Black, glass = Color.Black,
    borderGlass = Color.Black, goldLight = Color.Black, goldMain = Color.Black, goldDark = Color.Black,
    accentGradient = emptyList(), onAccent = Color.Black, textMain = Color.Black, textMuted = Color.Black,
    textGold = Color.Black,
    surface = rgba(255, 255, 255, 0.08f),
    surfaceBorder = rgba(255, 255, 255, 0.14f),
    inset = rgba(0, 0, 0, 0.25f),
    divider = rgba(255, 255, 255, 0.1f),
    ringTrack = rgba(255, 255, 255, 0.08f),
    danger = Color(0xFFF87171),
    isLight = false
)

fun paletteFor(theme: AppTheme): Palette = when (theme) {
    AppTheme.System, AppTheme.Emerald -> darkSurfaces.copy(
        bgPrimary = Color(0xFF022C22), bgSecondary = Color(0xFF064E3B),
        card = rgba(6, 78, 59, 0.55f), glass = rgba(15, 23, 42, 0.65f), borderGlass = rgba(251, 191, 36, 0.25f),
        goldLight = Color(0xFFFEF08A), goldMain = Color(0xFFFBBF24), goldDark = Color(0xFFD97706),
        accentGradient = listOf(Color(0xFFFEF08A), Color(0xFFFBBF24), Color(0xFFD97706)),
        onAccent = Color(0xFF022C22),
        textMain = Color(0xFFF8FAFC), textMuted = Color(0xFFA7B4C6), textGold = Color(0xFFFBBF24)
    )
    AppTheme.Midnight -> darkSurfaces.copy(
        bgPrimary = Color(0xFF0F0728), bgSecondary = Color(0xFF23114D),
        card = rgba(35, 17, 77, 0.6f), glass = rgba(15, 7, 40, 0.7f), borderGlass = rgba(236, 72, 153, 0.3f),
        goldLight = Color(0xFFFBCFE8), goldMain = Color(0xFFF472B6), goldDark = Color(0xFFDB2777),
        accentGradient = listOf(Color(0xFFFBCFE8), Color(0xFFF472B6), Color(0xFFC084FC)),
        onAccent = Color(0xFF1E0B3A),
        textMain = Color(0xFFFDF4FF), textMuted = Color(0xFFD2B3F5), textGold = Color(0xFFF472B6)
    )
    AppTheme.Sapphire -> darkSurfaces.copy(
        bgPrimary = Color(0xFF03132E), bgSecondary = Color(0xFF0A2540),
        card = rgba(10, 37, 64, 0.65f), glass = rgba(3, 19, 46, 0.7f), borderGlass = rgba(56, 189, 248, 0.3f),
        goldLight = Color(0xFFE0F2FE), goldMain = Color(0xFF38BDF8), goldDark = Color(0xFF0284C7),
        accentGradient = listOf(Color(0xFFE0F2FE), Color(0xFF38BDF8), Color(0xFF818CF8)),
        onAccent = Color(0xFF03132E),
        textMain = Color(0xFFF0F9FF), textMuted = Color(0xFF9FDCFB), textGold = Color(0xFF38BDF8)
    )
    AppTheme.Amber -> darkSurfaces.copy(
        bgPrimary = Color(0xFF1C0E06), bgSecondary = Color(0xFF3B1C08),
        card = rgba(59, 28, 8, 0.65f), glass = rgba(28, 14, 6, 0.7f), borderGlass = rgba(245, 158, 11, 0.35f),
        goldLight = Color(0xFFFEF3C7), goldMain = Color(0xFFF59E0B), goldDark = Color(0xFFB45309),
        accentGradient = listOf(Color(0xFFFEF3C7), Color(0xFFF59E0B), Color(0xFFEA580C)),
        onAccent = Color(0xFF1C0E06),
        textMain = Color(0xFFFFFBEB), textMuted = Color(0xFFFCD9A0), textGold = Color(0xFFF59E0B)
    )
    AppTheme.Light -> Palette(
        bgPrimary = Color(0xFFD1FAE5), bgSecondary = Color(0xFFECFDF5),
        card = rgba(255, 255, 255, 0.92f), glass = rgba(255, 255, 255, 0.9f), borderGlass = rgba(5, 150, 105, 0.25f),
        goldLight = Color(0xFF6EE7B7), goldMain = Color(0xFF059669), goldDark = Color(0xFF047857),
        accentGradient = listOf(Color(0xFFD97706), Color(0xFF059669)),
        onAccent = Color.White,
        textMain = Color(0xFF0F172A), textMuted = Color(0xFF475569), textGold = Color(0xFF047857),
        surface = rgba(15, 23, 42, 0.05f),
        surfaceBorder = rgba(15, 23, 42, 0.12f),
        inset = rgba(15, 23, 42, 0.04f),
        divider = rgba(15, 23, 42, 0.1f),
        ringTrack = rgba(15, 23, 42, 0.08f),
        danger = Color(0xFFDC2626),
        isLight = true
    )
}

val LocalPalette = staticCompositionLocalOf { paletteFor(AppTheme.Emerald) }

@Composable
fun SubhaTheme(theme: AppTheme, content: @Composable () -> Unit) {
    val p = paletteFor(theme)
    val scheme = if (p.isLight) {
        lightColorScheme(
            primary = p.goldMain, onPrimary = p.onAccent, background = p.bgSecondary, surface = p.bgSecondary,
            onSurface = p.textMain, onBackground = p.textMain, surfaceVariant = p.bgPrimary,
            onSurfaceVariant = p.textMuted, error = p.danger, outline = p.surfaceBorder
        )
    } else {
        darkColorScheme(
            primary = p.goldMain, onPrimary = p.onAccent, background = p.bgPrimary, surface = p.bgSecondary,
            onSurface = p.textMain, onBackground = p.textMain, surfaceVariant = p.bgPrimary,
            onSurfaceVariant = p.textMuted, error = p.danger, outline = p.surfaceBorder,
            surfaceContainerHigh = p.bgSecondary, surfaceContainer = p.bgSecondary, surfaceContainerLow = p.bgSecondary
        )
    }
    val base = Typography()
    val typography = Typography(
        displayLarge = base.displayLarge.copy(fontFamily = Tajawal),
        headlineSmall = base.headlineSmall.copy(fontFamily = Tajawal, fontWeight = FontWeight.Bold),
        titleLarge = base.titleLarge.copy(fontFamily = Tajawal, fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(fontFamily = Tajawal, fontWeight = FontWeight.Bold),
        titleSmall = base.titleSmall.copy(fontFamily = Tajawal, fontWeight = FontWeight.Bold),
        bodyLarge = base.bodyLarge.copy(fontFamily = Tajawal),
        bodyMedium = base.bodyMedium.copy(fontFamily = Tajawal),
        bodySmall = base.bodySmall.copy(fontFamily = Tajawal),
        labelLarge = base.labelLarge.copy(fontFamily = Tajawal, fontWeight = FontWeight.Bold),
        labelMedium = base.labelMedium.copy(fontFamily = Tajawal),
        labelSmall = base.labelSmall.copy(fontFamily = Tajawal)
    )
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = scheme, typography = typography, content = content)
    }
}

val BaseText = TextStyle(fontFamily = Tajawal)
