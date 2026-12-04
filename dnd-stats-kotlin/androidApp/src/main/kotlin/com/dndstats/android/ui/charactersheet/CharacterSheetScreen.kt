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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.dndstats.android.ui.components.BackTopBar
import com.dndstats.usecases.GetCharacterSheet
import kotlin.uuid.Uuid

@Composable
fun CharacterSheetScreen(
    viewModel: CharacterSheetViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToEdit: () -> Unit,
    onNavigateToAddWeapon: () -> Unit,
    onNavigateToEditWeapon: (Uuid) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()

    LifecycleResumeEffect(viewModel) {
        viewModel.loadSheet()
        onPauseOrDispose { }
    }

    Scaffold(
        topBar = { BackTopBar("Character Sheet", onNavigateBack) },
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
                        actions = WeaponActions(
                            onAdd = onNavigateToAddWeapon,
                            onEdit = onNavigateToEditWeapon,
                            onDelete = viewModel::requestDeleteWeapon,
                            onEquip = viewModel::equip,
                            onUnequip = viewModel::unequip,
                        ),
                    )
                    state.pendingDeleteWeapon?.let { weapon ->
                        DeleteWeaponDialog(weapon, onConfirm = viewModel::confirmDeleteWeapon, onDismiss = viewModel::cancelDeleteWeapon)
                    }
                }
            }
        }
    }
}

@Composable
private fun DeleteWeaponDialog(weapon: GetCharacterSheet.WeaponSummary, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete weapon") },
        text = { Text("Are you sure you want to delete ${weapon.name}?") },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Delete") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

private class WeaponActions(
    val onAdd: () -> Unit,
    val onEdit: (Uuid) -> Unit,
    val onDelete: (Uuid) -> Unit,
    val onEquip: (Uuid) -> Unit,
    val onUnequip: () -> Unit,
)

@Composable
private fun CharacterSheetContent(sheet: GetCharacterSheet.CharacterSheet, actions: WeaponActions) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
    ) {
        SectionHeader("Character Info")
        InfoRow("Name", sheet.name)
        InfoRow("Species", sheet.species)
        InfoRow("Class", sheet.characterClass)
        InfoRow("Level", sheet.level.toString())

        SectionHeader("Vitals")
        InfoRow("Proficiency bonus", formatModifier(sheet.proficiencyBonus))
        InfoRow("Hit points", sheet.hitpoints.toString())
        InfoRow("Armour class", sheet.armourClass.toString())

        AbilitySection(sheet)
        EquippedSection(sheet.equipped, actions.onUnequip)
        WeaponsSection(sheet.weapons, sheet.equipped?.weaponId, actions)
    }
}

@Composable
private fun AbilitySection(sheet: GetCharacterSheet.CharacterSheet) {
    val stats = ABILITIES.mapNotNull { key ->
        sheet.abilityScores[key]?.let { key.replaceFirstChar(Char::uppercase) to it }
    }

    SectionHeader("Ability Scores")
    stats.forEach { (label, stat) -> InfoRow(label, "${stat.score} (${formatModifier(stat.modifier)})") }

    SectionHeader("Saving Throws")
    stats.forEach { (label, stat) ->
        val profStr = if (stat.proficient) " ✦" else ""
        InfoRow(label, "${formatModifier(stat.savingThrow)}$profStr")
    }
}

@Composable
private fun EquippedSection(equipped: GetCharacterSheet.EquippedWeapon?, onUnequip: () -> Unit) {
    SectionHeader("Equipped Weapon")
    if (equipped == null) {
        Text("No weapon equipped", style = MaterialTheme.typography.bodyMedium)
        return
    }
    InfoRow("Weapon", equipped.name)
    InfoRow("Attack bonus", formatModifier(equipped.attackBonus))
    InfoRow("Damage", "${formatDamage(equipped.damageDice, equipped.damageBonus)} ${equipped.damageType}")
    TextButton(onClick = onUnequip) { Text("Unequip") }
}

@Composable
private fun WeaponsSection(weapons: List<GetCharacterSheet.WeaponSummary>, equippedId: Uuid?, actions: WeaponActions) {
    SectionHeader("Weapons")
    if (weapons.isEmpty()) {
        Text("No weapons", style = MaterialTheme.typography.bodyMedium)
    } else {
        weapons.forEach { weapon ->
            WeaponRow(
                weapon = weapon,
                equipped = weapon.id == equippedId,
                onEquip = { actions.onEquip(weapon.id) },
                onEdit = { actions.onEdit(weapon.id) },
                onDelete = { actions.onDelete(weapon.id) },
            )
        }
    }
    TextButton(onClick = actions.onAdd) {
        Icon(Icons.Default.Add, contentDescription = null)
        Text("Add weapon")
    }
}

@Composable
private fun WeaponRow(
    weapon: GetCharacterSheet.WeaponSummary,
    equipped: Boolean,
    onEquip: () -> Unit,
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
        if (equipped) {
            Text("Equipped", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp))
        } else {
            TextButton(onClick = onEquip) { Text("Equip") }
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

private val ABILITIES = listOf("strength", "dexterity", "constitution", "intelligence", "wisdom", "charisma")

private fun formatModifier(value: Int) = if (value >= 0) "+$value" else "$value"

private fun formatDamage(dice: String, bonus: Int) = when {
    bonus > 0 -> "$dice + $bonus"
    bonus < 0 -> "$dice - ${-bonus}"
    else -> dice
}
