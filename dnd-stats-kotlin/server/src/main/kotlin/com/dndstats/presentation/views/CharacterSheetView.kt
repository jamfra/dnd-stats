package com.dndstats.presentation.views

import com.dndstats.usecases.GetCharacterSheet
import kotlinx.html.*
import kotlin.uuid.Uuid

fun HTML.characterSheetPage(id: Uuid, sheet: GetCharacterSheet.CharacterSheet) {
    body {
        p {
            a(href = "/") { +"Back to character list" }
            +" | "
            a(href = "/character/$id/edit") { +"Edit character" }
        }

        h1 { +"Character Sheet" }

        div(classes = "basic-info") {
            h2 { +"Character Info" }
            p { +"Name: ${sheet.name}" }
            p { +"Species: ${sheet.species}" }
            p { +"Class: ${sheet.characterClass}" }
            p { +"Level: ${sheet.level}" }
        }

        div(classes = "vitals") {
            h2 { +"Vitals" }
            p { +"Proficiency bonus: ${signed(sheet.proficiencyBonus)}" }
            p { +"Hit points: ${sheet.hitpoints}" }
            p { +"Armour class: ${sheet.armourClass}" }
        }

        abilityList("ability-scores", "Ability Scores", sheet) { stat -> "${stat.score} (${signed(stat.modifier)})" }
        abilityList("saving-throws", "Saving Throws", sheet) { stat ->
            signed(stat.savingThrow) + if (stat.proficient) " (proficient)" else ""
        }
        weaponsSection(id, sheet.weapons)
    }
}

fun HTML.characterSheetPage(sheet: GetCharacterSheet.CharacterSheet) =
    characterSheetPage(Uuid.random(), sheet)

private fun weaponSummary(weapon: GetCharacterSheet.WeaponSummary): String {
    val magic = if (weapon.magicBonus > 0) ", +${weapon.magicBonus} magic" else ""
    val proficiency = if (weapon.proficient) ", proficient" else ""
    return "${weapon.name}: ${weapon.damageDice} ${weapon.damageType}, ${weapon.ability}$magic$proficiency"
}

private fun FlowContent.abilityList(
    cssClass: String,
    title: String,
    sheet: GetCharacterSheet.CharacterSheet,
    describe: (GetCharacterSheet.AbilityStat) -> String,
) = div(classes = cssClass) {
    h2 { +title }
    ul {
        CharacterFormValues.ABILITY_SCORES.forEach { (key, label) ->
            sheet.abilityScores[key]?.let { stat -> li { +"$label: ${describe(stat)}" } }
        }
    }
}

private fun FlowContent.weaponsSection(id: Uuid, weapons: List<GetCharacterSheet.WeaponSummary>) = div(classes = "weapons") {
    h2 { +"Weapons" }
    p { +"No weapon equipped" }
    if (weapons.isEmpty()) {
        p { +"No weapons" }
    } else {
        ul {
            weapons.forEach { weapon -> weaponItem(id, weapon) }
        }
    }
    p {
        a(href = "/character/$id/weapons/new") { +"Add weapon" }
    }
}

private fun UL.weaponItem(id: Uuid, weapon: GetCharacterSheet.WeaponSummary) = li(classes = "weapon") {
    +weaponSummary(weapon)
    +" "
    a(href = "/character/$id/weapons/${weapon.id}/edit") { +"Edit" }
    +" "
    form(action = "/character/$id/weapons/${weapon.id}/delete", method = FormMethod.post) {
        style = "display:inline"
        submitInput { value = "Delete" }
    }
}

private fun signed(value: Int) = if (value >= 0) "+$value" else "$value"
