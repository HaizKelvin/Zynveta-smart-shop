package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = EmeraldDeep,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = JadeAccent,
    onSecondary = Color.White,
    secondaryContainer = JadeContainer,
    onSecondaryContainer = OnJadeContainer,
    tertiary = BrassGold,
    onTertiary = Color.White,
    tertiaryContainer = BrassContainer,
    onTertiaryContainer = OnBrassContainer,
    background = WarmCanvas,
    onBackground = InkDark,
    surface = CardWhite,
    onSurface = InkDark,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = InkMuted,
    outline = HairlineWarm,
    outlineVariant = HairlineWarm.copy(alpha = 0.65f),
    error = DeniTerracotta,
    onError = Color.White,
    errorContainer = DeniContainer,
    onErrorContainer = OnDeniContainer,
    surfaceContainerLowest = CardWhite,
    surfaceContainerLow = Color(0xFFFDFBF7),
    surfaceContainer = WarmSurfaceVariant,
    surfaceContainerHigh = Color(0xFFEBE5D9),
    surfaceContainerHighest = Color(0xFFE3DCCD)
)

private val DarkColors = darkColorScheme(
    primary = MintPrimary,
    onPrimary = Color(0xFF04261B),
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = MintLight,
    secondary = BrassBright,
    onSecondary = Color(0xFF2B1A00),
    secondaryContainer = DarkBrassContainer,
    onSecondaryContainer = BrassContainer,
    tertiary = BrassBright,
    onTertiary = Color(0xFF2B1A00),
    tertiaryContainer = DarkBrassContainer,
    onTertiaryContainer = BrassContainer,
    background = ObsidianBg,
    onBackground = MintLight,
    surface = ObsidianSurface,
    onSurface = MintLight,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = MintMuted,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutline.copy(alpha = 0.6f),
    error = DarkDeniText,
    onError = Color(0xFF431304),
    errorContainer = DarkDeniContainer,
    onErrorContainer = DarkDeniText,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = Color(0xFF1A3B30),
    surfaceContainerHighest = Color(0xFF22483B)
)

val ZynvetaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ZynvetaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ZynvetaTypography,
        shapes = ZynvetaShapes,
        content = content
    )
}
