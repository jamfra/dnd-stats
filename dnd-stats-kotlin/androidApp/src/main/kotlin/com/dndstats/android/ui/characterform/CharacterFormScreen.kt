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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dndstats.android.ui.components.BackTopBar
import com.dndstats.android.ui.components.FormTextField
import com.dndstats.android.ui.components.OptionDropdown
import com.dndstats.android.ui.components.SaveButton
import com.dndstats.android.ui.components.SectionHeader
import com.dndstats.android.ui.components.ValidationErrors
import com.dndstats.android.ui.components.signed
import com.dndstats.usecases.CharacterInput
import com.dndstats.usecases.PreviewCharacter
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

    Scaffold(topBar = { BackTopBar("Character", onNavigateBack) }) { innerPadding ->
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
                CharacterDetailsFields(uiState, viewModel)
                AbilityScoreGrid(uiState, viewModel)
                ArmourClassField(uiState, viewModel)
                DerivedSummary(uiState.preview)
                SaveButton(onClick = viewModel::submit, enabled = !uiState.isSubmitting && !uiState.isLoading)
            }

            if (uiState.isSubmitting || uiState.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
        }
    }
}

@Composable
private fun CharacterDetailsFields(uiState: CharacterFormUiState, viewModel: CharacterFormViewModel) {
    FormTextField(value = uiState.name, onValueChange = viewModel::onNameChange, label = "Name")
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        FormTextField(uiState.species, viewModel::onSpeciesChange, "Species", Modifier.weight(2f))
        FormTextField(uiState.level, viewModel::onLevelChange, "Level", Modifier.weight(1f), numeric = true)
    }
    Column {
        OptionDropdown("Class", uiState.characterClass, CharacterInput.AVAILABLE_CLASSES, viewModel::onClassChange)
        uiState.preview?.classHint()?.let { Hint(it) }
    }
}

@Composable
private fun AbilityScoreGrid(uiState: CharacterFormUiState, viewModel: CharacterFormViewModel) {
    val fields = listOf(
        AbilityField("strength", uiState.strength, viewModel::onStrengthChange),
        AbilityField("dexterity", uiState.dexterity, viewModel::onDexterityChange),
        AbilityField("constitution", uiState.constitution, viewModel::onConstitutionChange),
        AbilityField("intelligence", uiState.intelligence, viewModel::onIntelligenceChange),
        AbilityField("wisdom", uiState.wisdom, viewModel::onWisdomChange),
        AbilityField("charisma", uiState.charisma, viewModel::onCharismaChange),
    )
    SectionHeader("Ability scores")
    fields.chunked(ABILITIES_PER_ROW).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            row.forEach { field ->
                FormTextField(
                    value = field.value,
                    onValueChange = field.onChange,
                    label = field.key.take(ABILITY_ABBREVIATION).uppercase(),
                    modifier = Modifier.weight(1f),
                    numeric = true,
                    trailing = uiState.preview?.modifiers?.get(field.key)?.let(::signed),
                )
            }
        }
    }
}

private class AbilityField(val key: String, val value: String, val onChange: (String) -> Unit)

@Composable
private fun ArmourClassField(uiState: CharacterFormUiState, viewModel: CharacterFormViewModel) {
    SectionHeader("Armour class")
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Override", modifier = Modifier.weight(1f))
        Switch(checked = uiState.overrideArmourClass, onCheckedChange = viewModel::onOverrideArmourClassChange)
    }
    if (uiState.overrideArmourClass) {
        FormTextField(uiState.armourClassOverride, viewModel::onArmourClassOverrideChange, "Armour class", numeric = true)
    }
    uiState.preview?.calculatedArmourClass?.let { Hint("Calculated: $it (10 + DEX)") }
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
    val saves = savingThrowProficiencies.joinToString(" and ") { it.take(ABILITY_ABBREVIATION).uppercase() }
    return "d$die hit die · $saves saves"
}
