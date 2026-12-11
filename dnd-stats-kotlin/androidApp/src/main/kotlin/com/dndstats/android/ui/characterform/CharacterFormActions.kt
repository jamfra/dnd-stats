package com.dndstats.android.ui.characterform

import com.dndstats.usecases.ClassOption

interface LevelStepperActions {
    fun onLevelChange(value: String)
    fun incrementLevel()
    fun decrementLevel()
}

interface CharacterFormActions : LevelStepperActions {
    fun onNameChange(value: String)
    fun onSpeciesChange(value: String)
    fun onClassChange(value: ClassOption)
    fun onSpeedChange(value: String)
    fun onAbilityScoreChange(ability: Ability, value: String)
    fun onArmourClassOverrideChange(value: String)
    fun onOverrideArmourClassChange(enabled: Boolean)
    fun submit()
}
