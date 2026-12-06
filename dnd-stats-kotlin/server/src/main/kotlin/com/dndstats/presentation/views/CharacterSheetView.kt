package com.dndstats.presentation.views

import com.dndstats.usecases.GetCharacterSheet
import kotlinx.html.*
import kotlin.uuid.Uuid

fun HTML.characterSheetPage(id: Uuid, sheet: GetCharacterSheet.CharacterSheet) {
    page(sheet.name) {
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
        equippedSection(id, sheet.equipped)
        weaponsSection(id, sheet.weapons, sheet.equipped?.weaponId)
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

private fun FlowContent.equippedSection(id: Uuid, equipped: GetCharacterSheet.EquippedWeapon?) = div(classes = "equipped") {
    h2 { +"Equipped Weapon" }
    if (equipped == null) {
        p { +"No weapon equipped" }
        return@div
    }
    p { +"Equipped: ${equipped.name}" }
    p { +"Attack bonus: ${signed(equipped.attackBonus)}" }
    p { +"Damage: ${damage(equipped.damageDice, equipped.damageBonus)} ${equipped.damageType}" }
    form(action = "/character/$id/weapons/unequip", method = FormMethod.post) {
        submitInput { value = "Unequip" }
    }
}

private fun FlowContent.weaponsSection(
    id: Uuid,
    weapons: List<GetCharacterSheet.WeaponSummary>,
    equippedId: Uuid?,
) = div(classes = "weapons") {
    h2 { +"Weapons" }
    if (weapons.isEmpty()) {
        p { +"No weapons" }
    } else {
        ul {
            weapons.forEach { weapon -> weaponItem(id, weapon, equipped = weapon.id == equippedId) }
        }
    }
    p {
        a(href = "/character/$id/weapons/new") { +"Add weapon" }
    }
}

private fun UL.weaponItem(id: Uuid, weapon: GetCharacterSheet.WeaponSummary, equipped: Boolean) = li(classes = "weapon") {
    +weaponSummary(weapon)
    +" "
    if (equipped) {
        +"(equipped) "
    } else {
        inlinePostButton("/character/$id/weapons/${weapon.id}/equip", "Equip")
        +" "
    }
    a(href = "/character/$id/weapons/${weapon.id}/edit") { +"Edit" }
    +" "
    inlinePostButton("/character/$id/weapons/${weapon.id}/delete", "Delete")
}

private fun FlowContent.inlinePostButton(action: String, label: String) = form(action = action, method = FormMethod.post) {
    style = "display:inline"
    submitInput { value = label }
}

private fun signed(value: Int) = if (value >= 0) "+$value" else "$value"

private fun damage(dice: String, bonus: Int) = when {
    bonus > 0 -> "$dice + $bonus"
    bonus < 0 -> "$dice - ${-bonus}"
    else -> dice
}
