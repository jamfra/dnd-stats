package com.dndstats.android.ui.charactersheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dndstats.android.ui.components.Vital
import com.dndstats.android.ui.components.signed
import com.dndstats.usecases.GetCharacterSheet

@Composable
fun SheetHeader(sheet: GetCharacterSheet.CharacterSheet, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column {
            Text(sheet.name, style = MaterialTheme.typography.headlineSmall)
            Text(
                "${sheet.species} ${sheet.characterClass} · Level ${sheet.level}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Vital("AC", "${sheet.armourClass}", Modifier.weight(1f))
            Vital("HP", "${sheet.hitpoints}", Modifier.weight(1f))
            Vital("Prof", signed(sheet.proficiencyBonus), Modifier.weight(1f))
        }
    }
}
