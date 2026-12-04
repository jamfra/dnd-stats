package com.dndstats.android.ui.charactersheet

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.dndstats.usecases.GetCharacterSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CharacterSheetScreen(
    viewModel: CharacterSheetViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToEdit: () -> Unit,
    onNavigateToAddWeapon: () -> Unit,
    onNavigateToEditWeapon: (String) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()

    LifecycleResumeEffect(viewModel) {
        viewModel.loadSheet()
        onPauseOrDispose { }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Character Sheet") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
        floatingActionButton = {
            if (uiState is CharacterSheetUiState.Success) {
                FloatingActionButton(onClick = onNavigateToEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit character")
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (val state = uiState) {
                is CharacterSheetUiState.Loading ->
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))

                is CharacterSheetUiState.Error ->
                    Text(
                        text = state.message,
                        modifier = Modifier.align(Alignment.Center),
                        color = MaterialTheme.colorScheme.error,
                    )

                is CharacterSheetUiState.Success -> {
                    CharacterSheetContent(
                        sheet = state.sheet,
                        onAddWeapon = onNavigateToAddWeapon,
                        onEditWeapon = onNavigateToEditWeapon,
                        onDeleteWeapon = viewModel::requestDeleteWeapon,
                    )
                    state.pendingDeleteWeapon?.let { weapon ->
                        AlertDialog(
                            onDismissRequest = viewModel::cancelDeleteWeapon,
                            title = { Text("Delete weapon") },
                            text = { Text("Are you sure you want to delete ${weapon.name}?") },
                            confirmButton = {
                                TextButton(onClick = viewModel::confirmDeleteWeapon) { Text("Delete") }
                            },
                            dismissButton = {
                                TextButton(onClick = viewModel::cancelDeleteWeapon) { Text("Cancel") }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CharacterSheetContent(
    sheet: GetCharacterSheet.CharacterSheet,
    onAddWeapon: () -> Unit,
    onEditWeapon: (String) -> Unit,
    onDeleteWeapon: (String) -> Unit,
) {
    val profSign = formatModifier(sheet.proficiencyBonus)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        // ── Info panel ──────────────────────────────────────────────────────
        SectionHeader("Character Info")
        InfoRow("Name", sheet.name)
        InfoRow("Species", sheet.species)
        InfoRow("Class", sheet.characterClass)
        InfoRow("Level", sheet.level.toString())

        // ── Vitals ──────────────────────────────────────────────────────────
        SectionHeader("Vitals")
        InfoRow("Proficiency bonus", profSign)
        InfoRow("Hit points", sheet.hitpoints.toString())
        InfoRow("Armour class", sheet.armourClass.toString())

        // ── Ability Scores ──────────────────────────────────────────────────
        SectionHeader("Ability Scores")
        listOf("strength", "dexterity", "constitution", "intelligence", "wisdom", "charisma").forEach { key ->
            val stat = sheet.abilityScores[key] ?: return@forEach
            InfoRow(key.replaceFirstChar { it.uppercase() }, "${stat.score} (${formatModifier(stat.modifier)})")
        }

        // ── Saving Throws ───────────────────────────────────────────────────
        SectionHeader("Saving Throws")
        listOf("strength", "dexterity", "constitution", "intelligence", "wisdom", "charisma").forEach { key ->
            val stat = sheet.abilityScores[key] ?: return@forEach
            val profStr = if (stat.proficient) " ✦" else ""
            InfoRow(key.replaceFirstChar { it.uppercase() }, "${formatModifier(stat.savingThrow)}$profStr")
        }

        // ── Weapons ─────────────────────────────────────────────────────────
        SectionHeader("Weapons")
        if (sheet.weapons.isEmpty()) {
            Text("No weapons", style = MaterialTheme.typography.bodyMedium)
        } else {
            sheet.weapons.forEach { weapon ->
                WeaponRow(
                    weapon = weapon,
                    onEdit = { onEditWeapon(weapon.id) },
                    onDelete = { onDeleteWeapon(weapon.id) },
                )
            }
        }
        TextButton(onClick = onAddWeapon) {
            Icon(Icons.Default.Add, contentDescription = null)
            Text("Add weapon")
        }
    }
}

@Composable
private fun WeaponRow(
    weapon: GetCharacterSheet.WeaponSummary,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(weapon.name, style = MaterialTheme.typography.titleMedium)
            Text(weaponDetails(weapon), style = MaterialTheme.typography.bodySmall)
        }
        IconButton(onClick = onEdit) {
            Icon(Icons.Default.Edit, contentDescription = "Edit ${weapon.name}")
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Default.Delete, contentDescription = "Delete ${weapon.name}")
        }
    }
}

private fun weaponDetails(weapon: GetCharacterSheet.WeaponSummary): String {
    val magic = if (weapon.magicBonus > 0) " · +${weapon.magicBonus} magic" else ""
    val proficiency = if (weapon.proficient) " · proficient" else ""
    return "${weapon.damageDice} ${weapon.damageType} · ${weapon.ability}$magic$proficiency"
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    Text(
        text = "$label: $value",
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(vertical = 2.dp),
    )
}

private fun formatModifier(value: Int) = if (value >= 0) "+$value" else "$value"
