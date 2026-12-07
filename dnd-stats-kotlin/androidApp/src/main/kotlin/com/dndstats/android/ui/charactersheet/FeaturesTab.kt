package com.dndstats.android.ui.charactersheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dndstats.android.ui.components.LedgerButton
import com.dndstats.android.ui.components.LedgerOutlinedButton
import com.dndstats.android.ui.components.LedgerRow
import com.dndstats.android.ui.components.ResourcePips
import com.dndstats.usecases.GetCharacterSheet

@Composable
fun FeaturesTab(sheet: GetCharacterSheet.CharacterSheet, actions: FeatureActions, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (sheet.features.isEmpty()) {
            Text("No features yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Column {
                sheet.features.forEachIndexed { index, feature ->
                    FeatureRow(feature, actions, showDivider = index < sheet.features.lastIndex)
                }
            }
        }
        LedgerButton(onClick = actions.onAdd, modifier = Modifier.fillMaxWidth()) { Text("Add feature") }
    }
}

@Composable
private fun FeatureRow(feature: GetCharacterSheet.FeatureSummary, actions: FeatureActions, showDivider: Boolean) {
    LedgerRow(
        title = feature.name,
        detail = "${feature.actionCost} · ${feature.recharge.lowercase()}",
        onClick = { actions.onEdit(feature.id) },
        showDivider = showDivider,
    ) {
        ResourcePips(feature.remainingUses, feature.maxUses, onRestore = { actions.onRestore(feature.id) })
        LedgerOutlinedButton(onClick = { actions.onUse(feature.id) }, enabled = feature.remainingUses > 0) { Text("Use") }
    }
}
