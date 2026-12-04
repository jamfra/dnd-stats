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
            val profSign = if (sheet.proficiencyBonus >= 0) "+${sheet.proficiencyBonus}" else "${sheet.proficiencyBonus}"
            p { +"Proficiency bonus: $profSign" }
            p { +"Hit points: ${sheet.hitpoints}" }
            p { +"Armour class: ${sheet.armourClass}" }
        }

        div(classes = "ability-scores") {
            h2 { +"Ability Scores" }
            ul {
                val scoreNames = listOf(
                    "strength" to "Strength",
                    "dexterity" to "Dexterity",
                    "constitution" to "Constitution",
                    "intelligence" to "Intelligence",
                    "wisdom" to "Wisdom",
                    "charisma" to "Charisma",
                )
                scoreNames.forEach { (key, label) ->
                    val stat = sheet.abilityScores[key]
                    if (stat != null) {
                        val modSign = if (stat.modifier >= 0) "+${stat.modifier}" else "${stat.modifier}"
                        li { +"$label: ${stat.score} ($modSign)" }
                    }
                }
            }
        }

        div(classes = "saving-throws") {
            h2 { +"Saving Throws" }
            ul {
                val scoreNames = listOf(
                    "strength" to "Strength",
                    "dexterity" to "Dexterity",
                    "constitution" to "Constitution",
                    "intelligence" to "Intelligence",
                    "wisdom" to "Wisdom",
                    "charisma" to "Charisma",
                )
                scoreNames.forEach { (key, label) ->
                    val stat = sheet.abilityScores[key]
                    if (stat != null) {
                        val saveSign = if (stat.savingThrow >= 0) "+${stat.savingThrow}" else "${stat.savingThrow}"
                        val profStr = if (stat.proficient) " (proficient)" else ""
                        li { +"$label: $saveSign$profStr" }
                    }
                }
            }
        }

        div(classes = "weapons") {
            h2 { +"Weapons" }
            p { +"No weapon equipped" }
            if (sheet.weapons.isEmpty()) {
                p { +"No weapons" }
            } else {
                ul {
                    sheet.weapons.forEach { weapon ->
                        li(classes = "weapon") {
                            +weaponSummary(weapon)
                            +" "
                            a(href = "/character/$id/weapons/${weapon.id}/edit") { +"Edit" }
                            +" "
                            form(action = "/character/$id/weapons/${weapon.id}/delete", method = FormMethod.post) {
                                style = "display:inline"
                                submitInput { value = "Delete" }
                            }
                        }
                    }
                }
            }
            p {
                a(href = "/character/$id/weapons/new") { +"Add weapon" }
            }
        }
    }
}

fun HTML.characterSheetPage(sheet: GetCharacterSheet.CharacterSheet) =
    characterSheetPage(Uuid.random(), sheet)

private fun weaponSummary(weapon: GetCharacterSheet.WeaponSummary): String {
    val magic = if (weapon.magicBonus > 0) ", +${weapon.magicBonus} magic" else ""
    val proficiency = if (weapon.proficient) ", proficient" else ""
    return "${weapon.name}: ${weapon.damageDice} ${weapon.damageType}, ${weapon.ability}$magic$proficiency"
}
