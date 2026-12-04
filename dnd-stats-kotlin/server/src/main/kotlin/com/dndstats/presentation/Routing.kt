package com.dndstats.presentation

import com.dndstats.presentation.views.WeaponFormValues
import com.dndstats.presentation.views.characterEditFormPage
import com.dndstats.presentation.views.characterFormPage
import com.dndstats.presentation.views.characterListPage
import com.dndstats.presentation.views.characterSheetPage
import com.dndstats.presentation.views.deleteConfirmationPage
import com.dndstats.presentation.views.weaponFormPage
import com.dndstats.usecases.AddWeapon
import com.dndstats.usecases.CreateCharacter
import com.dndstats.usecases.DeleteCharacter
import com.dndstats.usecases.DeleteWeapon
import com.dndstats.usecases.EditCharacter
import com.dndstats.usecases.EditWeapon
import com.dndstats.usecases.GetCharacterSheet
import com.dndstats.usecases.ValidationException
import com.dndstats.usecases.WeaponInput
import com.dndstats.usecases.WeaponNotFoundException
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.html.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.html.HTML

fun Application.configureRouting(useCases: UseCases) {
    routing {
        get("/") {
            val characters = useCases.listCharacters.execute().characters
            if (call.acceptsJson()) {
                call.respond(HttpStatusCode.OK, characters)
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
            val params = call.receiveParameters()
            val name = params["name"].orEmpty()
            val species = params["species"].orEmpty()
            val characterClass = params["characterClass"] ?: params["class"].orEmpty()
            val level = params["level"]?.toIntOrNull() ?: 0
            val strength = params["strength"]?.toIntOrNull() ?: 0
            val dexterity = params["dexterity"]?.toIntOrNull() ?: 0
            val constitution = params["constitution"]?.toIntOrNull() ?: 0
            val intelligence = params["intelligence"]?.toIntOrNull() ?: 0
            val wisdom = params["wisdom"]?.toIntOrNull() ?: 0
            val charisma = params["charisma"]?.toIntOrNull() ?: 0

            try {
                val result = useCases.createCharacter.execute(
                    CreateCharacter.Input(
                        name = name,
                        species = species,
                        characterClass = characterClass,
                        level = level,
                        abilityScores = CreateCharacter.Input.AbilityScoreInput(
                            strength = strength,
                            dexterity = dexterity,
                            constitution = constitution,
                            intelligence = intelligence,
                            wisdom = wisdom,
                            charisma = charisma,
                        ),
                    )
                )

                call.respondRedirect("/character/${result.id}")
            } catch (e: ValidationException) {
                if (call.acceptsJson()) {
                    call.respond(HttpStatusCode.BadRequest, mapOf("errors" to e.errors))
                } else {
                    call.respondHtml(HttpStatusCode.BadRequest) {
                        characterFormPage(errors = e.errors)
                    }
                }
            }
        }

        get("/character/{id}") {
            val id = call.receiveUuid() ?: return@get
            val output = useCases.getCharacterSheet.execute(
                GetCharacterSheet.Input(id = id)
            )

            if (call.acceptsHtml()) {
                call.respondHtml(HttpStatusCode.OK) {
                    characterSheetPage(id, output.sheet)
                }
            } else {
                call.respond(HttpStatusCode.OK, output.sheet)
            }
        }

        get("/character/{id}/edit") {
            val id = call.receiveUuid() ?: return@get
            val output = useCases.getCharacterSheet.execute(GetCharacterSheet.Input(id = id))
            call.respondHtml(HttpStatusCode.OK) {
                characterEditFormPage(id, output.sheet)
            }
        }

        post("/character/{id}/edit") {
            val id = call.receiveUuid() ?: return@post
            val params = call.receiveParameters()
            val name = params["name"].orEmpty()
            val species = params["species"].orEmpty()
            val characterClass = params["characterClass"] ?: params["class"].orEmpty()
            val level = params["level"]?.toIntOrNull() ?: 0
            val strength = params["strength"]?.toIntOrNull() ?: 0
            val dexterity = params["dexterity"]?.toIntOrNull() ?: 0
            val constitution = params["constitution"]?.toIntOrNull() ?: 0
            val intelligence = params["intelligence"]?.toIntOrNull() ?: 0
            val wisdom = params["wisdom"]?.toIntOrNull() ?: 0
            val charisma = params["charisma"]?.toIntOrNull() ?: 0
            val acOverrideParam = params["armorClassOverride"] ?: params["armourClassOverride"]
            val armorClassOverride = when {
                acOverrideParam.isNullOrBlank() -> null
                else -> acOverrideParam.toIntOrNull() ?: -1
            }

            try {
                useCases.editCharacter.execute(
                    EditCharacter.Input(
                        id = id,
                        name = name,
                        species = species,
                        characterClass = characterClass,
                        level = level,
                        abilityScores = EditCharacter.Input.AbilityScoreInput(
                            strength = strength,
                            dexterity = dexterity,
                            constitution = constitution,
                            intelligence = intelligence,
                            wisdom = wisdom,
                            charisma = charisma,
                        ),
                        armorClassOverride = armorClassOverride,
                    )
                )
                call.respondRedirect("/character/$id")
            } catch (e: ValidationException) {
                if (call.acceptsJson()) {
                    call.respond(HttpStatusCode.BadRequest, mapOf("errors" to e.errors))
                } else {
                    val sheet = runCatching {
                        useCases.getCharacterSheet.execute(GetCharacterSheet.Input(id)).sheet
                    }.getOrNull()
                    if (sheet != null) {
                        call.respondHtml(HttpStatusCode.BadRequest) {
                            characterEditFormPage(id, sheet, errors = e.errors)
                        }
                    } else {
                        call.respondHtml(HttpStatusCode.BadRequest) {
                            characterFormPage(errors = e.errors)
                        }
                    }
                }
            }
        }

        get("/character/{id}/delete") {
            val id = call.receiveUuid() ?: return@get
            val output = useCases.getCharacterSheet.execute(GetCharacterSheet.Input(id = id))

            call.respondHtml(HttpStatusCode.OK) {
                deleteConfirmationPage(id, output.sheet.name)
            }
        }

        post("/character/{id}/delete") {
            val id = call.receiveUuid() ?: return@post
            useCases.deleteCharacter.execute(DeleteCharacter.Input(id = id))
            call.respondRedirect("/")
        }

        get("/character/{id}/weapons/new") {
            val id = call.receiveUuid() ?: return@get
            useCases.getCharacterSheet.execute(GetCharacterSheet.Input(id = id))
            call.respondHtml(HttpStatusCode.OK) {
                weaponFormPage(id, action = "/character/$id/weapons/new", title = "Add Weapon")
            }
        }

        post("/character/{id}/weapons/new") {
            val id = call.receiveUuid() ?: return@post
            val values = call.receiveWeaponForm()
            try {
                useCases.addWeapon.execute(AddWeapon.Input(characterId = id, weapon = values.toInput()))
                call.respondRedirect("/character/$id")
            } catch (e: ValidationException) {
                call.respondWeaponErrors(e) {
                    weaponFormPage(
                        id,
                        action = "/character/$id/weapons/new",
                        title = "Add Weapon",
                        values = values,
                        errors = e.errors
                    )
                }
            }
        }

        get("/character/{id}/weapons/{weaponId}/edit") {
            val id = call.receiveUuid() ?: return@get
            val weaponId = call.receiveUuid("weaponId", label = "weapon") ?: return@get
            val sheet = useCases.getCharacterSheet.execute(GetCharacterSheet.Input(id = id)).sheet
            val weapon = sheet.weapons.firstOrNull { it.id == weaponId.toString() }
                ?: throw WeaponNotFoundException(weaponId)
            call.respondHtml(HttpStatusCode.OK) {
                weaponFormPage(
                    id,
                    action = "/character/$id/weapons/$weaponId/edit",
                    title = "Edit Weapon",
                    values = WeaponFormValues.from(weapon),
                )
            }
        }

        post("/character/{id}/weapons/{weaponId}/edit") {
            val id = call.receiveUuid() ?: return@post
            val weaponId = call.receiveUuid("weaponId", label = "weapon") ?: return@post
            val values = call.receiveWeaponForm()
            try {
                useCases.editWeapon.execute(
                    EditWeapon.Input(characterId = id, weaponId = weaponId, weapon = values.toInput())
                )
                call.respondRedirect("/character/$id")
            } catch (e: ValidationException) {
                call.respondWeaponErrors(e) {
                    weaponFormPage(
                        id,
                        action = "/character/$id/weapons/$weaponId/edit",
                        title = "Edit Weapon",
                        values = values,
                        errors = e.errors
                    )
                }
            }
        }

        post("/character/{id}/weapons/{weaponId}/delete") {
            val id = call.receiveUuid() ?: return@post
            val weaponId = call.receiveUuid("weaponId", label = "weapon") ?: return@post
            useCases.deleteWeapon.execute(DeleteWeapon.Input(characterId = id, weaponId = weaponId))
            call.respondRedirect("/character/$id")
        }
    }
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

private suspend fun ApplicationCall.respondWeaponErrors(e: ValidationException, page: HTML.() -> Unit) {
    if (acceptsJson()) {
        respond(HttpStatusCode.BadRequest, mapOf("errors" to e.errors))
    } else {
        respondHtml(HttpStatusCode.BadRequest, page)
    }
}
