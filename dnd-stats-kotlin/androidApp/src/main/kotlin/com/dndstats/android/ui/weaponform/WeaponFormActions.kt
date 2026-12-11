package com.dndstats.android.ui.weaponform

import com.dndstats.usecases.DamageTypeOption
import com.dndstats.usecases.WeaponAbilityOption

interface WeaponFormActions {
    fun onNameChange(value: String)
    fun onDiceCountChange(value: String)
    fun onDieSizeChange(value: Int)
    fun onDamageTypeChange(value: DamageTypeOption)
    fun onAbilityChange(value: WeaponAbilityOption)
    fun onMagicBonusChange(value: String)
    fun onProficientChange(value: Boolean)
    fun submit()
}
