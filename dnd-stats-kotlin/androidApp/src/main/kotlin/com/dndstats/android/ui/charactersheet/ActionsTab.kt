package com.dndstats.android.ui.charactersheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dndstats.android.ui.components.LedgerButton
import com.dndstats.android.ui.components.LedgerOutlinedButton
import com.dndstats.android.ui.components.LedgerRow
import com.dndstats.android.ui.components.ResourcePips
import com.dndstats.android.ui.components.SectionHeader
import com.dndstats.android.ui.components.signed
import com.dndstats.android.ui.theme.LedgerText
import com.dndstats.usecases.GetCharacterSheet

@Composable
fun ActionsTab(sections: List<ActionSection>, actions: SheetActions, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (sections.isEmpty()) {
            EmptyActions(actions)
        } else {
            sections.forEach { section -> ActionSectionBlock(section, actions.features) }
            LedgerButton(onClick = actions.features.onAdd, modifier = Modifier.fillMaxWidth()) { Text("Add feature") }
        }
    }
}

@Composable
private fun EmptyActions(actions: SheetActions) {
    Text("Nothing to do yet. Equip a weapon or add a feature.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    TextButton(onClick = { actions.onSelectTab(SheetTab.WEAPONS) }) { Text("Equip a weapon") }
    TextButton(onClick = actions.features.onAdd) { Text("Add feature") }
}

@Composable
private fun ActionSectionBlock(section: ActionSection, actions: FeatureActions) {
    Column {
        SectionHeader(section.economy.label, aside = section.economy.limit)
        section.rows.forEachIndexed { index, row ->
            val divider = index < section.rows.lastIndex
            when (row) {
                is ActionRow.Attack -> LedgerRow(title = "Attack · ${row.weapon}", detail = row.detail, showDivider = divider) {
                    Text(signed(row.attackBonus), style = LedgerText.number)
                }
                is ActionRow.OpportunityAttack -> LedgerRow(title = "Opportunity attack", detail = row.weapon, showDivider = divider) {
                    Text(signed(row.attackBonus), style = LedgerText.number)
                }
                is ActionRow.Feature -> FeatureRow(row.feature, actions, divider)
            }
        }
    }
}

@Composable
private fun FeatureRow(feature: GetCharacterSheet.FeatureSummary, actions: FeatureActions, showDivider: Boolean) {
    LedgerRow(
        title = feature.name,
        detail = feature.recharge.lowercase(),
        onClick = { actions.onEdit(feature.id) },
        showDivider = showDivider,
    ) {
        ResourcePips(feature.remainingUses, feature.maxUses, onRestore = { actions.onRestore(feature.id) })
        LedgerOutlinedButton(onClick = { actions.onUse(feature.id) }, enabled = feature.remainingUses > 0) { Text("Use") }
    }
}
