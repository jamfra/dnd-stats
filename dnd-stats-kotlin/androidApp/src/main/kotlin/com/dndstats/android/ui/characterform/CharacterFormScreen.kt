package com.dndstats.android.ui.characterform

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import com.dndstats.android.ui.components.BackTopBar
import com.dndstats.android.ui.components.FormTextField
import com.dndstats.android.ui.components.OptionDropdown
import com.dndstats.android.ui.components.SaveButton
import com.dndstats.android.ui.components.ValidationErrors
import com.dndstats.usecases.CharacterInput
import kotlin.uuid.Uuid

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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            ) {
                ValidationErrors(uiState.validationErrors)
                CharacterDetailsFields(uiState, viewModel)
                Spacer(modifier = Modifier.height(16.dp))
                AbilityScoreFields(uiState, viewModel)
                Spacer(modifier = Modifier.height(16.dp))
                FormTextField(
                    value = uiState.armourClassOverride,
                    onValueChange = viewModel::onArmourClassOverrideChange,
                    label = "Armour Class Override (optional, 1–30)",
                    numeric = true,
                )
                Spacer(modifier = Modifier.height(16.dp))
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
    FormTextField(value = uiState.name, onValueChange = viewModel::onNameChange, label = "Name *")
    Spacer(modifier = Modifier.height(8.dp))
    FormTextField(value = uiState.species, onValueChange = viewModel::onSpeciesChange, label = "Species")
    Spacer(modifier = Modifier.height(8.dp))
    OptionDropdown(
        label = "Class *",
        selected = uiState.characterClass,
        options = CharacterInput.AVAILABLE_CLASSES,
        onSelected = viewModel::onClassChange,
    )
    Spacer(modifier = Modifier.height(8.dp))
    FormTextField(value = uiState.level, onValueChange = viewModel::onLevelChange, label = "Level (1–20) *", numeric = true)
}

@Composable
private fun AbilityScoreFields(uiState: CharacterFormUiState, viewModel: CharacterFormViewModel) {
    Text("Ability Scores (1–30)", style = MaterialTheme.typography.titleMedium)
    Spacer(modifier = Modifier.height(8.dp))
    AbilityScoreField("Strength", uiState.strength, viewModel::onStrengthChange)
    AbilityScoreField("Dexterity", uiState.dexterity, viewModel::onDexterityChange)
    AbilityScoreField("Constitution", uiState.constitution, viewModel::onConstitutionChange)
    AbilityScoreField("Intelligence", uiState.intelligence, viewModel::onIntelligenceChange)
    AbilityScoreField("Wisdom", uiState.wisdom, viewModel::onWisdomChange)
    AbilityScoreField("Charisma", uiState.charisma, viewModel::onCharismaChange)
}

@Composable
private fun AbilityScoreField(label: String, value: String, onValueChange: (String) -> Unit) {
    FormTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        numeric = true,
    )
}
