package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SakuraLightColorScheme = lightColorScheme(
    primary = SakuraPrimary,
    onPrimary = SakuraOnPrimary,
    primaryContainer = SakuraPrimaryContainer,
    onPrimaryContainer = SakuraOnPrimaryContainer,
    secondary = SakuraSecondary,
    onSecondary = SakuraOnSecondary,
    secondaryContainer = SakuraSecondaryContainer,
    onSecondaryContainer = SakuraOnSecondaryContainer,
    tertiary = SakuraTertiary,
    onTertiary = SakuraOnTertiary,
    tertiaryContainer = SakuraTertiaryContainer,
    onTertiaryContainer = SakuraOnTertiaryContainer,
    background = SakuraBackground,
    onBackground = SakuraOnBackground,
    surface = SakuraSurface,
    onSurface = SakuraOnSurface,
    surfaceVariant = SakuraSurfaceVariant,
    onSurfaceVariant = SakuraOnSurfaceVariant,
    outline = SakuraOutline,
    outlineVariant = SakuraOutlineVariant,
    error = SakuraError,
    errorContainer = SakuraErrorContainer,
    onErrorContainer = SakuraOnErrorContainer
)

private val SakuraDarkColorScheme = darkColorScheme(
    primary = SakuraDarkPrimary,
    onPrimary = SakuraDarkOnPrimary,
    primaryContainer = SakuraDarkPrimaryContainer,
    onPrimaryContainer = SakuraDarkOnPrimaryContainer,
    secondary = SakuraDarkSecondary,
    onSecondary = SakuraDarkOnSecondary,
    secondaryContainer = SakuraDarkSecondaryContainer,
    onSecondaryContainer = SakuraDarkOnSecondaryContainer,
    tertiary = SakuraDarkTertiary,
    onTertiary = SakuraDarkOnTertiary,
    tertiaryContainer = SakuraDarkTertiaryContainer,
    onTertiaryContainer = SakuraDarkOnTertiaryContainer,
    background = SakuraDarkBackground,
    onBackground = SakuraDarkOnBackground,
    surface = SakuraDarkSurface,
    onSurface = SakuraDarkOnSurface,
    surfaceVariant = SakuraDarkSurfaceVariant,
    onSurfaceVariant = SakuraDarkOnSurfaceVariant,
    outline = SakuraDarkOutline,
    outlineVariant = SakuraDarkOutlineVariant,
    error = SakuraError,
    errorContainer = SakuraDarkErrorContainer,
    onErrorContainer = SakuraDarkOnErrorContainer
)

val SakuraShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SakuraTalkTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SakuraDarkColorScheme else SakuraLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SakuraTypography,
        shapes = SakuraShapes,
        content = content
    )
}
