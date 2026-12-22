package com.example.a20sight_project.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = TealPrimaryDark,
    onPrimary = Color(0xFF042929),
    primaryContainer = TealContainerDark,
    onPrimaryContainer = Color(0xFFA7EAE2),
    secondary = SageSecondaryDark,
    onSecondary = Color(0xFF102524),
    secondaryContainer = SageContainerDark,
    onSecondaryContainer = Color(0xFFC6DFDD),
    tertiary = AmberAccentDark,
    onTertiary = Color(0xFF382204),
    tertiaryContainer = AmberContainerDark,
    onTertiaryContainer = Color(0xFFFFDCAA),
    background = SurfaceDark,
    onBackground = OnSurfaceDark,
    surface = SurfaceCardDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = Color(0xFF1B2E2D),
    onSurfaceVariant = OnSurfaceMutedDark,
    outline = Color(0xFF344E4C),
    error = ErrorCoralDark,
    onError = Color(0xFF3D0C0C)
)

private val LightColorScheme = lightColorScheme(
    primary = TealPrimary,
    onPrimary = Color.White,
    primaryContainer = TealContainerLight,
    onPrimaryContainer = Color(0xFF043433),
    secondary = SageSecondary,
    onSecondary = Color.White,
    secondaryContainer = SageContainerLight,
    onSecondaryContainer = Color(0xFF142A28),
    tertiary = AmberAccent,
    onTertiary = Color.White,
    tertiaryContainer = AmberContainerLight,
    onTertiaryContainer = Color(0xFF3B2404),
    background = SurfaceLight,
    onBackground = OnSurfaceLight,
    surface = SurfaceCardLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = Color(0xFFE7F0EE),
    onSurfaceVariant = OnSurfaceMutedLight,
    outline = Color(0xFFBBD0CD),
    error = ErrorCoral,
    onError = Color.White
)

@Composable
fun _20Sight_ProjectTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
