package com.dndstats.android.ui.charactersheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.dndstats.android.ui.components.LedgerButton
import com.dndstats.android.ui.components.LedgerOutlinedButton
import com.dndstats.android.ui.components.LedgerRow
import com.dndstats.android.ui.theme.LedgerText
import com.dndstats.usecases.GetCharacterSheet

@Composable
fun ItemsSection(items: List<GetCharacterSheet.ItemSummary>, actions: ItemActions) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (items.isEmpty()) {
            Text("No items yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Column {
                items.forEachIndexed { index, item ->
                    LedgerRow(
                        title = item.name,
                        detail = itemDetail(item),
                        onClick = { actions.onEdit(item.id) },
                        showDivider = index < items.lastIndex,
                    ) {
                        CountStepper(item, actions)
                        if (item.actionCost != null) ItemUseButton(item, actions)
                    }
                }
            }
        }
        LedgerButton(onClick = actions.onAdd, modifier = Modifier.fillMaxWidth()) { Text("Add item") }
    }
}

@Composable
fun ItemUseButton(item: GetCharacterSheet.ItemSummary, actions: ItemActions, enabled: Boolean = true) {
    LedgerOutlinedButton(onClick = { actions.onUse(item) }, enabled = enabled && item.count > 0) { Text("Use") }
}

@Composable
private fun CountStepper(item: GetCharacterSheet.ItemSummary, actions: ItemActions) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        StepButton("−", "Remove one ${item.name}", enabled = item.count > 0) { actions.onAdjust(item.id, -1) }
        Text("×${item.count}", style = LedgerText.number)
        StepButton("+", "Add one ${item.name}", enabled = true) { actions.onAdjust(item.id, 1) }
    }
}

@Composable
private fun StepButton(symbol: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.semantics { contentDescription = description }) {
        Text(symbol, style = LedgerText.number, modifier = Modifier.clearAndSetSemantics {})
    }
}

fun itemDetail(item: GetCharacterSheet.ItemSummary): String? = listOfNotNull(
    item.healing?.let { "heals $it" },
    item.actionCost,
).joinToString(" · ").ifEmpty { null }
