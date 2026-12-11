package com.dndstats

import com.dndstats.gateways.createJvmCharacterStore
import com.dndstats.presentation.UseCases
import com.dndstats.presentation.configureRouting
import com.dndstats.presentation.configureSerialization
import com.dndstats.presentation.configureStatusPages
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.character.CreateCharacter
import com.dndstats.usecases.character.DeleteCharacter
import com.dndstats.usecases.character.EditCharacter
import com.dndstats.usecases.character.ListCharacters
import com.dndstats.usecases.character.PreviewCharacter
import com.dndstats.usecases.sheet.GetCharacterSheet
import com.dndstats.usecases.weapons.AddWeapon
import com.dndstats.usecases.weapons.DeleteWeapon
import com.dndstats.usecases.weapons.EditWeapon
import com.dndstats.usecases.weapons.EquipWeapon
import com.dndstats.usecases.weapons.PreviewAttack
import com.dndstats.usecases.weapons.UnequipWeapon
import io.ktor.server.engine.*
import io.ktor.server.netty.*

fun buildUseCases(store: CharacterStore) = UseCases(
    createCharacter = CreateCharacter(store),
    getCharacterSheet = GetCharacterSheet(store),
    listCharacters = ListCharacters(store),
    deleteCharacter = DeleteCharacter(store),
    editCharacter = EditCharacter(store),
    addWeapon = AddWeapon(store),
    editWeapon = EditWeapon(store),
    deleteWeapon = DeleteWeapon(store),
    equipWeapon = EquipWeapon(store),
    unequipWeapon = UnequipWeapon(store),
    previewCharacter = PreviewCharacter(),
    previewAttack = PreviewAttack(store),
)

fun main() {
    val store = createJvmCharacterStore(System.getenv("DND_STATS_DB_PATH") ?: "dnd_stats.db")
    val useCases = buildUseCases(store)

    embeddedServer(Netty, port = 3000) {
        configureSerialization()
        configureStatusPages()
        configureRouting(useCases)
    }.start(wait = true)
}
