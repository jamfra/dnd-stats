package com.dndstats.android.ui.featureform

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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import com.dndstats.android.ui.components.FormTextField
import com.dndstats.android.ui.components.Label
import com.dndstats.android.ui.components.LedgerButton
import com.dndstats.android.ui.components.LedgerOutlinedButton
import com.dndstats.android.ui.components.PreviewBar
import com.dndstats.android.ui.components.SegmentedControl
import com.dndstats.android.ui.components.ValidationErrors
import com.dndstats.android.ui.label
import com.dndstats.usecases.AbilityOption
import com.dndstats.usecases.ActionCostOption
import com.dndstats.usecases.RechargeOption
import com.dndstats.usecases.UsesOption
import com.dndstats.usecases.features.PreviewFeature

private const val ABILITY_ABBREVIATION = 3
private val ACTION_COST_OPTIONS = ActionCostOption.entries.map {
    it to if (it == ActionCostOption.BONUS_ACTION) "Bonus" else it.label()
}
private val USES_OPTIONS = UsesOption.entries.map {
    it to if (it == UsesOption.ABILITY_MODIFIER) "Ability" else it.label()
}
private val ABILITY_OPTIONS = AbilityOption.entries.map { it to it.label().take(ABILITY_ABBREVIATION).uppercase() }
private val RECHARGE_OPTIONS = RechargeOption.entries.map { it to it.label() }

interface FeatureFormActions {
    fun onNameChange(value: String)
    fun onActionCostChange(value: ActionCostOption)
    fun onUsesChange(value: UsesOption)
    fun onFixedUsesChange(value: String)
    fun onAbilityChange(value: AbilityOption)
    fun onRechargeChange(value: RechargeOption)
    fun submit()
    fun delete()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeatureFormSheet(viewModel: FeatureFormViewModel, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState.saved) {
        if (uiState.saved) onSaved()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RectangleShape,
    ) {
        FeatureFormContent(uiState, viewModel)
    }
}

@Composable
fun FeatureFormContent(uiState: FeatureFormUiState, actions: FeatureFormActions) {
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
        Text(if (uiState.isEdit) "Edit feature" else "Add feature", style = MaterialTheme.typography.titleLarge)
        ValidationErrors(uiState.validationErrors)
        FeatureFields(uiState, actions)
        uiState.preview?.let { FeaturePreviewBar(it, uiState.characterName) }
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
            title = { Text("Delete feature") },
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
private fun FeatureFields(uiState: FeatureFormUiState, actions: FeatureFormActions) {
    FormTextField(value = uiState.name, onValueChange = actions::onNameChange, label = "Name")
    Label("Action cost")
    SegmentedControl(ACTION_COST_OPTIONS, uiState.actionCost, actions::onActionCostChange, Modifier.fillMaxWidth())
    Label("Uses")
    SegmentedControl(USES_OPTIONS, uiState.uses, actions::onUsesChange, Modifier.fillMaxWidth())
    when (uiState.uses) {
        UsesOption.FIXED ->
            FormTextField(uiState.fixedUses, actions::onFixedUsesChange, "Number of uses", numeric = true)
        UsesOption.ABILITY_MODIFIER ->
            SegmentedControl(ABILITY_OPTIONS, uiState.ability, actions::onAbilityChange, Modifier.fillMaxWidth())
        UsesOption.CHARACTER_LEVEL -> Unit
    }
    Label("Recharge")
    SegmentedControl(RECHARGE_OPTIONS, uiState.recharge, actions::onRechargeChange, Modifier.fillMaxWidth())
}

@Composable
private fun FeaturePreviewBar(preview: PreviewFeature.Output.Preview, characterName: String?) {
    val uses = if (preview.maxUses == 1) "1 use" else "${preview.maxUses} uses"
    PreviewBar(
        label = characterName?.let { "For $it" } ?: "With current stats",
        value = "$uses · ${preview.recharge.label().lowercase()}",
    )
}
