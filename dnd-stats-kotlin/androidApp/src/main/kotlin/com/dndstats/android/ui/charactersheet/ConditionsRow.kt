package com.dndstats.android.ui.charactersheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dndstats.android.ui.components.ChipStyle
import com.dndstats.android.ui.components.LedgerChip
import com.dndstats.android.ui.components.Stepper
import com.dndstats.android.ui.exhaustionText
import com.dndstats.android.ui.referenceText
import com.dndstats.usecases.play.ActiveConditions

private const val MAX_EXHAUSTION = 6

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConditionsRow(conditions: ActiveConditions, actions: ConditionActions, modifier: Modifier = Modifier) {
    var reference by remember { mutableStateOf<ConditionChip?>(null) }
    var editingExhaustion by remember { mutableStateOf(false) }

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        conditions.chips().forEach { chip ->
            LedgerChip(
                text = chip.label,
                onClick = { if (chip is ConditionChip.Exhaustion) editingExhaustion = true else reference = chip },
                onClickLabel = if (chip is ConditionChip.Exhaustion) "Change level" else "Show effects",
                onRemove = { actions.remove(chip) },
            )
        }
        LedgerChip(text = "+ Condition", style = ChipStyle.DASHED, onClick = actions::openAddSheet)
    }

    reference?.let { chip ->
        AlertDialog(
            onDismissRequest = { reference = null },
            title = { Text(chip.label) },
            text = { Text(chip.referenceText()) },
            confirmButton = { TextButton(onClick = { reference = null }) { Text("Close") } },
        )
    }
    if (editingExhaustion && conditions.exhaustionLevel > 0) {
        ExhaustionDialog(conditions.exhaustionLevel, actions) { editingExhaustion = false }
    }
}

@Composable
private fun ExhaustionDialog(level: Int, actions: ConditionActions, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Exhaustion") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Stepper(
                    label = "Level",
                    value = "$level",
                    onValueChange = {},
                    onDecrement = { actions.setExhaustion(level - 1) },
                    onIncrement = { actions.setExhaustion(level + 1) },
                    canIncrement = level < MAX_EXHAUSTION,
                )
                Text(exhaustionText(level))
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
    )
}
