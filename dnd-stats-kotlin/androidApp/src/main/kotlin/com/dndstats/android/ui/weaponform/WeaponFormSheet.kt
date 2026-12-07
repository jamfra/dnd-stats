package com.dndstats.android.ui.weaponform

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import com.dndstats.android.ui.components.FormTextField
import com.dndstats.android.ui.components.Label
import com.dndstats.android.ui.components.LedgerButton
import com.dndstats.android.ui.components.LedgerOutlinedButton
import com.dndstats.android.ui.components.LedgerToggle
import com.dndstats.android.ui.components.OptionDropdown
import com.dndstats.android.ui.components.SegmentedControl
import com.dndstats.android.ui.components.ValidationErrors
import com.dndstats.android.ui.components.damage
import com.dndstats.android.ui.components.signed
import com.dndstats.android.ui.theme.LedgerText
import com.dndstats.usecases.PreviewAttack
import com.dndstats.usecases.WeaponInput

private val ABILITY_OPTIONS = listOf("Strength" to "STR", "Dexterity" to "DEX")
private val MAGIC_BONUS_OPTIONS = listOf("0" to "0", "1" to "+1", "2" to "+2", "3" to "+3")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeaponFormSheet(
    viewModel: WeaponFormViewModel,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState.saved) {
        if (uiState.saved) onSaved()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RectangleShape,
    ) {
        WeaponFormContent(uiState, viewModel, onDelete)
    }
}

@Composable
fun WeaponFormContent(uiState: WeaponFormUiState, actions: WeaponFormActions, onDelete: (() -> Unit)?) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 16.dp)
            .imePadding()
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(if (uiState.isEdit) "Edit weapon" else "Add weapon", style = MaterialTheme.typography.titleLarge)
        ValidationErrors(uiState.validationErrors)
        WeaponFields(uiState, actions)
        uiState.preview?.let { AttackPreviewBar(it, uiState.characterName) }
        SheetButtons(onSave = actions::submit, onDelete = onDelete, saving = uiState.isSubmitting)
    }
}

@Composable
private fun WeaponFields(uiState: WeaponFormUiState, actions: WeaponFormActions) {
    FormTextField(value = uiState.name, onValueChange = actions::onNameChange, label = "Name")
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        FormTextField(
            value = uiState.diceCount,
            onValueChange = actions::onDiceCountChange,
            label = "Dice",
            modifier = Modifier.weight(1f),
            numeric = true,
        )
        OptionDropdown(
            label = "Die",
            selected = "d${uiState.dieSize}",
            options = WeaponInput.AVAILABLE_DIE_SIZES.map { "d$it" },
            onSelected = { actions.onDieSizeChange(it.removePrefix("d").toInt()) },
            modifier = Modifier.weight(1f),
        )
    }
    OptionDropdown("Damage type", uiState.damageType, WeaponInput.AVAILABLE_DAMAGE_TYPES, actions::onDamageTypeChange)
    Label("Ability")
    SegmentedControl(ABILITY_OPTIONS, uiState.ability, actions::onAbilityChange, Modifier.fillMaxWidth())
    Label("Magic bonus")
    SegmentedControl(MAGIC_BONUS_OPTIONS, uiState.magicBonus, actions::onMagicBonusChange, Modifier.fillMaxWidth())
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Proficient", modifier = Modifier.weight(1f))
        LedgerToggle(checked = uiState.proficient, onCheckedChange = actions::onProficientChange)
    }
}

@Composable
private fun AttackPreviewBar(preview: PreviewAttack.Output.Preview, characterName: String?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.onSurface)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Label(
            characterName?.let { "For $it" } ?: "With current stats",
            color = MaterialTheme.colorScheme.outlineVariant,
            modifier = Modifier.weight(1f, fill = false).padding(end = 12.dp),
        )
        Text(
            "${signed(preview.attackBonus)} · ${damage(preview.damageDice, preview.damageBonus)}",
            style = LedgerText.number,
            color = MaterialTheme.colorScheme.surface,
        )
    }
}

@Composable
private fun SheetButtons(onSave: () -> Unit, onDelete: (() -> Unit)?, saving: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (onDelete != null) {
            LedgerOutlinedButton(onClick = onDelete, modifier = Modifier.weight(1f)) { Text("Delete") }
        }
        LedgerButton(onClick = onSave, enabled = !saving, modifier = Modifier.weight(1f)) { Text("Save") }
    }
}
