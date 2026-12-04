package com.dndstats.presentation

import com.dndstats.presentation.responses.toResponse
import com.dndstats.presentation.views.WeaponFormValues
import com.dndstats.presentation.views.characterEditFormPage
import com.dndstats.presentation.views.characterFormPage
import com.dndstats.presentation.views.characterListPage
import com.dndstats.presentation.views.characterSheetPage
import com.dndstats.presentation.views.deleteConfirmationPage
import com.dndstats.presentation.views.weaponFormPage
import com.dndstats.usecases.AddWeapon
import com.dndstats.usecases.CharacterInput
import com.dndstats.usecases.CreateCharacter
import com.dndstats.usecases.DeleteCharacter
import com.dndstats.usecases.DeleteWeapon
import com.dndstats.usecases.EditCharacter
import com.dndstats.usecases.EditWeapon
import com.dndstats.usecases.GetCharacterSheet
import com.dndstats.usecases.WeaponInput
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.html.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Application.configureRouting(useCases: UseCases) {
    routing {
        get("/") {
            val characters = useCases.listCharacters.execute().characters
            if (call.acceptsJson()) {
                call.respond(HttpStatusCode.OK, characters.map { it.toResponse() })
            } else {
                call.respondHtml(HttpStatusCode.OK) {
                    characterListPage(characters)
                }
            }
        }

        get("/createCharacter") {
            call.respondHtml(HttpStatusCode.OK) {
                characterFormPage()
            }
        }

        post("/createCharacter") {
            val input = call.receiveParameters().toCharacterInput()
            when (val output = useCases.createCharacter.execute(CreateCharacter.Input(input))) {
                is CreateCharacter.Output.Created -> call.respondRedirect("/character/${output.id}")
                is CreateCharacter.Output.Invalid -> {
                    val messages = output.errors.map { it.message() }
                    call.respondValidationErrors(messages) { characterFormPage(errors = messages) }
                }
            }
        }

        get("/character/{id}") {
            val id = call.receiveUuid() ?: return@get
            when (val output = useCases.getCharacterSheet.execute(GetCharacterSheet.Input(id))) {
                is GetCharacterSheet.Output.Found ->
                    if (call.acceptsHtml()) {
                        call.respondHtml(HttpStatusCode.OK) { characterSheetPage(id, output.sheet) }
                    } else {
                        call.respond(HttpStatusCode.OK, output.sheet.toResponse())
                    }
                GetCharacterSheet.Output.NotFound -> call.respondCharacterNotFound(id)
            }
        }

        get("/character/{id}/edit") {
            val id = call.receiveUuid() ?: return@get
            when (val output = useCases.getCharacterSheet.execute(GetCharacterSheet.Input(id))) {
                is GetCharacterSheet.Output.Found -> call.respondHtml(
                    HttpStatusCode.OK
                ) { characterEditFormPage(id, output.sheet) }
                GetCharacterSheet.Output.NotFound -> call.respondCharacterNotFound(id)
            }
        }

        post("/character/{id}/edit") {
            val id = call.receiveUuid() ?: return@post
            val input = call.receiveParameters().toCharacterInput()
            when (val output = useCases.editCharacter.execute(EditCharacter.Input(id = id, character = input))) {
                EditCharacter.Output.Edited -> call.respondRedirect("/character/$id")
                EditCharacter.Output.NotFound -> call.respondCharacterNotFound(id)
                is EditCharacter.Output.Invalid -> {
                    val messages = output.errors.map { it.message() }
                    when (val sheet = useCases.getCharacterSheet.execute(GetCharacterSheet.Input(id))) {
                        is GetCharacterSheet.Output.Found ->
                            call.respondValidationErrors(
                                messages
                            ) { characterEditFormPage(id, sheet.sheet, errors = messages) }
                        GetCharacterSheet.Output.NotFound -> call.respondCharacterNotFound(id)
                    }
                }
            }
        }

        get("/character/{id}/delete") {
            val id = call.receiveUuid() ?: return@get
            when (val output = useCases.getCharacterSheet.execute(GetCharacterSheet.Input(id))) {
                is GetCharacterSheet.Output.Found -> call.respondHtml(
                    HttpStatusCode.OK
                ) { deleteConfirmationPage(id, output.sheet.name) }
                GetCharacterSheet.Output.NotFound -> call.respondCharacterNotFound(id)
            }
        }

        post("/character/{id}/delete") {
            val id = call.receiveUuid() ?: return@post
            when (useCases.deleteCharacter.execute(DeleteCharacter.Input(id))) {
                DeleteCharacter.Output.Deleted -> call.respondRedirect("/")
                DeleteCharacter.Output.NotFound -> call.respondCharacterNotFound(id)
            }
        }

        get("/character/{id}/weapons/new") {
            val id = call.receiveUuid() ?: return@get
            when (useCases.getCharacterSheet.execute(GetCharacterSheet.Input(id))) {
                is GetCharacterSheet.Output.Found -> call.respondHtml(HttpStatusCode.OK) {
                    weaponFormPage(id, action = "/character/$id/weapons/new", title = "Add Weapon")
                }
                GetCharacterSheet.Output.NotFound -> call.respondCharacterNotFound(id)
            }
        }

        post("/character/{id}/weapons/new") {
            val id = call.receiveUuid() ?: return@post
            val values = call.receiveWeaponForm()
            when (
                val output = useCases.addWeapon.execute(
                    AddWeapon.Input(characterId = id, weapon = values.toInput())
                )
            ) {
                is AddWeapon.Output.Added -> call.respondRedirect("/character/$id")
                AddWeapon.Output.CharacterNotFound -> call.respondCharacterNotFound(id)
                is AddWeapon.Output.Invalid -> {
                    val messages = output.errors.map { it.message() }
                    call.respondValidationErrors(messages) {
                        weaponFormPage(
                            id,
                            action = "/character/$id/weapons/new",
                            title = "Add Weapon",
                            values = values,
                            errors = messages
                        )
                    }
                }
            }
        }

        get("/character/{id}/weapons/{weaponId}/edit") {
            val id = call.receiveUuid() ?: return@get
            val weaponId = call.receiveUuid("weaponId", label = "weapon") ?: return@get
            when (val output = useCases.getCharacterSheet.execute(GetCharacterSheet.Input(id))) {
                is GetCharacterSheet.Output.Found -> {
                    val weapon = output.sheet.weapons.firstOrNull { it.id == weaponId.toString() }
                    if (weapon == null) {
                        call.respondWeaponNotFound(weaponId)
                    } else {
                        call.respondHtml(HttpStatusCode.OK) {
                            weaponFormPage(
                                id,
                                action = "/character/$id/weapons/$weaponId/edit",
                                title = "Edit Weapon",
                                values = WeaponFormValues.from(weapon),
                            )
                        }
                    }
                }
                GetCharacterSheet.Output.NotFound -> call.respondCharacterNotFound(id)
            }
        }

        post("/character/{id}/weapons/{weaponId}/edit") {
            val id = call.receiveUuid() ?: return@post
            val weaponId = call.receiveUuid("weaponId", label = "weapon") ?: return@post
            val values = call.receiveWeaponForm()
            val input = EditWeapon.Input(characterId = id, weaponId = weaponId, weapon = values.toInput())
            when (val output = useCases.editWeapon.execute(input)) {
                EditWeapon.Output.Edited -> call.respondRedirect("/character/$id")
                EditWeapon.Output.CharacterNotFound -> call.respondCharacterNotFound(id)
                EditWeapon.Output.WeaponNotFound -> call.respondWeaponNotFound(weaponId)
                is EditWeapon.Output.Invalid -> {
                    val messages = output.errors.map { it.message() }
                    call.respondValidationErrors(messages) {
                        weaponFormPage(
                            id,
                            action = "/character/$id/weapons/$weaponId/edit",
                            title = "Edit Weapon",
                            values = values,
                            errors = messages,
                        )
                    }
                }
            }
        }

        post("/character/{id}/weapons/{weaponId}/delete") {
            val id = call.receiveUuid() ?: return@post
            val weaponId = call.receiveUuid("weaponId", label = "weapon") ?: return@post
            when (useCases.deleteWeapon.execute(DeleteWeapon.Input(characterId = id, weaponId = weaponId))) {
                DeleteWeapon.Output.Deleted -> call.respondRedirect("/character/$id")
                DeleteWeapon.Output.CharacterNotFound -> call.respondCharacterNotFound(id)
                DeleteWeapon.Output.WeaponNotFound -> call.respondWeaponNotFound(weaponId)
            }
        }
    }
}

