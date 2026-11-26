package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class AthleticaExtendedColors(
    val obsidianPanel: Color,
    val cardElevated: Color,
    val electricBlue: Color,
    val violetAccent: Color,
    val completedGreen: Color,
    val completedGreenBg: Color,
    val recoveryOrange: Color,
    val recoveryOrangeBg: Color,
    val safetyRed: Color,
    val safetyRedBg: Color,
    val subtleBorder: Color
)

val LocalAthleticaColors = staticCompositionLocalOf {
    AthleticaExtendedColors(
        obsidianPanel = ObsidianPanel,
        cardElevated = CardElevatedDark,
        electricBlue = ElectricBlue,
        violetAccent = SubtleViolet,
        completedGreen = CompletedGreen,
        completedGreenBg = CompletedGreenContainer,
        recoveryOrange = RecoveryOrange,
        recoveryOrangeBg = RecoveryOrangeContainer,
        safetyRed = SafetyRed,
        safetyRedBg = SafetyRedContainer,
        subtleBorder = OutlineDark
    )
}

private val AthleticaDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    primaryContainer = ElectricBlueContainer,
    onPrimaryContainer = ElectricBlueBright,
    secondary = SubtleViolet,
    onSecondary = Color.White,
    secondaryContainer = VioletContainer,
    onSecondaryContainer = VioletBright,
    tertiary = CompletedGreen,
    onTertiary = Color.White,
    tertiaryContainer = CompletedGreenContainer,
    onTertiaryContainer = CompletedGreen,
    background = CharcoalBg,
    onBackground = TextPrimaryDark,
    surface = CardSurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = CardElevatedDark,
    onSurfaceVariant = TextSecondaryDark,
    outline = OutlineDark,
    error = SafetyRed,
    onError = Color.White,
    errorContainer = SafetyRedContainer,
    onErrorContainer = Color(0xFFFCA5A5)
)

private val AthleticaLightColorScheme = lightColorScheme(
    primary = ElectricBlueLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = VioletLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = Color(0xFF4C1D95),
    tertiary = CompletedGreenLight,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDCFCE7),
    onTertiaryContainer = Color(0xFF14532D),
    background = LightBg,
    onBackground = TextPrimaryLight,
    surface = LightPanel,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightCardElevated,
    onSurfaceVariant = TextSecondaryLight,
    outline = OutlineLight,
    error = SafetyRed,
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

@Composable
fun AthleticaTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) AthleticaDarkColorScheme else AthleticaLightColorScheme
    val extendedColors = if (darkTheme) {
        AthleticaExtendedColors(
            obsidianPanel = ObsidianPanel,
            cardElevated = CardElevatedDark,
            electricBlue = ElectricBlueBright,
            violetAccent = VioletBright,
            completedGreen = CompletedGreen,
            completedGreenBg = CompletedGreenContainer,
            recoveryOrange = RecoveryOrange,
            recoveryOrangeBg = RecoveryOrangeContainer,
            safetyRed = SafetyRed,
            safetyRedBg = SafetyRedContainer,
            subtleBorder = OutlineDark
        )
    } else {
        AthleticaExtendedColors(
            obsidianPanel = LightPanel,
            cardElevated = LightCardElevated,
            electricBlue = ElectricBlueLight,
            violetAccent = VioletLight,
            completedGreen = CompletedGreenLight,
            completedGreenBg = Color(0xFFDCFCE7),
            recoveryOrange = RecoveryOrangeLight,
            recoveryOrangeBg = Color(0xFFFEF3C7),
            safetyRed = SafetyRed,
            safetyRedBg = Color(0xFFFEE2E2),
            subtleBorder = OutlineLight
        )
    }

    CompositionLocalProvider(LocalAthleticaColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AthleticaTypography,
            content = content
        )
    }
}
