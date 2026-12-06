package com.dndstats.android.ui.theme

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

val Ink = Color(0xFF111111)
val Paper = Color(0xFFFFFFFF)
val Muted = Color(0xFF6B6B6B)
val Hairline = Color(0xFFE5E5E5)
val ErrorRed = Color(0xFFB3261E)

val LedgerColors = lightColorScheme(
    primary = Ink,
    onPrimary = Paper,
    primaryContainer = Ink,
    onPrimaryContainer = Paper,
    secondary = Ink,
    onSecondary = Paper,
    secondaryContainer = Hairline,
    onSecondaryContainer = Ink,
    tertiary = Ink,
    onTertiary = Paper,
    background = Paper,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = Paper,
    onSurfaceVariant = Muted,
    surfaceTint = Paper,
    surfaceContainerLowest = Paper,
    surfaceContainerLow = Paper,
    surfaceContainer = Paper,
    surfaceContainerHigh = Paper,
    surfaceContainerHighest = Paper,
    outline = Ink,
    outlineVariant = Hairline,
    error = ErrorRed,
    onError = Paper,
    scrim = Ink,
)