private fun Parameters.toCharacterInput(): CharacterInput {
    fun int(key: String) = this[key]?.toIntOrNull() ?: 0
    val armourClassOverride = this["armourClassOverride"]
    return CharacterInput(
        name = this["name"].orEmpty(),
        species = this["species"].orEmpty(),
        characterClass = this["characterClass"] ?: this["class"].orEmpty(),
        level = int("level"),
        abilityScores = CharacterInput.AbilityScoreInput(
            strength = int("strength"),
            dexterity = int("dexterity"),
            constitution = int("constitution"),
            intelligence = int("intelligence"),
            wisdom = int("wisdom"),
            charisma = int("charisma"),
        ),
        armourClassOverride = if (armourClassOverride.isNullOrBlank()) null else armourClassOverride.toIntOrNull() ?: -1,
    )
}

private suspend fun ApplicationCall.receiveWeaponForm(): WeaponFormValues {
    val params = receiveParameters()
    return WeaponFormValues(
        name = params["name"].orEmpty(),
        diceCount = params["diceCount"].orEmpty(),
        dieSize = params["dieSize"].orEmpty(),
        damageType = params["damageType"].orEmpty(),
        ability = params["ability"].orEmpty(),
        magicBonus = params["magicBonus"].orEmpty(),
        proficient = params["proficient"].let { it == "true" || it == "on" },
    )
}

private fun WeaponFormValues.toInput() = WeaponInput(
    name = name,
    diceCount = diceCount.toIntOrNull() ?: 0,
    dieSize = dieSize.toIntOrNull() ?: 0,
    damageType = damageType,
    ability = ability,
    magicBonus = magicBonus.toIntOrNull() ?: -1,
    proficient = proficient,
)
