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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import com.dndstats.android.ui.components.LedgerButton
import com.dndstats.android.ui.components.LedgerOutlinedButton
import com.dndstats.android.ui.components.LedgerRow
import com.dndstats.android.ui.components.ResourcePips
import com.dndstats.android.ui.components.SectionHeader
import com.dndstats.android.ui.components.signed
import com.dndstats.android.ui.label
import com.dndstats.android.ui.theme.LedgerText
import com.dndstats.usecases.combat.CombatState
import com.dndstats.usecases.combat.Slot
import com.dndstats.usecases.sheet.CharacterSheet
import com.dndstats.usecases.sheet.FeatureSummary

private const val SPENT_ALPHA = 0.4f

@Composable
fun ActionsTab(
    sheet: CharacterSheet,
    sections: List<ActionSection>,
    actions: SheetActions,
    modifier: Modifier = Modifier
) {
    val combat = sheet.combat
    Column(modifier = modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (combat == null) {
            LedgerOutlinedButton(onClick = actions.play.combat::startCombat, modifier = Modifier.fillMaxWidth()) {
                Text("Start combat")
            }
        } else {
            TurnStrip(combat, sheet.speed, actions.play.combat)
        }
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (sections.isEmpty()) {
                EmptyActions(actions)
            } else {
                sections.forEach { section -> ActionSectionBlock(section, combat, actions) }
                LedgerButton(onClick = actions.features.onAdd, modifier = Modifier.fillMaxWidth()) { Text("Add feature") }
            }
        }
        if (combat != null) CombatButtons(actions.play.combat)
    }
}

@Composable
private fun CombatButtons(actions: CombatActions) {
    Row(modifier = Modifier.padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        LedgerOutlinedButton(onClick = actions::endCombat, modifier = Modifier.weight(1f)) { Text("End combat") }
        LedgerButton(onClick = actions::startTurn, modifier = Modifier.weight(1f)) { Text("Start turn") }
    }
}

@Composable
private fun EmptyActions(actions: SheetActions) {
    Text("Nothing to do yet. Equip a weapon or add a feature.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    TextButton(onClick = { actions.onSelectTab(SheetTab.GEAR) }) { Text("Equip a weapon") }
    TextButton(onClick = actions.features.onAdd) { Text("Add feature") }
}

@Composable
private fun ActionSectionBlock(section: ActionSection, combat: CombatState?, actions: SheetActions) {
    val aside = if (combat != null && section.spent) "used" else section.economy.limit
    Column {
        SectionHeader(section.economy.label, aside = aside)
        Column(modifier = if (section.spent) Modifier.alpha(SPENT_ALPHA) else Modifier) {
            section.rows.forEachIndexed { index, row ->
                ActionRowItem(row, section, combat, actions, showDivider = index < section.rows.lastIndex)
            }
        }
    }
}

@Composable
private fun ActionRowItem(row: ActionRow, section: ActionSection, combat: CombatState?, actions: SheetActions, showDivider: Boolean) {
    val canTick = combat != null && !section.spent
    when (row) {
        is ActionRow.Attack -> LedgerRow(
            title = "Attack · ${row.weapon}",
            detail = row.detail,
            onClick = if (canTick) ({ actions.play.combat.setSlot(Slot.ACTION, true) }) else null,
            showDivider = showDivider,
        ) {
            Text(signed(row.attackBonus), style = LedgerText.number)
        }
        is ActionRow.OpportunityAttack -> LedgerRow(
            title = "Opportunity attack",
            detail = row.weapon,
            onClick = if (canTick) ({ actions.play.combat.setSlot(Slot.REACTION, true) }) else null,
            showDivider = showDivider,
        ) {
            Text(signed(row.attackBonus), style = LedgerText.number)
        }
        is ActionRow.Feature -> FeatureRow(row.feature, actions.features, showDivider, usable = !section.spent)
        is ActionRow.Item -> LedgerRow(
            title = row.item.name,
            detail = itemDetail(row.item),
            onClick = { actions.items.onEdit(row.item.id) },
            showDivider = showDivider,
        ) {
            Text("×${row.item.count}", style = LedgerText.number)
            ItemUseButton(row.item, actions.items, enabled = !section.spent)
        }
    }
}

@Composable
private fun FeatureRow(feature: FeatureSummary, actions: FeatureActions, showDivider: Boolean, usable: Boolean) {
    LedgerRow(
        title = feature.name,
        detail = feature.recharge.label().lowercase(),
        onClick = { actions.onEdit(feature.id) },
        showDivider = showDivider,
    ) {
        ResourcePips(feature.remainingUses, feature.maxUses, onRestore = { actions.onRestore(feature.id) })
        LedgerOutlinedButton(onClick = {
            actions.onUse(feature.id)
        }, enabled = usable && feature.remainingUses > 0) { Text("Use") }
    }
}
