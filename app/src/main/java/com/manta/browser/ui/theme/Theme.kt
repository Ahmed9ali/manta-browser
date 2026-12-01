package com.manta.browser.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = MantaPrimary,
    onPrimary = MantaOnPrimary,
    primaryContainer = MantaPrimaryVariant,
    onPrimaryContainer = MantaOnPrimary,
    secondary = MantaPrimary,
    onSecondary = MantaOnPrimary,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHigh,
    surfaceTint = androidx.compose.ui.graphics.Color.Transparent
)

private val AmoledColorScheme = darkColorScheme(
    primary = MantaPrimary,
    onPrimary = MantaOnPrimary,
    primaryContainer = MantaPrimaryVariant,
    onPrimaryContainer = MantaOnPrimary,
    secondary = MantaPrimary,
    onSecondary = MantaOnPrimary,
    background = AmoledBackground,
    onBackground = DarkTextPrimary,
    surface = AmoledSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = AmoledSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = AmoledOutline,
    surfaceContainerLowest = AmoledBackground,
    surfaceContainerLow = AmoledSurface,
    surfaceContainer = AmoledSurfaceContainer,
    surfaceContainerHigh = AmoledSurfaceContainerHigh,
    surfaceContainerHighest = AmoledSurfaceContainerHigh,
    surfaceTint = androidx.compose.ui.graphics.Color.Transparent
)

private val LightColorScheme = lightColorScheme(
    primary = MantaPrimary,
    onPrimary = MantaOnPrimary,
    primaryContainer = MantaPrimaryVariant,
    onPrimaryContainer = MantaOnPrimary,
    secondary = MantaPrimary,
    onSecondary = MantaOnPrimary,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    surfaceContainerLowest = LightBackground,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHigh,
    surfaceTint = androidx.compose.ui.graphics.Color.Transparent
)

@Composable
fun MantaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    isAmoled: Boolean = false,
    dynamicColor: Boolean = false,
    accentColor: androidx.compose.ui.graphics.Color? = null,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val effectiveAccent = accentColor ?: androidx.compose.runtime.remember(context) {
        try {
            androidx.compose.ui.graphics.Color(AccentColorManager.getAccentColor(context))
        } catch (_: Exception) {
            MantaPrimary
        }
    }

    val baseScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        isAmoled && darkTheme -> AmoledColorScheme
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val colorScheme = baseScheme.copy(
        primary = effectiveAccent,
        secondary = effectiveAccent,
        primaryContainer = effectiveAccent.copy(alpha = 0.2f),
        surfaceTint = androidx.compose.ui.graphics.Color.Transparent
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.background.toArgb()
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MantaTypography,
        shapes = MantaShapes,
        content = content
    )
}
