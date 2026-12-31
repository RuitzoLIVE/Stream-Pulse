package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class ThemeMode { DARK, LIGHT, SYSTEM }

@Immutable
data class StreamPlatformColors(
    val twitch: Color,
    val twitchContainer: Color,
    val onTwitchContainer: Color,
    val kick: Color,
    val kickContainer: Color,
    val onKickContainer: Color,
    val youtube: Color,
    val youtubeContainer: Color,
    val onYouTubeContainer: Color,
    val instagram: Color,
    val instagramContainer: Color,
    val onInstagramContainer: Color,
    val unified: Color,
    val unifiedContainer: Color,
    val live: Color,
    val warning: Color,
    val isDark: Boolean,
)

private val DarkPlatformColors = StreamPlatformColors(
    twitch = TwitchViolet,
    twitchContainer = TwitchContainerDark,
    onTwitchContainer = TwitchVioletLight,
    kick = KickGreen,
    kickContainer = KickContainerDark,
    onKickContainer = KickGreen,
    youtube = YouTubeRed,
    youtubeContainer = YouTubeContainerDark,
    onYouTubeContainer = YouTubeRedLight,
    instagram = InstagramPink,
    instagramContainer = InstagramContainerDark,
    onInstagramContainer = InstagramPinkLight,
    unified = UnifiedCyan,
    unifiedContainer = UnifiedContainerDark,
    live = LiveCrimson,
    warning = WarningAmber,
    isDark = true,
)

private val LightPlatformColors = StreamPlatformColors(
    twitch = TwitchVioletDark,
    twitchContainer = TwitchContainerLight,
    onTwitchContainer = TwitchVioletDark,
    kick = KickGreenAccessibleLight,
    kickContainer = KickContainerLight,
    onKickContainer = KickGreenAccessibleLight,
    youtube = YouTubeRedDark,
    youtubeContainer = YouTubeContainerLight,
    onYouTubeContainer = YouTubeRedDark,
    instagram = InstagramPinkDark,
    instagramContainer = InstagramContainerLight,
    onInstagramContainer = InstagramPinkDark,
    unified = UnifiedCyanDark,
    unifiedContainer = UnifiedContainerLight,
    live = LiveCrimson,
    warning = WarningAmber,
    isDark = false,
)

val LocalPlatformColors = staticCompositionLocalOf { DarkPlatformColors }

private val DarkColorScheme = darkColorScheme(
    primary = TwitchViolet,
    onPrimary = Color.White,
    primaryContainer = TwitchContainerDark,
    onPrimaryContainer = TwitchVioletLight,
    secondary = KickGreen,
    onSecondary = Color(0xFF0A1F06),
    secondaryContainer = KickContainerDark,
    onSecondaryContainer = KickGreen,
    tertiary = UnifiedCyan,
    onTertiary = Color(0xFF052033),
    tertiaryContainer = UnifiedContainerDark,
    onTertiaryContainer = UnifiedCyan,
    background = ObsidianBg,
    onBackground = DarkOnSurface,
    surface = SlateSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = SlateElevated,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = SlateSurface,
    surfaceContainer = SlateElevated,
    surfaceContainerHigh = SlateHigh,
    outline = SlateOutline,
    outlineVariant = SlateOutlineSubtle,
    error = LiveCrimson,
    onError = Color.White,
)

private val LightColorScheme = lightColorScheme(
    primary = TwitchVioletDark,
    onPrimary = Color.White,
    primaryContainer = TwitchContainerLight,
    onPrimaryContainer = TwitchVioletDark,
    secondary = KickGreenAccessibleLight,
    onSecondary = Color.White,
    secondaryContainer = KickContainerLight,
    onSecondaryContainer = KickGreenAccessibleLight,
    tertiary = UnifiedCyanDark,
    onTertiary = Color.White,
    tertiaryContainer = UnifiedContainerLight,
    onTertiaryContainer = UnifiedCyanDark,
    background = LightBg,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightElevated,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightBg,
    surfaceContainer = LightElevated,
    surfaceContainerHigh = LightHigh,
    outline = LightOutline,
    outlineVariant = LightElevated,
    error = LiveCrimson,
    onError = Color.White,
)

val StreamPulseShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun StreamPulseTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val platformColors = if (isDark) DarkPlatformColors else LightPlatformColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
            }
        }
    }

    CompositionLocalProvider(LocalPlatformColors provides platformColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = StreamPulseTypography,
            shapes = StreamPulseShapes,
            content = content,
        )
    }
}
