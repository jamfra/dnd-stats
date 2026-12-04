package com.dndstats.android.ui.weaponform

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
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
import com.dndstats.android.ui.components.ValidationErrors
import com.dndstats.usecases.WeaponInput

@Composable
fun WeaponFormScreen(
    viewModel: WeaponFormViewModel,
    onSaved: () -> Unit,
    onNavigateBack: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState.saved) {
        if (uiState.saved) onSaved()
    }

    Scaffold(
        topBar = { BackTopBar(if (uiState.isEdit) "Edit Weapon" else "Add Weapon", onNavigateBack) },
    ) { innerPadding ->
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
                WeaponFields(uiState, viewModel)
                Spacer(modifier = Modifier.height(16.dp))
                SaveButton(onClick = viewModel::submit, enabled = !uiState.isSubmitting)
            }

            if (uiState.isSubmitting) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
        }
    }
}

@Composable
private fun WeaponFields(uiState: WeaponFormUiState, viewModel: WeaponFormViewModel) {
    FormTextField(value = uiState.name, onValueChange = viewModel::onNameChange, label = "Name *")
    Spacer(modifier = Modifier.height(8.dp))
    DamageDiceFields(uiState, viewModel)
    Spacer(modifier = Modifier.height(8.dp))
    OptionDropdown(
        label = "Damage type *",
        selected = uiState.damageType,
        options = WeaponInput.AVAILABLE_DAMAGE_TYPES,
        onSelected = viewModel::onDamageTypeChange,
    )
    Spacer(modifier = Modifier.height(8.dp))
    OptionDropdown(
        label = "Ability",
        selected = uiState.ability,
        options = WeaponInput.AVAILABLE_ABILITIES,
        onSelected = viewModel::onAbilityChange,
    )
    Spacer(modifier = Modifier.height(8.dp))
    FormTextField(value = uiState.magicBonus, onValueChange = viewModel::onMagicBonusChange, label = "Magic bonus (0–3)", numeric = true)
    Spacer(modifier = Modifier.height(8.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Proficient", modifier = Modifier.weight(1f))
        Switch(checked = uiState.proficient, onCheckedChange = viewModel::onProficientChange)
    }
}

@Composable
private fun DamageDiceFields(uiState: WeaponFormUiState, viewModel: WeaponFormViewModel) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        FormTextField(
            value = uiState.diceCount,
            onValueChange = viewModel::onDiceCountChange,
            label = "Dice (1–10)",
            modifier = Modifier.weight(1f),
            numeric = true,
        )
        Spacer(modifier = Modifier.width(8.dp))
        OptionDropdown(
            label = "Die",
            selected = "d${uiState.dieSize}",
            options = WeaponInput.AVAILABLE_DIE_SIZES.map { "d$it" },
            onSelected = { viewModel.onDieSizeChange(it.removePrefix("d").toInt()) },
            modifier = Modifier.weight(1f),
        )
    }
}
