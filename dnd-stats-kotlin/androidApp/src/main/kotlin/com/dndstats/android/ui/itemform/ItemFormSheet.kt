package com.dndstats.android.ui.itemform

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import com.dndstats.android.ui.components.FormTextField
import com.dndstats.android.ui.components.Label
import com.dndstats.android.ui.components.LedgerButton
import com.dndstats.android.ui.components.LedgerOutlinedButton
import com.dndstats.android.ui.components.LedgerToggle
import com.dndstats.android.ui.components.PreviewBar
import com.dndstats.android.ui.components.SegmentedControl
import com.dndstats.android.ui.components.ValidationErrors
import com.dndstats.android.ui.label
import com.dndstats.usecases.ActionCostOption
import com.dndstats.usecases.items.ItemInput

private val COST_OPTIONS: List<Pair<ActionCostOption?, String>> = listOf(null to "None") + ActionCostOption.entries.map {
    it to when (it) {
        ActionCostOption.BONUS_ACTION -> "Bonus"
        ActionCostOption.REACTION -> "React"
        else -> it.label()
    }
}
private val DIE_OPTIONS = ItemInput.AVAILABLE_HEALING_DIE_SIZES.map { it to "d$it" }

interface ItemFormActions {
    fun onNameChange(value: String)
    fun onCountChange(value: String)
    fun onActionCostChange(value: ActionCostOption?)
    fun onHealsChange(value: Boolean)
    fun onHealingDiceCountChange(value: String)
    fun onHealingDieSizeChange(value: Int)
    fun onHealingBonusChange(value: String)
    fun submit()
    fun delete()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemFormSheet(viewModel: ItemFormViewModel, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState.saved) {
        if (uiState.saved) onSaved()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RectangleShape,
    ) {
        ItemFormContent(uiState, viewModel)
    }
}

@Composable
fun ItemFormContent(uiState: ItemFormUiState, actions: ItemFormActions) {
    var confirmingDelete by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 16.dp)
            .imePadding()
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(if (uiState.isEdit) "Edit item" else "Add item", style = MaterialTheme.typography.titleLarge)
        ValidationErrors(uiState.validationErrors)
        ItemFields(uiState, actions)
        uiState.preview?.healing?.let { PreviewBar(label = "Heals", value = "$it (avg ${uiState.preview.healingAverage})") }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (uiState.isEdit) {
                LedgerOutlinedButton(onClick = { confirmingDelete = true }, modifier = Modifier.weight(1f)) { Text("Delete") }
            }
            LedgerButton(onClick = actions::submit, enabled = !uiState.isSubmitting, modifier = Modifier.weight(1f)) {
                Text("Save")
            }
        }
    }
    if (confirmingDelete) {
        AlertDialog(
            onDismissRequest = { confirmingDelete = false },
            title = { Text("Delete item") },
            text = { Text("Are you sure you want to delete ${uiState.name}?") },
            confirmButton = {
                TextButton(onClick = {
                    confirmingDelete = false
                    actions.delete()
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmingDelete = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ItemFields(uiState: ItemFormUiState, actions: ItemFormActions) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        FormTextField(uiState.name, actions::onNameChange, "Name", Modifier.weight(2f))
        FormTextField(uiState.count, actions::onCountChange, "Count", Modifier.weight(1f), numeric = true)
    }
    Label("Action cost")
    SegmentedControl(
        COST_OPTIONS,
        uiState.actionCost,
        actions::onActionCostChange,
        Modifier.fillMaxWidth(),
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Heals", modifier = Modifier.weight(1f))
        LedgerToggle(checked = uiState.heals, onCheckedChange = actions::onHealsChange)
    }
    if (uiState.heals) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FormTextField(uiState.healingDiceCount, actions::onHealingDiceCountChange, "Dice", Modifier.weight(1f), numeric = true)
            FormTextField(uiState.healingBonus, actions::onHealingBonusChange, "Bonus", Modifier.weight(1f), numeric = true)
        }
        SegmentedControl(DIE_OPTIONS, uiState.healingDieSize, actions::onHealingDieSizeChange, Modifier.fillMaxWidth())
    }
}
