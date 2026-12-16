package com.cuktech.ultra.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.cuktech.ultra.data.AppThemeMode
import com.cuktech.ultra.data.BackgroundPreset

// Native system SansSerif (Honor Sans on MagicOS 11) — crisp, tight Vietnamese kerning
val AppFont: FontFamily = FontFamily.SansSerif

object CuktechColors {
    val AppleBlue = Color(0xFF007AFF)
    val DeepSapphire = Color(0xFF0051D5)
    val SkyCyan = Color(0xFF38BDF8)
    val SleepIndigo = Color(0xFF5856D6)
    val PearlCanvas = Color(0xFFF2F6FC)
    val IceMist = Color(0xFFDCEBFF)
    val MistLavender = Color(0xFFE8EFFD)
    val GlassWhite = Color(0xB8FFFFFF)
    val GlassDock = Color(0xBFFFFFFF)
    val GlassBorder = Color(0xCCFFFFFF)
    val GlassBlueTint = Color(0x18007AFF)
    val DeepInk = Color(0xFF0F172A)
    val MutedSteel = Color(0xFF64748B)
    val EmeraldActive = Color(0xFF34C759)
    val AmberCaution = Color(0xFFFF9500)
    val CoralAlert = Color(0xFFFF3B30)
}

@Immutable
data class CuktechPalette(
    val isDark: Boolean,
    val isLiquidGlass: Boolean = false,
    val ink: Color,
    val muted: Color,
    val cardBg: Color,
    val cardHighlightBg: Color,
    val previewCardBg: Color,
    val cardBorder: Color,
    val subtleSurface: Color,
    val softBlueSurface: Color,
    val softGreenSurface: Color,
    val divider: Color,
    val sheetBg: Color,
    val dockTop: Color,
    val dockMid: Color,
    val dockBottom: Color,
    val dockScrim: Color,
    val headerFadeColor: Color,
    val inactiveTileBg: Color,
    val inactivePowerBg: Color,
    val inactiveTrack: Color,
    val switchOffTrack: Color
)

