package com.dndstats.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.dndstats.android.ui.theme.LedgerText

const val MAX_PIPS = 6
private val PIP_SIZE = 12.dp
private val PIP_TARGET = 24.dp
private val PIP_BORDER = 1.5.dp
private const val RESTORE_LABEL = "Restore a use"

@Composable
fun ResourcePips(remaining: Int, max: Int, onRestore: (() -> Unit)?, modifier: Modifier = Modifier) {
    val description = "$remaining of $max uses left"
    if (max > MAX_PIPS) {
        Text(
            text = "$remaining/$max",
            style = LedgerText.smallNumber,
            modifier = modifier
                .restoreOnClick(onRestore, enabled = remaining < max)
                .padding(4.dp)
                .semantics { contentDescription = description },
        )
        return
    }
    val ink = MaterialTheme.colorScheme.onSurface
    Row(
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(0.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(max) { index ->
            val filled = index < remaining
            Box(
                modifier = Modifier
                    .size(PIP_TARGET)
                    .restoreOnClick(onRestore, enabled = !filled),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(PIP_SIZE)
                        .background(if (filled) ink else Color.Transparent)
                        .border(PIP_BORDER, ink),
                )
            }
        }
    }
}

private fun Modifier.restoreOnClick(onRestore: (() -> Unit)?, enabled: Boolean): Modifier =
    if (onRestore == null || !enabled) this else clickable(onClickLabel = RESTORE_LABEL, role = Role.Button, onClick = onRestore)
