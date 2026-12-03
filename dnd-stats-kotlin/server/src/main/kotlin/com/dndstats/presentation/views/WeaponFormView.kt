package com.dndstats.presentation.views

import com.dndstats.usecases.GetCharacterSheet
import com.dndstats.usecases.WeaponInput
import kotlinx.html.*
import kotlin.uuid.Uuid

data class WeaponFormValues(
    val name: String = "",
    val diceCount: String = "1",
    val dieSize: String = "8",
    val damageType: String = "",
    val ability: String = "Strength",
    val magicBonus: String = "0",
    val proficient: Boolean = true,
) {
    companion object {
        fun from(weapon: GetCharacterSheet.WeaponDto) = WeaponFormValues(
            name = weapon.name,
            diceCount = weapon.diceCount.toString(),
            dieSize = weapon.dieSize.toString(),
            damageType = weapon.damageType,
            ability = weapon.ability,
            magicBonus = weapon.magicBonus.toString(),
            proficient = weapon.proficient,
        )
    }
}

fun HTML.weaponFormPage(
    characterId: Uuid,
    action: String,
    title: String,
    values: WeaponFormValues = WeaponFormValues(),
    errors: List<String> = emptyList(),
) {
    body {
        p {
            a(href = "/character/$characterId") { +"Back to character sheet" }
        }

        h1 { +title }

        if (errors.isNotEmpty()) {
            div(classes = "errors") {
                errors.forEach { error ->
                    p(classes = "error") { +error }
                }
            }
        }

        form(action = action, method = FormMethod.post) {
            div {
                label {
                    htmlFor = "name"
                    +"Name: "
                }
                textInput(name = "name") {
                    id = "name"
                    maxLength = "50"
                    value = values.name
                }
            }

            div {
                label {
                    htmlFor = "diceCount"
                    +"Damage dice: "
                }
                numberInput(name = "diceCount") {
                    id = "diceCount"
                    min = "1"
                    max = "10"
                    value = values.diceCount
                }
                +" d "
                select {
                    id = "dieSize"
                    name = "dieSize"
                    WeaponInput.AVAILABLE_DIE_SIZES.forEach { size ->
                        option {
                            value = "$size"
                            selected = values.dieSize == "$size"
                            +"$size"
                        }
                    }
                }
            }

            div {
                label {
                    htmlFor = "damageType"
                    +"Damage type: "
                }
                select {
                    id = "damageType"
                    name = "damageType"
                    option {
                        value = ""
                        +"Select a damage type"
                    }
                    WeaponInput.AVAILABLE_DAMAGE_TYPES.forEach { type ->
                        option {
                            value = type
                            selected = type.equals(values.damageType, ignoreCase = true)
                            +type
                        }
                    }
                }
            }

            div {
                label {
                    htmlFor = "ability"
                    +"Ability: "
                }
                select {
                    id = "ability"
                    name = "ability"
                    WeaponInput.AVAILABLE_ABILITIES.forEach { ability ->
                        option {
                            value = ability
                            selected = ability.equals(values.ability, ignoreCase = true)
                            +ability
                        }
                    }
                }
            }

            div {
                label {
                    htmlFor = "magicBonus"
                    +"Magic bonus: "
                }
                numberInput(name = "magicBonus") {
                    id = "magicBonus"
                    min = "0"
                    max = "3"
                    value = values.magicBonus
                }
            }

            div {
                label {
                    htmlFor = "proficient"
                    +"Proficient: "
                }
                checkBoxInput(name = "proficient") {
                    id = "proficient"
                    value = "true"
                    checked = values.proficient
                }
            }

            submitInput { value = "Save" }
        }
    }
}
