package com.dndstats.android.ui.charactersheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dndstats.android.ui.components.LedgerRow
import com.dndstats.android.ui.components.SectionHeader
import com.dndstats.android.ui.text
import com.dndstats.usecases.log.GetLog
import java.text.DateFormat
import java.util.Date

@Composable
fun LogTab(log: GetLog.Output.Found, onUndo: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (log.sessions.isEmpty()) {
            Text("Nothing has happened yet this session.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        log.sessions.forEach { session ->
            Column {
                if (!session.current) SectionHeader("Before long rest", aside = session.endedAt?.let(::formatDate))
                session.lines.forEachIndexed { index, line ->
                    LogLine(line, undoable = line.id == log.undoableEntryId, onUndo, showDivider = index < session.lines.lastIndex)
                }
            }
        }
    }
}

@Composable
private fun LogLine(line: GetLog.Line, undoable: Boolean, onUndo: () -> Unit, showDivider: Boolean) {
    LedgerRow(title = line.event.text(), detail = line.round?.let { "R$it" } ?: "—", showDivider = showDivider) {
        if (undoable) TextButton(onClick = onUndo) { Text("Undo") }
    }
}

private fun formatDate(millis: Long): String = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(millis))
