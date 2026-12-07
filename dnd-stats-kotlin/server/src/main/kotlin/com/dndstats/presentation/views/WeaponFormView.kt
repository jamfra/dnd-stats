package com.dndstats.presentation.views

import com.dndstats.usecases.PreviewAttack
import com.dndstats.usecases.WeaponInput
import kotlinx.html.*
import kotlin.uuid.Uuid

private const val MAX_NAME_LENGTH = 50
private val DICE_COUNT_RANGE = 1..10
private val MAGIC_BONUS_RANGE = 0..3
private val ABILITY_LABELS = mapOf("Strength" to "STR", "Dexterity" to "DEX")
private val ABILITY_OPTIONS = WeaponInput.AVAILABLE_ABILITIES.map { it to (ABILITY_LABELS[it] ?: it) }
private val MAGIC_BONUS_OPTIONS = MAGIC_BONUS_RANGE.map { bonus -> "$bonus" to if (bonus == 0) "0" else "+$bonus" }

fun HTML.weaponFormPage(
    characterId: Uuid,
    action: String,
    title: String,
    values: WeaponFormValues = WeaponFormValues(),
    errors: List<String> = emptyList(),
    preview: PreviewAttack.Output.Preview? = null,
    characterName: String? = null,
) {
    page(title) {
        nav(classes = "topnav") { a(href = "/character/$characterId") { +"‹ Back to sheet" } }
        h1 { +title }
        errorList(errors)
        form(action = action, method = FormMethod.post, classes = "weapon-form") {
            textField("name", "Name", values.name, MAX_NAME_LENGTH)
            div(classes = "field-row") {
                damageDiceField(values)
                selectField("damageType", "Damage type", WeaponInput.AVAILABLE_DAMAGE_TYPES, values.damageType, "Select a damage type")
            }
            segmentedField("ability", "Ability", ABILITY_OPTIONS, values.ability)
            segmentedField("magicBonus", "Magic bonus", MAGIC_BONUS_OPTIONS, values.magicBonus)
            proficientField(values.proficient)
            if (preview != null) attackPreview(preview, characterName)
            submitInput { value = "Save" }
        }
    }
}

private fun FlowContent.damageDiceField(values: WeaponFormValues) = div(classes = "field") {
    fieldLabel("diceCount", "Damage dice")
    div(classes = "dice") {
        numberInput(name = "diceCount") {
            id = "diceCount"
            min = "${DICE_COUNT_RANGE.first}"
            max = "${DICE_COUNT_RANGE.last}"
            value = values.diceCount
            attributes["aria-label"] = "Number of dice"
        }
        span { +"d" }
        selectInput("dieSize", WeaponInput.AVAILABLE_DIE_SIZES.map { "$it" }, values.dieSize)
    }
}

private fun FlowContent.proficientField(proficient: Boolean) = div(classes = "field checkbox") {
    checkBoxInput(name = "proficient") {
        id = "proficient"
        value = "true"
        checked = proficient
    }
    fieldLabel("proficient", "Proficient")
}

private fun FlowContent.attackPreview(preview: PreviewAttack.Output.Preview, characterName: String?) = div(classes = "preview") {
    span(classes = "label") {
        attributes["data-preview"] = "for"
        +(characterName?.let { "For $it" } ?: "With current stats")
    }
    span(classes = "num") {
        span {
            attributes["data-preview"] = "to-hit"
            +signed(preview.attackBonus)
        }
        +" to hit · "
        span {
            attributes["data-preview"] = "damage"
            +"${damage(preview.damageDice, preview.damageBonus)} ${preview.damageType}"
        }
    }
}
