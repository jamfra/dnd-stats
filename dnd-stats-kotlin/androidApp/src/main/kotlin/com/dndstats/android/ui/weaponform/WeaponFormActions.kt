package com.dndstats.android.ui.weaponform

interface WeaponFormActions {
    fun onNameChange(value: String)
    fun onDiceCountChange(value: String)
    fun onDieSizeChange(value: Int)
    fun onDamageTypeChange(value: String)
    fun onAbilityChange(value: String)
    fun onMagicBonusChange(value: String)
    fun onProficientChange(value: Boolean)
    fun submit()
}
