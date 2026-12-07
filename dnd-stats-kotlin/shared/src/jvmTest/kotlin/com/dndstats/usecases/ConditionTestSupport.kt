package com.dndstats.usecases

import com.dndstats.domain.AbilityScores
import com.dndstats.domain.Character
import com.dndstats.domain.CharacterClass
import com.dndstats.domain.CharacterDetails
import io.mockk.every
import io.mockk.slot
import kotlin.uuid.Uuid

val ariaForPlay =
    Character(CharacterDetails("Aria", "Human", CharacterClass.PALADIN, 1, AbilityScores(15, 8, 13, 10, 12, 14)))

fun CharacterStore.capturingUpdates(id: Uuid, character: Character): () -> Character {
    val saved = slot<Character>()
    every { get(id) } returns character
    every { update(id, capture(saved)) } returns true
    return { saved.captured }
}
