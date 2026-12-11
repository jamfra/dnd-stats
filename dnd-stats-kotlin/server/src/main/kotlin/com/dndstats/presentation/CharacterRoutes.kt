package com.dndstats.presentation

import com.dndstats.presentation.responses.toResponse
import com.dndstats.presentation.views.CharacterFormValues
import com.dndstats.presentation.views.characterEditFormPage
import com.dndstats.presentation.views.characterFormPage
import com.dndstats.presentation.views.characterListPage
import com.dndstats.presentation.views.characterSheetPage
import com.dndstats.presentation.views.deleteConfirmationPage
import com.dndstats.usecases.character.CreateCharacter
import com.dndstats.usecases.character.DeleteCharacter
import com.dndstats.usecases.character.EditCharacter
import com.dndstats.usecases.character.ListCharacters
import com.dndstats.usecases.character.PreviewCharacter
import com.dndstats.usecases.sheet.GetCharacterSheet
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.html.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Route.characterRoutes(useCases: UseCases) {
    listCharactersRoute(useCases.listCharacters)
    createCharacterRoutes(useCases.createCharacter, useCases.previewCharacter)
    characterSheetRoute(useCases.getCharacterSheet)
    editCharacterRoutes(useCases.getCharacterSheet, useCases.editCharacter, useCases.previewCharacter)
    deleteCharacterRoutes(useCases.getCharacterSheet, useCases.deleteCharacter)
}

private fun Route.listCharactersRoute(listCharacters: ListCharacters) {
    get("/") {
        val characters = listCharacters.execute().characters
        if (call.wantsJson()) {
            call.respond(HttpStatusCode.OK, characters.map { it.toResponse() })
        } else {
            call.respondHtml(HttpStatusCode.OK) { characterListPage(characters) }
        }
    }
}

private fun PreviewCharacter.of(values: CharacterFormValues) = execute(PreviewCharacter.Input(values.toInput()))

private fun Route.createCharacterRoutes(createCharacter: CreateCharacter, previewCharacter: PreviewCharacter) {
    get("/createCharacter") {
        val values = CharacterFormValues()
        call.respondHtml(HttpStatusCode.OK) { characterFormPage(values, preview = previewCharacter.of(values)) }
    }

    post("/createCharacter") {
        val values = CharacterFormValues.from(call.receiveParameters())
        when (val output = createCharacter.execute(CreateCharacter.Input(values.toInput()))) {
            is CreateCharacter.Output.Created -> call.respondRedirect("/character/${output.id}")
            is CreateCharacter.Output.Invalid -> {
                val messages = output.errors.map { it.message() }
                call.respondValidationErrors(messages) { characterFormPage(values, messages, previewCharacter.of(values)) }
            }
        }
    }
}

private fun Route.characterSheetRoute(getCharacterSheet: GetCharacterSheet) {
    get("/character/{id}") {
        val id = call.receiveUuid() ?: return@get
        when (val output = getCharacterSheet.execute(GetCharacterSheet.Input(id))) {
            is GetCharacterSheet.Output.Found ->
                if (call.wantsJson()) {
                    call.respond(HttpStatusCode.OK, output.sheet.toResponse())
                } else {
                    call.respondHtml(HttpStatusCode.OK) { characterSheetPage(id, output.sheet) }
                }
            GetCharacterSheet.Output.NotFound -> call.respondCharacterNotFound(id)
        }
    }
}

private fun Route.editCharacterRoutes(
    getCharacterSheet: GetCharacterSheet,
    editCharacter: EditCharacter,
    previewCharacter: PreviewCharacter,
) {
    get("/character/{id}/edit") {
        val id = call.receiveUuid() ?: return@get
        when (val output = getCharacterSheet.execute(GetCharacterSheet.Input(id))) {
            is GetCharacterSheet.Output.Found -> {
                val values = CharacterFormValues.from(output.sheet)
                call.respondHtml(HttpStatusCode.OK) { characterEditFormPage(id, values, preview = previewCharacter.of(values)) }
            }
            GetCharacterSheet.Output.NotFound -> call.respondCharacterNotFound(id)
        }
    }

    post("/character/{id}/edit") {
        val id = call.receiveUuid() ?: return@post
        val values = CharacterFormValues.from(call.receiveParameters())
        when (val output = editCharacter.execute(EditCharacter.Input(id = id, character = values.toInput()))) {
            EditCharacter.Output.Edited -> call.respondRedirect("/character/$id")
            EditCharacter.Output.NotFound -> call.respondCharacterNotFound(id)
            is EditCharacter.Output.Invalid -> {
                val messages = output.errors.map { it.message() }
                call.respondValidationErrors(messages) { characterEditFormPage(id, values, messages, previewCharacter.of(values)) }
            }
        }
    }
}

private fun Route.deleteCharacterRoutes(getCharacterSheet: GetCharacterSheet, deleteCharacter: DeleteCharacter) {
    get("/character/{id}/delete") {
        val id = call.receiveUuid() ?: return@get
        when (val output = getCharacterSheet.execute(GetCharacterSheet.Input(id))) {
            is GetCharacterSheet.Output.Found -> call.respondHtml(HttpStatusCode.OK) {
                deleteConfirmationPage(id, output.sheet.name)
            }
            GetCharacterSheet.Output.NotFound -> call.respondCharacterNotFound(id)
        }
    }

    post("/character/{id}/delete") {
        val id = call.receiveUuid() ?: return@post
        when (deleteCharacter.execute(DeleteCharacter.Input(id))) {
            DeleteCharacter.Output.Deleted -> call.respondRedirect("/")
            DeleteCharacter.Output.NotFound -> call.respondCharacterNotFound(id)
        }
    }
}
