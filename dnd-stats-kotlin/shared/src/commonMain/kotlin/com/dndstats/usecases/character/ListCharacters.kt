package com.dndstats.usecases.character

import com.dndstats.domain.currentHitPoints
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.ClassOption
import com.dndstats.usecases.play.activeConditions
import com.dndstats.usecases.toOption
import kotlin.uuid.Uuid

class ListCharacters(private val store: CharacterStore) {

    data class Output(val characters: List<CharacterSummary>)

    data class CharacterSummary(
        val id: Uuid,
        val name: String,
        val species: String,
        val characterClass: ClassOption,
        val level: Int,
        val armourClass: Int,
        val hitpoints: Int,
        val currentHitpoints: Int,
        val conditions: List<String> = emptyList(),
    )

    fun execute(): Output {
        val summaries = store.getAll().map { stored ->
            val character = stored.character
            val info = character.details
            CharacterSummary(
                id = stored.id,
                name = info.name.value,
                species = info.species.value,
                characterClass = info.characterClass.toOption(),
                level = info.level.value,
                armourClass = character.armourClass(),
                hitpoints = character.maxHitPoints().value,
                currentHitpoints = character.currentHitPoints().value,
                conditions = character.playState.activeConditions().labels,
            )
        }
        return Output(characters = summaries)
    }
}
