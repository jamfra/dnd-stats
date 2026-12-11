package com.dndstats.presentation.views

import com.dndstats.presentation.label
import com.dndstats.usecases.ClassOption
import com.dndstats.usecases.character.CharacterInput
import com.dndstats.usecases.character.PreviewCharacter
import kotlinx.html.*
import kotlin.uuid.Uuid

fun HTML.characterFormPage(
    values: CharacterFormValues = CharacterFormValues(),
    errors: List<String> = emptyList(),
    preview: PreviewCharacter.Output? = null,
) = characterPage(
    FormPage(
        "Create Character",
        backHref = "/",
        backText = "‹ Characters",
        action = "/createCharacter",
        submitLabel = "Create character",
    ),
    values,
    errors,
    preview,
)

fun HTML.characterEditFormPage(
    characterId: Uuid,
    values: CharacterFormValues,
    errors: List<String> = emptyList(),
    preview: PreviewCharacter.Output? = null,
) = characterPage(
    FormPage(
        "Edit Character",
        backHref = "/character/$characterId",
        backText = "‹ Back to sheet",
        action = "/character/$characterId/edit",
        submitLabel = "Save",
    ),
    values,
    errors,
    preview,
)

private const val ABILITY_ABBREVIATION_LENGTH = 3
private val CLASSES = ClassOption.entries.map { it.label() }

private data class FormPage(val title: String, val backHref: String, val backText: String, val action: String, val submitLabel: String)

private fun HTML.characterPage(formPage: FormPage, values: CharacterFormValues, errors: List<String>, preview: PreviewCharacter.Output?) {
    page(formPage.title) {
        nav(classes = "topnav") { a(href = formPage.backHref) { +formPage.backText } }
        h1 { +formPage.title }
        errorList(errors)
        form(action = formPage.action, method = FormMethod.post, classes = "character-form") {
            div(classes = "field-row") {
                textField("name", "Name", values.name, CharacterInput.MAX_NAME_LENGTH)
                textField("species", "Species", values.species, CharacterInput.MAX_SPECIES_LENGTH)
            }
            div(classes = "field-row") {
                selectField("characterClass", "Class", CLASSES, values.characterClass, "Select a class") {
                    preview("class", preview?.classHint())
                }
                numberField("level", "Level", values.level, CharacterInput.LEVEL_RANGE)
                numberField("speed", "Speed (ft)", values.speed, CharacterInput.SPEED_RANGE, step = CharacterInput.SPEED_STEP) {
                    p(classes = "hint") { +"Walking speed, in steps of ${CharacterInput.SPEED_STEP} ft." }
                }
            }
            abilityScoreFields(values, preview)
            numberField(
                key = "armourClassOverride",
                label = "Armour class override",
                current = values.armourClassOverride,
                range = CharacterInput.ARMOUR_CLASS_OVERRIDE_RANGE,
            ) {
                preview("calculated-armour-class", preview?.calculatedArmourClass?.let { "Calculated: $it (10 + DEX)" })
                p(classes = "hint") { +"Leave blank to use the calculated value." }
            }
            derivedSummary(preview)
            submitInput { value = formPage.submitLabel }
        }
    }
}

private fun FlowContent.abilityScoreFields(values: CharacterFormValues, preview: PreviewCharacter.Output?) =
    fieldSet(classes = "abilities-fieldset") {
        legend { +"Ability scores" }
        div(classes = "ability-grid") {
            CharacterFormValues.ABILITY_SCORES.forEach { (key, label) ->
                numberField(key, label, values.abilityScores[key].orEmpty(), CharacterInput.ABILITY_SCORE_RANGE) {
                    preview("modifier-$key", preview?.modifiers?.get(key)?.let(::signed), classes = "modifier num")
                }
            }
        }
    }

private fun FlowContent.derivedSummary(preview: PreviewCharacter.Output?) {
    val hitpoints = preview?.hitpoints
    val proficiency = preview?.proficiencyBonus
    if (hitpoints == null && proficiency == null) return
    p(classes = "derived") {
        if (hitpoints != null) derivedValue("HP", "hit-points", "$hitpoints")
        if (proficiency != null) derivedValue("Proficiency", "proficiency", signed(proficiency))
    }
}

private fun P.derivedValue(label: String, key: String, value: String) = span {
    span(classes = "label") { +"$label " }
    span(classes = "num") {
        attributes["data-preview"] = key
        +value
    }
}

private fun PreviewCharacter.Output.classHint(): String? {
    val die = hitDie ?: return null
    val saves = savingThrowProficiencies.joinToString(" and ") { it.label().take(ABILITY_ABBREVIATION_LENGTH).uppercase() }
    return "d$die hit die · $saves saves"
}
