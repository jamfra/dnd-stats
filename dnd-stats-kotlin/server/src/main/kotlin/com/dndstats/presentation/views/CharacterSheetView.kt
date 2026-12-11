package com.dndstats.presentation.views

import com.dndstats.presentation.label
import com.dndstats.usecases.sheet.AbilityStat
import com.dndstats.usecases.sheet.CharacterSheet
import com.dndstats.usecases.sheet.EquippedWeapon
import kotlinx.html.*
import kotlin.uuid.Uuid

fun HTML.characterSheetPage(id: Uuid, sheet: CharacterSheet) {
    page(sheet.name) {
        nav(classes = "topnav") {
            a(href = "/") { +"‹ Characters" }
            div(classes = "actions") {
                a(href = "/character/$id/edit", classes = "button outline") { +"Edit" }
                a(href = "/character/$id/weapons/new", classes = "button") { +"Add weapon" }
            }
        }
        sheetHeader(sheet)
        div(classes = "sheet-columns") {
            section(classes = "stats") {
                sectionHeader("Stats")
                abilityTable(sheet)
            }
            section(classes = "weapons") {
                sectionHeader("Weapons")
                weaponsSection(id, sheet)
            }
        }
    }
}

fun HTML.characterSheetPage(sheet: CharacterSheet) =
    characterSheetPage(Uuid.random(), sheet)

private fun FlowContent.sheetHeader(sheet: CharacterSheet) = header(classes = "sheet-header") {
    div(classes = "ident") {
        h1 { +sheet.name }
        p(classes = "subtitle") { +"${sheet.species} ${sheet.characterClass.label()} · Level ${sheet.level}" }
    }
    div(classes = "vitals") {
        vital("armour-class", "Armour class", "${sheet.armourClass}")
        vital("hit-points", "Hit points", "${sheet.hitpoints}")
        vital("proficiency", "Proficiency", signed(sheet.proficiencyBonus))
    }
}

private fun FlowContent.vital(stat: String, label: String, value: String) = div(classes = "vital") {
    attributes["data-stat"] = stat
    span(classes = "label") { +label }
    span(classes = "value") { +value }
}

internal fun FlowContent.sectionHeader(title: String, aside: String? = null) = div(classes = "section-header") {
    h2(classes = "label") { +title }
    if (aside != null) span(classes = "aside") { +aside }
}

private fun FlowContent.abilityTable(sheet: CharacterSheet) = table(classes = "abilities") {
    thead {
        tr {
            th { +"Ability" }
            th(classes = "num") { +"Score" }
            th(classes = "num") { +"Mod" }
            th(classes = "num") { +"Save" }
        }
    }
    tbody {
        CharacterFormValues.ABILITY_SCORES.forEach { (key, label) ->
            sheet.abilityScores[key]?.let { stat -> abilityRow(key, label, stat) }
        }
    }
}

private fun TBODY.abilityRow(key: String, label: String, stat: AbilityStat) = tr {
    attributes["data-ability"] = key
    th(classes = "name") { +label }
    td(classes = "num score") { +"${stat.score}" }
    td(classes = "num mod") { +signed(stat.modifier) }
    td(classes = "num save") {
        span(classes = if (stat.proficient) "dot on" else "dot") {
            attributes["role"] = "img"
            attributes["aria-label"] = if (stat.proficient) "Proficient" else "Not proficient"
        }
        +signed(stat.savingThrow)
    }
}

private fun FlowContent.weaponsSection(id: Uuid, sheet: CharacterSheet) {
    if (sheet.weapons.isEmpty()) {
        p(classes = "empty-state") {
            +"No weapons yet. "
            a(href = "/character/$id/weapons/new") { +"Add a weapon" }
        }
        return
    }
    equippedBlock(id, sheet.equipped)
    weaponTable(id, sheet.weapons, sheet.equipped?.weaponId)
}

private fun FlowContent.equippedBlock(id: Uuid, equipped: EquippedWeapon?) {
    if (equipped == null) {
        p(classes = "empty-state") { +"No weapon equipped. Choose one below." }
        return
    }
    div(classes = "equipped") {
        attributes["data-weapon-id"] = "${equipped.weaponId}"
        span(classes = "label") { +"Equipped" }
        h3 { +equipped.name }
        div(classes = "equipped-stats") {
            labelledValue("To hit", "to-hit", signed(equipped.attackBonus))
            labelledValue("Damage", "damage", damage(equipped.damageDice, equipped.damageBonus))
            postButton("/character/$id/weapons/unequip", "Unequip", outline = true)
        }
        span(classes = "damage-type") { +equipped.damageType.label() }
    }
}

private fun FlowContent.labelledValue(label: String, cssClass: String, value: String) = div {
    span(classes = "label") { +label }
    span(classes = "value $cssClass") { +value }
}
