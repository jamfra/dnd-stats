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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dndstats.android.ui.components.LedgerOutlinedButton
import com.dndstats.android.ui.components.LedgerRow
import com.dndstats.android.ui.components.ResourcePips
import com.dndstats.android.ui.components.SectionHeader
import com.dndstats.android.ui.components.Vital
import com.dndstats.android.ui.components.signed
import com.dndstats.android.ui.label
import com.dndstats.usecases.sheet.SlotSummary
import com.dndstats.usecases.sheet.SpellcastingSummary

@Composable
fun SpellsTab(spellcasting: SpellcastingSummary, actions: SpellActions, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Vital("Save DC", "${spellcasting.saveDc}", Modifier.weight(1f))
            Vital("Spell attack", signed(spellcasting.attackBonus), Modifier.weight(1f))
            Vital("Ability", spellcasting.ability.label().take(ABILITY_ABBREVIATION).uppercase(), Modifier.weight(1f))
        }
        Column {
            SectionHeader("Spell slots", aside = spellcasting.recharge.label().lowercase())
            if (spellcasting.slots.isEmpty()) {
                Text("No spell slots at this level yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            spellcasting.slots.forEachIndexed { index, slot ->
                SlotRow(slot, spellcasting, actions, showDivider = index < spellcasting.slots.lastIndex)
            }
        }
    }
}

@Composable
private fun SlotRow(
    slot: SlotSummary,
    spellcasting: SpellcastingSummary,
    actions: SpellActions,
    showDivider: Boolean,
) {
    val name = ordinal(slot.level) + " level"
    LedgerRow(
        title = if (spellcasting.pactMagic) "Pact slots · $name" else name,
        detail = spellcasting.recharge.label().lowercase(),
        showDivider = showDivider,
    ) {
        ResourcePips(slot.remaining, slot.max, onRestore = { actions.onRestore(slot.level) })
        LedgerOutlinedButton(onClick = { actions.onSpend(slot.level) }, enabled = slot.remaining > 0) { Text("Use") }
    }
}

private const val ABILITY_ABBREVIATION = 3

private val ORDINALS = listOf("1st", "2nd", "3rd", "4th", "5th", "6th", "7th", "8th", "9th")

private fun ordinal(level: Int): String = ORDINALS.getOrElse(level - 1) { "${level}th" }
