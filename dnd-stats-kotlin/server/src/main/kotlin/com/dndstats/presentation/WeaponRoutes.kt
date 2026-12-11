package com.dndstats.presentation

import com.dndstats.presentation.views.WeaponFormValues
import com.dndstats.presentation.views.weaponFormPage
import com.dndstats.usecases.sheet.GetCharacterSheet
import com.dndstats.usecases.weapons.AddWeapon
import com.dndstats.usecases.weapons.DeleteWeapon
import com.dndstats.usecases.weapons.EditWeapon
import com.dndstats.usecases.weapons.EquipWeapon
import com.dndstats.usecases.weapons.PreviewAttack
import com.dndstats.usecases.weapons.UnequipWeapon
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.html.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlin.uuid.Uuid

fun Route.weaponRoutes(useCases: UseCases) {
    addWeaponRoutes(useCases.getCharacterSheet, useCases.addWeapon, useCases.previewAttack)
    editWeaponRoutes(useCases.getCharacterSheet, useCases.editWeapon, useCases.previewAttack)
    deleteWeaponRoute(useCases.deleteWeapon)
    equipWeaponRoutes(useCases.equipWeapon, useCases.unequipWeapon)
}

private fun PreviewAttack.of(characterId: Uuid, values: WeaponFormValues) =
    execute(PreviewAttack.Input(characterId, values.toInput())) as? PreviewAttack.Output.Preview

private fun Route.addWeaponRoutes(getCharacterSheet: GetCharacterSheet, addWeapon: AddWeapon, previewAttack: PreviewAttack) {
    get("/character/{id}/weapons/new") {
        val id = call.receiveUuid() ?: return@get
        when (getCharacterSheet.execute(GetCharacterSheet.Input(id))) {
            is GetCharacterSheet.Output.Found -> call.respondHtml(HttpStatusCode.OK) {
                weaponFormPage(id, action = "/character/$id/weapons/new", title = "Add Weapon")
            }
            GetCharacterSheet.Output.NotFound -> call.respondCharacterNotFound(id)
        }
    }

    post("/character/{id}/weapons/new") {
        val id = call.receiveUuid() ?: return@post
        val values = WeaponFormValues.from(call.receiveParameters())
        when (val output = addWeapon.execute(AddWeapon.Input(characterId = id, weapon = values.toInput()))) {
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
                        errors = messages,
                        preview = previewAttack.of(id, values),
                    )
                }
            }
        }
    }
}

private fun Route.editWeaponRoutes(getCharacterSheet: GetCharacterSheet, editWeapon: EditWeapon, previewAttack: PreviewAttack) {
    get("/character/{id}/weapons/{weaponId}/edit") {
        val id = call.receiveUuid() ?: return@get
        val weaponId = call.receiveUuid("weaponId", label = "weapon") ?: return@get
        val sheet = when (val output = getCharacterSheet.execute(GetCharacterSheet.Input(id))) {
            is GetCharacterSheet.Output.Found -> output.sheet
            GetCharacterSheet.Output.NotFound -> return@get call.respondCharacterNotFound(id)
        }
        val weapon = sheet.weapons.firstOrNull { it.id == weaponId } ?: return@get call.respondWeaponNotFound(weaponId)
        val values = WeaponFormValues.from(weapon)
        call.respondHtml(HttpStatusCode.OK) {
            weaponFormPage(
                id,
                action = "/character/$id/weapons/$weaponId/edit",
                title = "Edit Weapon",
                values = values,
                preview = previewAttack.of(id, values),
                characterName = sheet.name,
            )
        }
    }

    post("/character/{id}/weapons/{weaponId}/edit") {
        val id = call.receiveUuid() ?: return@post
        val weaponId = call.receiveUuid("weaponId", label = "weapon") ?: return@post
        val values = WeaponFormValues.from(call.receiveParameters())
        when (val output = editWeapon.execute(EditWeapon.Input(characterId = id, weaponId = weaponId, weapon = values.toInput()))) {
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
                        preview = previewAttack.of(id, values),
                    )
                }
            }
        }
    }
}

private fun Route.deleteWeaponRoute(deleteWeapon: DeleteWeapon) {
    post("/character/{id}/weapons/{weaponId}/delete") {
        val id = call.receiveUuid() ?: return@post
        val weaponId = call.receiveUuid("weaponId", label = "weapon") ?: return@post
        when (deleteWeapon.execute(DeleteWeapon.Input(characterId = id, weaponId = weaponId))) {
            DeleteWeapon.Output.Deleted -> call.respondRedirect("/character/$id")
            DeleteWeapon.Output.CharacterNotFound -> call.respondCharacterNotFound(id)
            DeleteWeapon.Output.WeaponNotFound -> call.respondWeaponNotFound(weaponId)
        }
    }
}

private fun Route.equipWeaponRoutes(equipWeapon: EquipWeapon, unequipWeapon: UnequipWeapon) {
    post("/character/{id}/weapons/unequip") {
        val id = call.receiveUuid() ?: return@post
        when (unequipWeapon.execute(UnequipWeapon.Input(id))) {
            UnequipWeapon.Output.Unequipped -> call.respondRedirect("/character/$id")
            UnequipWeapon.Output.CharacterNotFound -> call.respondCharacterNotFound(id)
        }
    }

    post("/character/{id}/weapons/{weaponId}/equip") {
        val id = call.receiveUuid() ?: return@post
        val weaponId = call.receiveUuid("weaponId", label = "weapon") ?: return@post
        when (equipWeapon.execute(EquipWeapon.Input(characterId = id, weaponId = weaponId))) {
            EquipWeapon.Output.Equipped -> call.respondRedirect("/character/$id")
            EquipWeapon.Output.CharacterNotFound -> call.respondCharacterNotFound(id)
            EquipWeapon.Output.WeaponNotFound -> call.respondWeaponNotFound(weaponId)
        }
    }
}
