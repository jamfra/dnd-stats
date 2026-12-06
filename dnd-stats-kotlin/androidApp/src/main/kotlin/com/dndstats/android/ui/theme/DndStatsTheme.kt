package com.dndstats.android.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

@Composable
fun DndStatsTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LedgerColors,
        shapes = LedgerShapes,
        typography = LedgerTypography,
        content = content,
    )
}
