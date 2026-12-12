package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val AmoledColorScheme = darkColorScheme(
    primary = CrimsonAccent,
    onPrimary = InkWhite,
    primaryContainer = CrimsonSoft,
    onPrimaryContainer = InkWhite,
    secondary = CyanAccent,
    onSecondary = AmoledBlack,
    secondaryContainer = CyanSoft,
    onSecondaryContainer = InkWhite,
    tertiary = VioletAccent,
    onTertiary = InkWhite,
    background = AmoledBlack,
    onBackground = InkWhite,
    surface = VoidSurface,
    onSurface = InkWhite,
    surfaceVariant = ElevatedSurface,
    onSurfaceVariant = MutedSilver,
    surfaceContainer = VoidSurface,
    surfaceContainerHigh = ElevatedSurface,
    surfaceContainerHighest = ModalSurface,
    outline = HairlineBorder,
    outlineVariant = HairlineBorder,
    error = AmberWarn,
    onError = AmoledBlack
)

@Composable
fun KomaVaultTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AmoledColorScheme,
        typography = KomaTypography,
        content = content
    )
}
