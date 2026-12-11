package com.dndstats.android.ui.charactersheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dndstats.android.ui.components.Label
import com.dndstats.android.ui.components.LedgerButton
import com.dndstats.android.ui.components.LedgerOutlinedButton
import com.dndstats.android.ui.components.LedgerRow
import com.dndstats.android.ui.components.SectionHeader
import com.dndstats.android.ui.components.damage
import com.dndstats.android.ui.components.ruleAbove
import com.dndstats.android.ui.components.signed
import com.dndstats.android.ui.label
import com.dndstats.android.ui.theme.LedgerText
import com.dndstats.usecases.sheet.CharacterSheet
import com.dndstats.usecases.sheet.EquippedWeapon
import com.dndstats.usecases.sheet.WeaponSummary

@Composable
fun GearTab(sheet: CharacterSheet, weapons: WeaponActions, items: ItemActions, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SectionHeader("Weapons")
        WeaponsSection(sheet, weapons)
        SectionHeader("Items")
        ItemsSection(sheet.items, items)
    }
}

@Composable
private fun WeaponsSection(sheet: CharacterSheet, actions: WeaponActions) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (sheet.weapons.isEmpty()) {
            Text("No weapons yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            sheet.equipped?.let { EquippedBlock(it, actions.onUnequip) }
                ?: Text("No weapon equipped. Choose one below.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Column {
                sheet.weapons.forEach { weapon ->
                    WeaponRow(weapon, equipped = weapon.id == sheet.equipped?.weaponId, actions)
                }
            }
        }
        LedgerButton(onClick = actions.onAdd, modifier = Modifier.fillMaxWidth()) { Text("Add weapon") }
    }
}

@Composable
private fun EquippedBlock(equipped: EquippedWeapon, onUnequip: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .ruleAbove(MaterialTheme.colorScheme.onSurface)
            .padding(top = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Label("Equipped")
        Text(equipped.name, style = MaterialTheme.typography.titleLarge)
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            LabelledNumber("To hit", signed(equipped.attackBonus))
            LabelledNumber("Damage", damage(equipped.damageDice, equipped.damageBonus))
            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                LedgerOutlinedButton(onClick = onUnequip) { Text("Unequip") }
            }
        }
        Text(equipped.damageType.label(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun LabelledNumber(label: String, value: String) {
    Column {
        Label(label)
        Text(value, style = LedgerText.bigNumber)
    }
}

@Composable
private fun WeaponRow(weapon: WeaponSummary, equipped: Boolean, actions: WeaponActions) {
    LedgerRow(title = weapon.name, detail = weaponDetail(weapon), onClick = { actions.onEdit(weapon.id) }) {
        Text(signed(weapon.attackBonus), style = LedgerText.number)
        if (equipped) {
            Label("Equipped", color = MaterialTheme.colorScheme.onSurface)
        } else {
            LedgerOutlinedButton(onClick = { actions.onEquip(weapon.id) }) { Text("Equip") }
        }
    }
}

private fun weaponDetail(weapon: WeaponSummary): String = buildList {
    add("${damage(weapon.damageDice, weapon.damageBonus)} ${weapon.damageType.label()}")
    add(weapon.ability.label().take(ABILITY_ABBREVIATION).uppercase())
    if (weapon.magicBonus > 0) add("+${weapon.magicBonus}")
    if (!weapon.proficient) add("not proficient")
}.joinToString(" · ")

private const val ABILITY_ABBREVIATION = 3
