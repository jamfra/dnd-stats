package com.dndstats.usecases

import kotlin.uuid.Uuid

class ListCharacters(private val store: CharacterStore) {

    data class Output(val characters: List<CharacterSummary>)

    data class CharacterSummary(
        val id: Uuid,
        val name: String,
        val characterClass: String,
        val level: Int,
    )

    fun execute(): Output {
        val summaries = store.getAll().map { stored ->
            val info = stored.character.details()
            CharacterSummary(
                id = stored.id,
                name = info.name,
                characterClass = info.characterClass.displayName,
                level = info.level,
            )
        }
        return Output(characters = summaries)
    }
}
