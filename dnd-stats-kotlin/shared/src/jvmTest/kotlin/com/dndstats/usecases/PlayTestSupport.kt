package com.dndstats.usecases

import com.dndstats.domain.AbilityScores
import com.dndstats.domain.ActionCost
import com.dndstats.domain.Character
import com.dndstats.domain.CharacterClass
import com.dndstats.domain.CharacterDetails
import com.dndstats.domain.Feature
import com.dndstats.domain.Healing
import com.dndstats.domain.Item
import com.dndstats.domain.Recharge
import com.dndstats.domain.UsesFormula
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

val actionSurgeInput = FeatureInput("Action Surge", "Free", "Fixed", 2, "", "Short rest")

val actionSurge = Feature(
    Uuid.parse("00000000-0000-0000-0000-0000000000a5"),
    "Action Surge",
    ActionCost.FREE,
    UsesFormula.Fixed(2),
    Recharge.SHORT_REST,
)

val potionInput = ItemInput("Potion of healing", 2, "Action", 2, 4, 2)

val potion = Item(
    Uuid.parse("00000000-0000-0000-0000-0000000000b1"),
    "Potion of healing",
    2,
    ActionCost.ACTION,
    Healing(2, 4, 2),
)
