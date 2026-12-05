package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.model.ThemeMode

private val DarkColorScheme = darkColorScheme(
    primary = LuminousCyan,
    onPrimary = ObsidianSky,
    primaryContainer = DeepCyanTint,
    onPrimaryContainer = FrostedInk,
    secondary = SoftGold,
    onSecondary = ObsidianSky,
    background = ObsidianSky,
    onBackground = FrostedInk,
    surface = MidnightNavy,
    onSurface = FrostedInk,
    surfaceVariant = Color(0xFF17223B),
    onSurfaceVariant = CoolSilverInk,
    outline = Color(0x33FFFFFF)
)

private val LightColorScheme = lightColorScheme(
    primary = CrispAzure,
    onPrimary = FrostWhite,
    primaryContainer = SoftIceBlue,
    onPrimaryContainer = DeepSlateInk,
    secondary = WarmSolarAmber,
    onSecondary = FrostWhite,
    background = SkyMistWhite,
    onBackground = DeepSlateInk,
    surface = FrostWhite,
    onSurface = DeepSlateInk,
    surfaceVariant = Color(0xFFE8EEF5),
    onSurfaceVariant = MutedSlateInk,
    outline = Color(0x330F172A)
)

val LocalIsDarkTheme = staticCompositionLocalOf { false }

@Composable
fun WeatherTrackTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalIsDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = WeatherTrackTypography,
            content = content
        )
    }
}
