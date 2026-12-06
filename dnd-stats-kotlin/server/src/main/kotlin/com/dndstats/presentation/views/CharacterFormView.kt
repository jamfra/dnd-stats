package com.dndstats.presentation.views

import com.dndstats.usecases.CharacterInput
import kotlinx.html.*
import kotlin.uuid.Uuid

fun HTML.characterFormPage(values: CharacterFormValues = CharacterFormValues(), errors: List<String> = emptyList()) =
    characterPage(
        FormPage(
            "Create Character",
            backHref = "/",
            backText = "Back to character list",
            action = "/createCharacter",
            submitLabel = "Submit"
        ),
        values,
        errors,
    )

fun HTML.characterEditFormPage(characterId: Uuid, values: CharacterFormValues, errors: List<String> = emptyList()) =
    characterPage(
        FormPage(
            "Edit Character",
            backHref = "/character/$characterId",
            backText = "Back to character sheet",
            action = "/character/$characterId/edit",
            submitLabel = "Save",
        ),
        values,
        errors,
    )

private data class FormPage(val title: String, val backHref: String, val backText: String, val action: String, val submitLabel: String)

private fun HTML.characterPage(formPage: FormPage, values: CharacterFormValues, errors: List<String>) {
    page(formPage.title) {
        p { a(href = formPage.backHref) { +formPage.backText } }
        h1 { +formPage.title }
        errorList(errors)
        form(action = formPage.action, method = FormMethod.post) {
            textField("name", "Name", values.name, CharacterInput.MAX_NAME_LENGTH)
            textField("species", "Species", values.species, CharacterInput.MAX_SPECIES_LENGTH)
            selectField("characterClass", "Class", CharacterInput.AVAILABLE_CLASSES, values.characterClass, placeholder = "Select a class")
            numberField("level", "Level", values.level, CharacterInput.LEVEL_RANGE)
            div {
                h2 { +"Ability Scores" }
                CharacterFormValues.ABILITY_SCORES.forEach { (key, label) ->
                    numberField(key, label, values.abilityScores[key].orEmpty(), CharacterInput.ABILITY_SCORE_RANGE)
                }
            }
            numberField(
                key = "armourClassOverride",
                label = "Armour class override",
                current = values.armourClassOverride,
                range = CharacterInput.ARMOUR_CLASS_OVERRIDE_RANGE,
            )
            submitInput { value = formPage.submitLabel }
        }
    }
}
