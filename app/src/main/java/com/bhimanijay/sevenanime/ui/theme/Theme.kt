package com.bhimanijay.sevenanime.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import com.bhimanijay.sevenanime.ui.components.rememberIsTvDevice

private val SevenAnimeDarkColorScheme = darkColorScheme(
    primary = SevenAnimePrimary,
    onPrimary = SevenAnimeBackground,

    primaryContainer = SevenAnimeSurfaceElevated,
    onPrimaryContainer = SevenAnimeTextPrimary,

    secondary = SevenAnimeSkyBlue,
    onSecondary = SevenAnimeBackground,

    secondaryContainer = SevenAnimeSurface,
    onSecondaryContainer = SevenAnimeTextPrimary,

    tertiary = SevenAnimeNeonPink,
    onTertiary = SevenAnimeBackground,

    background = SevenAnimeBackground,
    onBackground = SevenAnimeTextPrimary,

    surface = SevenAnimeSurface,
    onSurface = SevenAnimeTextPrimary,

    surfaceVariant = SevenAnimeSurfaceVariant,
    onSurfaceVariant = SevenAnimeTextSecondary,

    outline = SevenAnimeGlassBorder,

    error = SevenAnimeError,
    onError = SevenAnimeBackground
)

@Composable
fun _7animeTheme(
    content: @Composable () -> Unit
) {
    val isTv = rememberIsTvDevice()
    MaterialTheme(
        colorScheme = SevenAnimeDarkColorScheme,
        typography = if (isTv) Typography else MobileTypography,
        content = content
    )
}
