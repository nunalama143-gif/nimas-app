package com.nimasapp.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val NimasDarkGoldScheme = darkColorScheme(
    primary = Gold70,
    onPrimary = Onyx10,
    primaryContainer = Gold30,
    onPrimaryContainer = Gold90,
    secondary = Champagne,
    onSecondary = Onyx20,
    secondaryContainer = Onyx40,
    onSecondaryContainer = Gold90,
    tertiary = Ember,
    onTertiary = Onyx10,
    background = Onyx10,
    onBackground = Gold90,
    surface = Onyx20,
    onSurface = Gold90,
    surfaceVariant = Onyx30,
    onSurfaceVariant = Graphite,
    error = ColorError,
    onError = Onyx10
)

@Composable
fun NimasAppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NimasDarkGoldScheme,
        typography = NimasTypography,
        content = content
    )
}
