package com.dndstats.android.ui.characterform

interface CharacterFormActions {
    fun onNameChange(value: String)
    fun onSpeciesChange(value: String)
    fun onClassChange(value: String)
    fun onLevelChange(value: String)
    fun incrementLevel()
    fun decrementLevel()
    fun onAbilityScoreChange(ability: Ability, value: String)
    fun onArmourClassOverrideChange(value: String)
    fun onOverrideArmourClassChange(enabled: Boolean)
    fun submit()
}
