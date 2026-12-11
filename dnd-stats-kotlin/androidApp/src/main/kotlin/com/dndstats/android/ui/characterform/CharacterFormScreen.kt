package com.dndstats.android.ui.characterform

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dndstats.android.ui.components.FormTextField
import com.dndstats.android.ui.components.FormTopBar
import com.dndstats.android.ui.components.LedgerToggle
import com.dndstats.android.ui.components.OptionDropdown
import com.dndstats.android.ui.components.SaveButton
import com.dndstats.android.ui.components.SectionHeader
import com.dndstats.android.ui.components.Stepper
import com.dndstats.android.ui.components.ValidationErrors
import com.dndstats.android.ui.components.signed
import com.dndstats.android.ui.label
import com.dndstats.usecases.ClassOption
import com.dndstats.usecases.character.CharacterInput
import com.dndstats.usecases.character.PreviewCharacter
import kotlin.uuid.Uuid

private const val ABILITY_ABBREVIATION = 3
private const val ABILITIES_PER_ROW = 3

@Composable
fun CharacterFormScreen(
    viewModel: CharacterFormViewModel,
    onSuccess: (Uuid) -> Unit,
    onNavigateBack: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState.submittedId) {
        uiState.submittedId?.let { onSuccess(it) }
    }
    CharacterFormContent(uiState, viewModel, onNavigateBack)
}

@Composable
fun CharacterFormContent(uiState: CharacterFormUiState, actions: CharacterFormActions, onNavigateBack: () -> Unit) {
    val canSave = !uiState.isSubmitting && !uiState.isLoading
    val title = if (uiState.isEditing) "Edit character" else "New character"
    Scaffold(
        topBar = { FormTopBar(title, onCancel = onNavigateBack, onSave = actions::submit, saveEnabled = canSave) },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ValidationErrors(uiState.validationErrors)
                CharacterDetailsFields(uiState, actions)
                AbilityScoreGrid(uiState, actions)
                ArmourClassField(uiState, actions)
                SpeedField(uiState, actions)
                DerivedSummary(uiState.preview)
                SaveButton(onClick = actions::submit, enabled = canSave)
            }

            if (uiState.isSubmitting || uiState.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
        }
    }
}

@Composable
private fun CharacterDetailsFields(uiState: CharacterFormUiState, actions: CharacterFormActions) {
    FormTextField(value = uiState.name, onValueChange = actions::onNameChange, label = "Name")
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Bottom) {
        FormTextField(uiState.species, actions::onSpeciesChange, "Species", Modifier.weight(1f))
        Stepper(
            label = "Level",
            value = uiState.level,
            onValueChange = actions::onLevelChange,
            onDecrement = actions::decrementLevel,
            onIncrement = actions::incrementLevel,
            modifier = Modifier.weight(1f),
            canDecrement = uiState.canDecrementLevel,
            canIncrement = uiState.canIncrementLevel,
        )
    }
    Column {
        OptionDropdown(
            "Class",
            uiState.characterClass?.label().orEmpty(),
            ClassOption.entries.map { it.label() },
            { label -> actions.onClassChange(ClassOption.entries.first { it.label() == label }) },
        )
        uiState.preview?.classHint()?.let { Hint(it) }
    }
}

@Composable
private fun AbilityScoreGrid(uiState: CharacterFormUiState, actions: CharacterFormActions) {
    SectionHeader("Ability scores")
    Ability.entries.chunked(ABILITIES_PER_ROW).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            row.forEach { ability ->
                FormTextField(
                    value = uiState.abilityScores[ability].orEmpty(),
                    onValueChange = { actions.onAbilityScoreChange(ability, it) },
                    label = ability.key.take(ABILITY_ABBREVIATION).uppercase(),
                    modifier = Modifier.weight(1f),
                    numeric = true,
                    trailing = uiState.preview?.modifiers?.get(ability.key)?.let(::signed),
                )
            }
        }
    }
}

@Composable
private fun ArmourClassField(uiState: CharacterFormUiState, actions: CharacterFormActions) {
    SectionHeader("Armour class")
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Override", modifier = Modifier.weight(1f))
        LedgerToggle(checked = uiState.overrideArmourClass, onCheckedChange = actions::onOverrideArmourClassChange)
    }
    if (uiState.overrideArmourClass) {
        FormTextField(uiState.armourClassOverride, actions::onArmourClassOverrideChange, "Armour class", numeric = true)
    }
    uiState.preview?.calculatedArmourClass?.let { Hint("Calculated: $it (10 + DEX)") }
}

@Composable
private fun SpeedField(uiState: CharacterFormUiState, actions: CharacterFormActions) {
    Column {
        FormTextField(uiState.speed, actions::onSpeedChange, "Speed (ft)", numeric = true)
        Hint("Walking speed, in steps of ${CharacterInput.SPEED_STEP} ft")
    }
}

@Composable
private fun DerivedSummary(preview: PreviewCharacter.Output?) {
    val parts = listOfNotNull(
        preview?.hitpoints?.let { "HP $it" },
        preview?.proficiencyBonus?.let { "Proficiency ${signed(it)}" },
    )
    if (parts.isEmpty()) return
    Text(parts.joinToString("   "), style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

private fun PreviewCharacter.Output.classHint(): String? {
    val die = hitDie ?: return null
    val saves = savingThrowProficiencies.joinToString(" and ") { it.label().take(ABILITY_ABBREVIATION).uppercase() }
    return "d$die hit die · $saves saves"
}
