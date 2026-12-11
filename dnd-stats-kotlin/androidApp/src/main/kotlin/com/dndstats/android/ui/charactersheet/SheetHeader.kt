package com.dndstats.android.ui.charactersheet

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dndstats.android.ui.components.Label
import com.dndstats.android.ui.components.LedgerOutlinedButton
import com.dndstats.android.ui.components.Vital
import com.dndstats.android.ui.components.ruleBelow
import com.dndstats.android.ui.components.signed
import com.dndstats.android.ui.label
import com.dndstats.android.ui.theme.LedgerText
import com.dndstats.usecases.sheet.CharacterSheet

@Composable
fun SheetHeader(sheet: CharacterSheet, actions: SheetActions, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column {
            Text(sheet.name, style = MaterialTheme.typography.headlineSmall)
            Text(
                "${sheet.species} ${sheet.characterClass.label()} · Level ${sheet.level}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Vital("AC", "${sheet.armourClass}", Modifier.weight(1f))
            HitPointsVital(sheet, Modifier.weight(1f))
            val combat = sheet.combat
            if (combat == null) {
                Vital("Prof", signed(sheet.proficiencyBonus), Modifier.weight(1f))
            } else {
                Vital("Round", "${combat.round}", Modifier.weight(1f))
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LedgerOutlinedButton(onClick = actions.play.hitPoints.onDamage, modifier = Modifier.weight(1f)) { Text("− Damage") }
            LedgerOutlinedButton(onClick = actions.play.hitPoints.onHeal, modifier = Modifier.weight(1f)) { Text("+ Heal") }
        }
        ConditionsRow(sheet.conditions, actions.play.conditions)
    }
}

@Composable
private fun HitPointsVital(sheet: CharacterSheet, modifier: Modifier) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val label = if (sheet.temporaryHitpoints > 0) "HP · temp ${sheet.temporaryHitpoints}" else "HP"
    val fraction = if (sheet.hitpoints > 0) sheet.currentHitpoints.toFloat() / sheet.hitpoints else 0f
    Column(
        modifier = modifier
            .ruleBelow(MaterialTheme.colorScheme.onSurface)
            .padding(bottom = 6.dp)
            .semantics {
                contentDescription = "Hit points ${sheet.currentHitpoints} of ${sheet.hitpoints}" +
                    if (sheet.temporaryHitpoints > 0) ", ${sheet.temporaryHitpoints} temporary" else ""
            },
    ) {
        Label(label)
        Text(
            buildAnnotatedString {
                append("${sheet.currentHitpoints}")
                withStyle(SpanStyle(fontSize = 12.sp, color = muted)) { append("/${sheet.hitpoints}") }
            },
            style = LedgerText.bigNumber,
        )
        Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(MaterialTheme.colorScheme.outlineVariant)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(3.dp)
                    .background(MaterialTheme.colorScheme.onSurface),
            )
        }
    }
}
