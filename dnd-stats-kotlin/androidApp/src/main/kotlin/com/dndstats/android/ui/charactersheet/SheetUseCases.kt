package com.dndstats.android.ui.charactersheet

import com.dndstats.usecases.AddCondition
import com.dndstats.usecases.DeleteWeapon
import com.dndstats.usecases.EquipWeapon
import com.dndstats.usecases.GetCharacterSheet
import com.dndstats.usecases.RemoveCondition
import com.dndstats.usecases.RestoreFeatureUse
import com.dndstats.usecases.RestoreSpellSlot
import com.dndstats.usecases.SetExhaustionLevel
import com.dndstats.usecases.SpendSpellSlot
import com.dndstats.usecases.StartConcentrating
import com.dndstats.usecases.StopConcentrating
import com.dndstats.usecases.UnequipWeapon
import com.dndstats.usecases.UseFeature

class ConditionUseCases(
    val addCondition: AddCondition,
    val removeCondition: RemoveCondition,
    val setExhaustionLevel: SetExhaustionLevel,
    val startConcentrating: StartConcentrating,
    val stopConcentrating: StopConcentrating,
)

class WeaponUseCases(val deleteWeapon: DeleteWeapon, val equipWeapon: EquipWeapon, val unequipWeapon: UnequipWeapon)

class SheetUseCases(
    val getCharacterSheet: GetCharacterSheet,
    val weapons: WeaponUseCases,
    val conditions: ConditionUseCases,
    val features: FeatureUseCases,
    val combat: CombatUseCases,
    val spells: SpellUseCases,
)

class SpellUseCases(val spendSpellSlot: SpendSpellSlot, val restoreSpellSlot: RestoreSpellSlot)

class FeatureUseCases(val useFeature: UseFeature, val restoreFeatureUse: RestoreFeatureUse)
