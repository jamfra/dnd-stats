package com.dndstats.presentation.views

import com.dndstats.presentation.label
import com.dndstats.usecases.sheet.WeaponSummary
import kotlinx.html.*
import kotlin.uuid.Uuid

internal fun FlowContent.weaponTable(id: Uuid, weapons: List<WeaponSummary>, equippedId: Uuid?) =
    div(classes = "table-scroll") {
        table(classes = "weapon-table") {
            thead {
                tr {
                    th { +"Weapon" }
                    th(classes = "num") { +"Attack" }
                    th { +"Damage" }
                    th { span(classes = "visually-hidden") { +"Actions" } }
                }
            }
            tbody {
                weapons.forEach { weapon -> weaponRow(id, weapon, equipped = weapon.id == equippedId) }
            }
        }
    }

private fun TBODY.weaponRow(id: Uuid, weapon: WeaponSummary, equipped: Boolean) = tr {
    attributes["data-weapon-id"] = "${weapon.id}"
    td {
        a(href = "/character/$id/weapons/${weapon.id}/edit", classes = "name") { +weapon.name }
        div(classes = "detail") { +weaponDetail(weapon) }
    }
    td(classes = "num attack") { +signed(weapon.attackBonus) }
    td(classes = "num damage") { +"${damage(weapon.damageDice, weapon.damageBonus)} ${weapon.damageType.label()}" }
    td(classes = "row-actions") {
        if (equipped) {
            span(classes = "equipped-marker label") { +"Equipped" }
        } else {
            postButton("/character/$id/weapons/${weapon.id}/equip", "Equip", outline = true)
        }
        postButton("/character/$id/weapons/${weapon.id}/delete", "Delete", outline = true)
    }
}

private fun weaponDetail(weapon: WeaponSummary): String = buildList {
    add("${weapon.damageDice} ${weapon.damageType.label()}")
    add(weapon.ability.label())
    if (weapon.magicBonus > 0) add("+${weapon.magicBonus} magic")
    if (!weapon.proficient) add("not proficient")
}.joinToString(" · ")

internal fun FlowContent.postButton(action: String, label: String, outline: Boolean = false) =
    form(action = action, method = FormMethod.post, classes = "inline") {
        submitInput(classes = if (outline) "outline" else null) { value = label }
    }
