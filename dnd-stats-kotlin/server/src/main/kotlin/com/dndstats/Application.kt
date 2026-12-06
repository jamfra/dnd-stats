package com.dndstats

import com.dndstats.gateways.createJvmCharacterStore
import com.dndstats.presentation.UseCases
import com.dndstats.presentation.configureRouting
import com.dndstats.presentation.configureSerialization
import com.dndstats.presentation.configureStatusPages
import com.dndstats.usecases.AddWeapon
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.CreateCharacter
import com.dndstats.usecases.DeleteCharacter
import com.dndstats.usecases.DeleteWeapon
import com.dndstats.usecases.EditCharacter
import com.dndstats.usecases.EditWeapon
import com.dndstats.usecases.EquipWeapon
import com.dndstats.usecases.GetCharacterSheet
import com.dndstats.usecases.ListCharacters
import com.dndstats.usecases.PreviewAttack
import com.dndstats.usecases.PreviewCharacter
import com.dndstats.usecases.UnequipWeapon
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
