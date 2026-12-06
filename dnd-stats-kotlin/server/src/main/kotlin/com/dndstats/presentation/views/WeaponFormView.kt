package com.dndstats.presentation.views

import com.dndstats.usecases.WeaponInput
import kotlinx.html.*
import kotlin.uuid.Uuid

private const val MAX_NAME_LENGTH = 50
private val DICE_COUNT_RANGE = 1..10
private val MAGIC_BONUS_RANGE = 0..3

fun HTML.weaponFormPage(
    characterId: Uuid,
    action: String,
    title: String,
    values: WeaponFormValues = WeaponFormValues(),
    errors: List<String> = emptyList(),
) {
    page(title) {
        p {
            a(href = "/character/$characterId") { +"Back to character sheet" }
        }
        h1 { +title }
        errorList(errors)
        form(action = action, method = FormMethod.post) {
            textField("name", "Name", values.name, MAX_NAME_LENGTH)
            damageDiceField(values)
            selectField(
                key = "damageType",
                label = "Damage type",
                options = WeaponInput.AVAILABLE_DAMAGE_TYPES,
                current = values.damageType,
                placeholder = "Select a damage type",
            )
            selectField("ability", "Ability", WeaponInput.AVAILABLE_ABILITIES, values.ability)
            numberField("magicBonus", "Magic bonus", values.magicBonus, MAGIC_BONUS_RANGE)
            proficientField(values.proficient)
            submitInput { value = "Save" }
        }
    }
}

private fun FlowContent.damageDiceField(values: WeaponFormValues) = div {
    fieldLabel("diceCount", "Damage dice")
    numberInput(name = "diceCount") {
        id = "diceCount"
        min = "${DICE_COUNT_RANGE.first}"
        max = "${DICE_COUNT_RANGE.last}"
        value = values.diceCount
    }
    +" d "
    selectInput("dieSize", WeaponInput.AVAILABLE_DIE_SIZES.map { "$it" }, values.dieSize)
}

private fun FlowContent.proficientField(proficient: Boolean) = div {
    fieldLabel("proficient", "Proficient")
    checkBoxInput(name = "proficient") {
        id = "proficient"
        value = "true"
        checked = proficient
    }
}
