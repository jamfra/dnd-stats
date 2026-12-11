package com.dndstats.android.ui.charactersheet

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dndstats.android.ui.components.Label
import com.dndstats.android.ui.components.LedgerRow
import com.dndstats.android.ui.components.ResourcePips
import com.dndstats.android.ui.components.SectionHeader
import com.dndstats.android.ui.components.ruleBelow
import com.dndstats.android.ui.components.signed
import com.dndstats.android.ui.theme.LedgerText
import com.dndstats.usecases.sheet.AbilityStat
import com.dndstats.usecases.sheet.CharacterSheet

private val ABILITIES = listOf("strength", "dexterity", "constitution", "intelligence", "wisdom", "charisma")
private val SCORE_WIDTH = 52.dp
private val MOD_WIDTH = 56.dp
private val SAVE_WIDTH = 72.dp

@Composable
fun StatsTab(sheet: CharacterSheet, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
    ) {
        LedgerRow(title = "Speed", detail = null, showDivider = false) {
            Text("${sheet.speed} ft", style = LedgerText.number)
        }
        AbilityHeaderRow()
        ABILITIES.forEach { key ->
            sheet.abilityScores[key]?.let { stat -> AbilityRow(key.replaceFirstChar(Char::uppercase), stat) }
        }
        SectionHeader("Recovery", Modifier.padding(top = 16.dp), aside = "short rest")
        LedgerRow(title = "Hit dice", detail = "d${sheet.hitDice.dieSize}", showDivider = false) {
            ResourcePips(sheet.hitDice.remaining, sheet.hitDice.total, onRestore = null)
        }
    }
}

@Composable
private fun AbilityHeaderRow() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .ruleBelow(MaterialTheme.colorScheme.onSurface)
            .padding(bottom = 6.dp),
    ) {
        Label("Ability", Modifier.weight(1f))
        Label("Score", Modifier.width(SCORE_WIDTH))
        Label("Mod", Modifier.width(MOD_WIDTH))
        Label("Save", Modifier.width(SAVE_WIDTH))
    }
}

@Composable
private fun AbilityRow(label: String, stat: AbilityStat) {
    Row(modifier = Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        Text("${stat.score}", style = LedgerText.smallNumber, modifier = Modifier.width(SCORE_WIDTH))
        Text(signed(stat.modifier), style = LedgerText.number, modifier = Modifier.width(MOD_WIDTH))
        Row(
            modifier = Modifier.width(SAVE_WIDTH),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ProficiencyDot(stat.proficient)
            Text(signed(stat.savingThrow), style = LedgerText.smallNumber, textAlign = TextAlign.Start)
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun ProficiencyDot(proficient: Boolean) {
    val ink = MaterialTheme.colorScheme.onSurface
    Box(
        modifier = Modifier
            .size(8.dp)
            .border(1.5.dp, ink, CircleShape)
            .background(if (proficient) ink else Color.Transparent, CircleShape)
            .semantics { contentDescription = if (proficient) "Proficient" else "Not proficient" },
    )
}