fun buildCuktechPalette(isDark: Boolean, preset: BackgroundPreset): CuktechPalette {
    val headerBase = when (preset) {
        BackgroundPreset.PURE_WHITE -> if (isDark) Color(0xFF090D14) else Color(0xFFFFFFFF)
        BackgroundPreset.ICE_GLASS -> if (isDark) Color(0xFF0A1222) else CuktechColors.IceMist
        BackgroundPreset.SOFT_MINT -> if (isDark) Color(0xFF081714) else Color(0xFFE6F7F0)
        BackgroundPreset.WARM_SAND -> if (isDark) Color(0xFF17130E) else Color(0xFFFAF5EC)
        BackgroundPreset.LIQUID_GLASS -> if (isDark) Color(0xFF060E1E) else Color(0xFFE6F1FF)
    }
    return if (isDark) {
        when (preset) {
            BackgroundPreset.LIQUID_GLASS -> CuktechPalette(
                isDark = true,
                isLiquidGlass = true,
                ink = Color(0xFFF5FAFF),
                muted = Color(0xFFA6BDD9),
                cardBg = Color(0x78111E36),
                cardHighlightBg = Color(0x94162B4E),
                previewCardBg = Color(0x6E0E1A30),
                cardBorder = Color(0x5493C5FD),
                subtleSurface = Color(0x7A1B2D4B),
                softBlueSurface = Color(0x881A3966),
                softGreenSurface = Color(0x82133A2E),
                divider = Color(0x2EC7E2FF),
                sheetBg = Color(0xEB0B1528),
                dockTop = Color(0xB81D3152),
                dockMid = Color(0x9E14243E),
                dockBottom = Color(0xB80E1B31),
                dockScrim = headerBase,
                headerFadeColor = headerBase,
                inactiveTileBg = Color(0x7A1A2C4A),
                inactivePowerBg = Color(0x8A213659),
                inactiveTrack = Color(0x7A2A436B),
                switchOffTrack = Color(0x664A648C)
            )
            BackgroundPreset.SOFT_MINT -> CuktechPalette(
                isDark = true,
                ink = Color(0xFFF0FDF8),
                muted = Color(0xFF8FB8A9),
                cardBg = Color(0xDE0E231D),
                cardHighlightBg = Color(0xE8122E26),
                previewCardBg = Color(0xFF0D201B),
                cardBorder = Color(0x3034D399),
                subtleSurface = Color(0xFF142D26),
                softBlueSurface = Color(0xFF14312A),
                softGreenSurface = Color(0xFF123325),
                divider = Color(0x24A7F3D0),
                sheetBg = Color(0xFF0C1D18),
                dockTop = Color(0xF0122A23),
                dockMid = Color(0xEE0E231D),
                dockBottom = Color(0xF50B1C17),
                dockScrim = headerBase,
                headerFadeColor = headerBase,
                inactiveTileBg = Color(0xFF153028),
                inactivePowerBg = Color(0xFF19382F),
                inactiveTrack = Color(0xFF1F4238),
                switchOffTrack = Color(0xFF284D42)
            )
            BackgroundPreset.ICE_GLASS -> CuktechPalette(
                isDark = true,
                ink = Color(0xFFF0F7FF),
                muted = Color(0xFF93ADC9),
                cardBg = Color(0xDE101E33),
                cardHighlightBg = Color(0xE8152946),
                previewCardBg = Color(0xFF0F1B2E),
                cardBorder = Color(0x3038BDF8),
                subtleSurface = Color(0xFF172740),
                softBlueSurface = Color(0xFF172F52),
                softGreenSurface = Color(0xFF122F26),
                divider = Color(0x24BAE6FD),
                sheetBg = Color(0xFF0D1728),
                dockTop = Color(0xF015253E),
                dockMid = Color(0xEE111E33),
                dockBottom = Color(0xF50E182B),
                dockScrim = headerBase,
                headerFadeColor = headerBase,
                inactiveTileBg = Color(0xFF172842),
                inactivePowerBg = Color(0xFF1C304E),
                inactiveTrack = Color(0xFF22395B),
                switchOffTrack = Color(0xFF2D4568)
            )
            BackgroundPreset.WARM_SAND -> CuktechPalette(
                isDark = true,
                ink = Color(0xFFFCF7F0),
                muted = Color(0xFFB8A995),
                cardBg = Color(0xDE221C15),
                cardHighlightBg = Color(0xE82D241A),
                previewCardBg = Color(0xFF1C1712),
                cardBorder = Color(0x30FBBF24),
                subtleSurface = Color(0xFF2C241B),
                softBlueSurface = Color(0xFF2F261C),
                softGreenSurface = Color(0xFF1B2B21),
                divider = Color(0x24FDE68A),
                sheetBg = Color(0xFF1B1611),
                dockTop = Color(0xF02A221A),
                dockMid = Color(0xEE221C15),
                dockBottom = Color(0xF51B1610),
                dockScrim = headerBase,
                headerFadeColor = headerBase,
                inactiveTileBg = Color(0xFF2D251C),
                inactivePowerBg = Color(0xFF362C22),
                inactiveTrack = Color(0xFF403428),
                switchOffTrack = Color(0xFF4D3F30)
            )
            BackgroundPreset.PURE_WHITE -> CuktechPalette(
                isDark = true,
                ink = Color(0xFFF1F5F9),
                muted = Color(0xFF94A3B8),
                cardBg = Color(0xD9151C28),
                cardHighlightBg = Color(0xE6132238),
                previewCardBg = Color(0xFF0C111A),
                cardBorder = Color(0x28FFFFFF),
                subtleSurface = Color(0xFF1E2736),
                softBlueSurface = Color(0xFF172844),
                softGreenSurface = Color(0xFF132D22),
                divider = Color(0x22FFFFFF),
                sheetBg = Color(0xFF111722),
                dockTop = Color(0xF0182130),
                dockMid = Color(0xEE141C29),
                dockBottom = Color(0xF5111824),
                dockScrim = headerBase,
                headerFadeColor = headerBase,
                inactiveTileBg = Color(0xFF1D2635),
                inactivePowerBg = Color(0xFF232E40),
                inactiveTrack = Color(0xFF283548),
                switchOffTrack = Color(0xFF334155)
            )
        }
    } else {
        when (preset) {
            BackgroundPreset.LIQUID_GLASS -> CuktechPalette(
                isDark = false,
                isLiquidGlass = true,
                ink = Color(0xFF0B1528),
                muted = Color(0xFF475C78),
                cardBg = Color(0x78FFFFFF),
                cardHighlightBg = Color(0x94EBF4FF),
                previewCardBg = Color(0x6EFFFFFF),
                cardBorder = Color(0xEBFFFFFF),
                subtleSurface = Color(0x80E3EEFF),
                softBlueSurface = Color(0x8FD6E8FF),
                softGreenSurface = Color(0x8CD8F5E8),
                divider = Color(0x1E0F2952),
                sheetBg = Color(0xECF2F8FF),
                dockTop = Color(0xCCFFFFFF),
                dockMid = Color(0xA8EDF5FF),
                dockBottom = Color(0xBCE2EEFF),
                dockScrim = headerBase,
                headerFadeColor = headerBase,
                inactiveTileBg = Color(0x80DDEAFF),
                inactivePowerBg = Color(0x8FD5E4F7),
                inactiveTrack = Color(0x88C8DCF7),
                switchOffTrack = Color(0x454A6282)
            )
            BackgroundPreset.SOFT_MINT -> CuktechPalette(
                isDark = false,
                ink = CuktechColors.DeepInk,
                muted = Color(0xFF4F6B62),
                cardBg = Color(0xDCEBF9F2),
                cardHighlightBg = Color(0xE8DEF5EA),
                previewCardBg = Color(0xFFEAF9F2),
                cardBorder = Color(0xFFC2E8D7),
                subtleSurface = Color(0xFFD9F1E6),
                softBlueSurface = Color(0xFFD3ECE7),
                softGreenSurface = Color(0xFFD5F2E3),
                divider = Color(0x1C0D4A38),
                sheetBg = Color(0xFFEFFBF5),
                dockTop = Color(0xF5F1FCF6),
                dockMid = Color(0xEDE3F6EC),
                dockBottom = Color(0xF2DAF1E5),
                dockScrim = headerBase,
                headerFadeColor = headerBase,
                inactiveTileBg = Color(0xFFD4EEE2),
                inactivePowerBg = Color(0xFFCCE8DB),
                inactiveTrack = Color(0xFFC3E4D5),
                switchOffTrack = Color(0x454D7C6B)
            )
            BackgroundPreset.ICE_GLASS -> CuktechPalette(
                isDark = false,
                ink = CuktechColors.DeepInk,
                muted = Color(0xFF526882),
                cardBg = Color(0xDCECF5FF),
                cardHighlightBg = Color(0xE8DFEEFF),
                previewCardBg = Color(0xFFECF5FF),
                cardBorder = Color(0xFFC5DCF7),
                subtleSurface = Color(0xFFDCEBFC),
                softBlueSurface = Color(0xFFD4E6FF),
                softGreenSurface = Color(0xFFDCEFE6),
                divider = Color(0x1A0F2E5A),
                sheetBg = Color(0xFFF0F7FF),
                dockTop = Color(0xF5F3F9FF),
                dockMid = Color(0xEDE4EFFD),
                dockBottom = Color(0xF2DCE9FA),
                dockScrim = headerBase,
                headerFadeColor = headerBase,
                inactiveTileBg = Color(0xFFD6E6FA),
                inactivePowerBg = Color(0xFFCEE0F5),
                inactiveTrack = Color(0xFFC6DCF5),
                switchOffTrack = Color(0x42526B8A)
            )
            BackgroundPreset.WARM_SAND -> CuktechPalette(
                isDark = false,
                ink = Color(0xFF1F1A14),
                muted = Color(0xFF706352),
                cardBg = Color(0xE4FBF5EB),
                cardHighlightBg = Color(0xEEF5EBD9),
                previewCardBg = Color(0xFFFCF7EE),
                cardBorder = Color(0xFFE7D8C0),
                subtleSurface = Color(0xFFF1E7D7),
                softBlueSurface = Color(0xFFECE2D0),
                softGreenSurface = Color(0xFFE6EFE2),
                divider = Color(0x1C4A3820),
                sheetBg = Color(0xFFFCF7EE),
                dockTop = Color(0xF5FDF9F2),
                dockMid = Color(0xEDF6EDE0),
                dockBottom = Color(0xF2EFE4D3),
                dockScrim = headerBase,
                headerFadeColor = headerBase,
                inactiveTileBg = Color(0xFFEBE0CE),
                inactivePowerBg = Color(0xFFE4D6C1),
                inactiveTrack = Color(0xFFDFD0BA),
                switchOffTrack = Color(0x4575634D)
            )
            BackgroundPreset.PURE_WHITE -> CuktechPalette(
                isDark = false,
                ink = CuktechColors.DeepInk,
                muted = CuktechColors.MutedSteel,
                cardBg = Color(0xFFF8FAFC),
                cardHighlightBg = Color(0xFFF0F6FF),
                previewCardBg = Color(0xFFFFFFFF),
                cardBorder = Color(0xFFE2E8F0),
                subtleSurface = Color(0xFFEEF3FA),
                softBlueSurface = Color(0xFFE6F0FF),
                softGreenSurface = Color(0xFFEBF5EE),
                divider = Color(0x180F172A),
                sheetBg = Color(0xFFFFFFFF),
                dockTop = Color(0xF5FFFFFF),
                dockMid = Color(0xEDF2F6FC),
                dockBottom = Color(0xF2EBF1F9),
                dockScrim = headerBase,
                headerFadeColor = headerBase,
                inactiveTileBg = Color(0xFFE8EFF8),
                inactivePowerBg = Color(0xFFE2E8F0),
                inactiveTrack = Color(0xFFDCE6F4),
                switchOffTrack = Color(0x3D787880)
            )
        }
    }
}

