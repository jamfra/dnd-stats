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

private fun HTML.characterPage(page: FormPage, values: CharacterFormValues, errors: List<String>) {
    body {
        p { a(href = page.backHref) { +page.backText } }
        h1 { +page.title }
        if (errors.isNotEmpty()) {
            div(classes = "errors") {
                errors.forEach { error -> p(classes = "error") { +error } }
            }
        }
        form(action = page.action, method = FormMethod.post) {
            textField("name", "Name", values.name, CharacterInput.MAX_NAME_LENGTH)
            textField("species", "Species", values.species, CharacterInput.MAX_SPECIES_LENGTH)
            classSelect(values.characterClass)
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
            submitInput { value = page.submitLabel }
        }
    }
}

private fun FlowContent.textField(key: String, label: String, current: String, maxChars: Int) = div {
    label {
        htmlFor = key
        +"$label: "
    }
    textInput(name = key) {
        id = key
        value = current
        maxLength = "$maxChars"
    }
}

private fun FlowContent.numberField(key: String, label: String, current: String, range: IntRange) = div {
    label {
        htmlFor = key
        +"$label: "
    }
    numberInput(name = key) {
        id = key
        min = "${range.first}"
        max = "${range.last}"
        if (current.isNotEmpty()) value = current
    }
}

private fun FlowContent.classSelect(current: String) = div {
    label {
        htmlFor = "characterClass"
        +"Class: "
    }
    select {
        id = "characterClass"
        name = "characterClass"
        option {
            value = ""
            +"Select a class"
        }
        CharacterInput.AVAILABLE_CLASSES.forEach { className ->
            option {
                value = className
                selected = className.equals(current, ignoreCase = true)
                +className
            }
        }
    }
}
