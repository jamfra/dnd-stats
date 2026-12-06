package com.dndstats.android.ui.charactersheet

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dndstats.android.ui.components.damage
import com.dndstats.android.ui.components.signed
import com.dndstats.usecases.GetCharacterSheet
import kotlin.uuid.Uuid

@Composable
fun WeaponsTab(sheet: GetCharacterSheet.CharacterSheet, actions: WeaponActions, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
    ) {
        EquippedSection(sheet.equipped, actions.onUnequip)
        WeaponsSection(sheet.weapons, sheet.equipped?.weaponId, actions)
    }
}

@Composable
private fun EquippedSection(equipped: GetCharacterSheet.EquippedWeapon?, onUnequip: () -> Unit) {
    if (equipped == null) {
        Text("No weapon equipped", style = MaterialTheme.typography.bodyMedium)
        return
    }
    Text("Equipped: ${equipped.name}")
    Text("Attack bonus: ${signed(equipped.attackBonus)}")
    Text("Damage: ${damage(equipped.damageDice, equipped.damageBonus)} ${equipped.damageType}")
    TextButton(onClick = onUnequip) { Text("Unequip") }
}

@Composable
private fun WeaponsSection(weapons: List<GetCharacterSheet.WeaponSummary>, equippedId: Uuid?, actions: WeaponActions) {
    weapons.forEach { weapon ->
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(weapon.name, modifier = Modifier.weight(1f))
            if (weapon.id == equippedId) {
                Text("Equipped")
            } else {
                TextButton(onClick = { actions.onEquip(weapon.id) }) { Text("Equip") }
            }
            IconButton(onClick = { actions.onEdit(weapon.id) }) {
                Icon(Icons.Default.Edit, contentDescription = "Edit ${weapon.name}")
            }
            IconButton(onClick = { actions.onDelete(weapon.id) }) {
                Icon(Icons.Default.Delete, contentDescription = "Delete ${weapon.name}")
            }
        }
    }
    TextButton(onClick = actions.onAdd) {
        Icon(Icons.Default.Add, contentDescription = null)
        Text("Add weapon")
    }
}
