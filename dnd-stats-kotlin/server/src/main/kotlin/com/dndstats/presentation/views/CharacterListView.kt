package com.dndstats.presentation.views

import com.dndstats.presentation.label
import com.dndstats.usecases.character.ListCharacters
import kotlinx.html.*

fun HTML.characterListPage(characters: List<ListCharacters.CharacterSummary>) {
    page("Characters") {
        div(classes = "page-title") {
            h1 { +"Characters" }
            span(classes = "label count") { +"${characters.size}" }
            a(href = "/createCharacter", classes = "button") { +"Create character" }
        }

        if (characters.isEmpty()) {
            p(classes = "empty-state") {
                +"No characters yet. "
                a(href = "/createCharacter") { +"Create one" }
            }
        } else {
            ul(classes = "rows character-list") {
                characters.forEach { character -> characterRow(character) }
            }
        }
    }
}

private fun UL.characterRow(character: ListCharacters.CharacterSummary) = li(classes = "row") {
    attributes["data-character-id"] = "${character.id}"
    a(href = "/character/${character.id}", classes = "name") { +character.name }
    span(classes = "detail") { +"${character.species} ${character.characterClass.label()} · Level ${character.level}" }
    div(classes = "trailing") {
        span(classes = "num armour-class") { +"AC ${character.armourClass}" }
        span(classes = "num hit-points") { +"HP ${character.hitpoints}" }
        a(href = "/character/${character.id}/delete", classes = "delete") {
            +"Delete"
            span(classes = "visually-hidden") { +" ${character.name}" }
        }
    }
}