val LocalCuktechPalette = staticCompositionLocalOf {
    buildCuktechPalette(isDark = false, preset = BackgroundPreset.LIQUID_GLASS)
}

private val LightColors = lightColorScheme(
    primary = CuktechColors.AppleBlue,
    onPrimary = Color.White,
    secondary = CuktechColors.DeepSapphire,
    tertiary = CuktechColors.SkyCyan,
    background = Color.White,
    surface = Color.White,
    onBackground = CuktechColors.DeepInk,
    onSurface = CuktechColors.DeepInk,
    error = CuktechColors.CoralAlert
)

private val DarkColors = darkColorScheme(
    primary = CuktechColors.AppleBlue,
    onPrimary = Color.White,
    secondary = CuktechColors.SkyCyan,
    tertiary = CuktechColors.SkyCyan,
    background = Color(0xFF090D14),
    surface = Color(0xFF151C28),
    onBackground = Color(0xFFF1F5F9),
    onSurface = Color(0xFFF1F5F9),
    error = CuktechColors.CoralAlert
)

private val BaseTypography = Typography()

private val AppTypography = Typography(
    displayLarge = BaseTypography.displayLarge.copy(
        fontFamily = AppFont,
        fontWeight = FontWeight.Bold,
        fontSize = 44.sp,
        letterSpacing = (-1.0).sp,
        fontFeatureSettings = "tnum"
    ),
    displayMedium = BaseTypography.displayMedium.copy(fontFamily = AppFont, letterSpacing = (-0.3).sp),
    displaySmall = BaseTypography.displaySmall.copy(fontFamily = AppFont, letterSpacing = (-0.2).sp),
    headlineLarge = BaseTypography.headlineLarge.copy(fontFamily = AppFont, letterSpacing = (-0.3).sp),
    headlineMedium = BaseTypography.headlineMedium.copy(
        fontFamily = AppFont,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineSmall = BaseTypography.headlineSmall.copy(fontFamily = AppFont, letterSpacing = (-0.2).sp),
    titleLarge = BaseTypography.titleLarge.copy(fontFamily = AppFont, letterSpacing = (-0.2).sp),
    titleMedium = BaseTypography.titleMedium.copy(
        fontFamily = AppFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        letterSpacing = (-0.15).sp
    ),
    titleSmall = BaseTypography.titleSmall.copy(fontFamily = AppFont, letterSpacing = (-0.1).sp),
    bodyLarge = BaseTypography.bodyLarge.copy(fontFamily = AppFont, letterSpacing = (-0.1).sp),
    bodyMedium = BaseTypography.bodyMedium.copy(
        fontFamily = AppFont,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        letterSpacing = (-0.1).sp
    ),
    bodySmall = BaseTypography.bodySmall.copy(fontFamily = AppFont),
    labelLarge = BaseTypography.labelLarge.copy(fontFamily = AppFont),
    labelMedium = BaseTypography.labelMedium.copy(fontFamily = AppFont),
    labelSmall = BaseTypography.labelSmall.copy(
        fontFamily = AppFont,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp
    )
)

@Composable
fun resolveIsDark(mode: AppThemeMode): Boolean = when (mode) {
    AppThemeMode.LIGHT -> false
    AppThemeMode.DARK -> true
    AppThemeMode.SYSTEM -> isSystemInDarkTheme()
}

@Composable
fun CuktechTheme(
    themeMode: AppThemeMode = AppThemeMode.LIGHT,
    backgroundPreset: BackgroundPreset = BackgroundPreset.LIQUID_GLASS,
    content: @Composable () -> Unit
) {
    val isDark = resolveIsDark(themeMode)
    val palette = buildCuktechPalette(isDark = isDark, preset = backgroundPreset)
    CompositionLocalProvider(LocalCuktechPalette provides palette) {
        MaterialTheme(
            colorScheme = if (isDark) DarkColors else LightColors,
            typography = AppTypography,
            content = content
        )
    }
}
