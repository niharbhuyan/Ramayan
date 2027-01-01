package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val RamayanLightColors = lightColorScheme(
    primary = SaffronPrimary,
    onPrimary = SaffronOnPrimary,
    primaryContainer = SaffronContainer,
    onPrimaryContainer = SaffronOnContainer,
    secondary = TempleGold,
    onSecondary = TempleGoldOn,
    secondaryContainer = TempleGoldContainer,
    onSecondaryContainer = TempleGoldOnContainer,
    tertiary = SacredIndigo,
    onTertiary = SacredIndigoOn,
    tertiaryContainer = SacredIndigoContainer,
    onTertiaryContainer = SacredIndigoOnContainer,
    background = ParchmentBg,
    onBackground = InkOnParchment,
    surface = ParchmentSurface,
    onSurface = InkOnParchment,
    surfaceVariant = ParchmentSurfaceMid,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = ParchmentBg,
    surfaceContainerLow = ParchmentSurfaceLow,
    surfaceContainer = ParchmentSurfaceMid,
    surfaceContainerHigh = ParchmentSurfaceHigh,
    surfaceContainerHighest = ParchmentSurfaceHighest,
    outline = ParchmentOutline,
    outlineVariant = ParchmentOutlineVariant,
    error = CrimsonError
)

private val RamayanDarkColors = darkColorScheme(
    primary = DarkSaffronPrimary,
    onPrimary = DarkSaffronOnPrimary,
    primaryContainer = DarkSaffronContainer,
    onPrimaryContainer = DarkSaffronOnContainer,
    secondary = DarkGold,
    onSecondary = DarkGoldOn,
    secondaryContainer = DarkGoldContainer,
    onSecondaryContainer = DarkGoldOnContainer,
    tertiary = DarkIndigo,
    onTertiary = DarkIndigoOn,
    tertiaryContainer = DarkIndigoContainer,
    onTertiaryContainer = DarkIndigoOnContainer,
    background = ObsidianBg,
    onBackground = IvoryOnObsidian,
    surface = ObsidianSurface,
    onSurface = IvoryOnObsidian,
    surfaceVariant = ObsidianSurfaceMid,
    onSurfaceVariant = IvoryMuted,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurfaceLow,
    surfaceContainer = ObsidianSurfaceMid,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = ObsidianSurfaceHighest,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant,
    error = DarkCrimsonError
)

val RamayanShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun RamayanTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) RamayanDarkColors else RamayanLightColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = RamayanTypography,
        shapes = RamayanShapes,
        content = content
    )
}
