package com.dndstats.usecases

import com.dndstats.usecases.character.CharacterInput

val validCharacterInput = CharacterInput(
    name = "Aria",
    species = "Human",
    characterClass = ClassOption.PALADIN,
    level = 1,
    abilityScores = CharacterInput.AbilityScoreInput(15, 8, 13, 10, 12, 14),
)
