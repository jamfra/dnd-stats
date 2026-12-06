package com.dndstats.usecases

import kotlin.uuid.Uuid

class ListCharacters(private val store: CharacterStore) {

    data class Output(val characters: List<CharacterSummary>)

    data class CharacterSummary(
        val id: Uuid,
        val name: String,
        val species: String,
        val characterClass: String,
        val level: Int,
        val armourClass: Int,
        val hitpoints: Int,
    )

    fun execute(): Output {
        val summaries = store.getAll().map { stored ->
            val character = stored.character
            val info = character.details()
            CharacterSummary(
                id = stored.id,
                name = info.name,
                species = info.species,
                characterClass = info.characterClass.displayName,
                level = info.level,
                armourClass = character.armourClass(),
                hitpoints = character.hitpoints(),
            )
        }
        return Output(characters = summaries)
    }
}
