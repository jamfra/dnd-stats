package com.dndstats.android.ui.charactersheet

import com.dndstats.usecases.AddCondition
import com.dndstats.usecases.AdjustItemCount
import com.dndstats.usecases.DeleteWeapon
import com.dndstats.usecases.EquipWeapon
import com.dndstats.usecases.GetCharacterSheet
import com.dndstats.usecases.GetLog
import com.dndstats.usecases.RemoveCondition
import com.dndstats.usecases.RestoreFeatureUse
import com.dndstats.usecases.RestoreSpellSlot
import com.dndstats.usecases.SetExhaustionLevel
import com.dndstats.usecases.SpendSpellSlot
import com.dndstats.usecases.StartConcentrating
import com.dndstats.usecases.StopConcentrating
import com.dndstats.usecases.UndoLastEntry
import com.dndstats.usecases.UnequipWeapon
import com.dndstats.usecases.UseFeature
import com.dndstats.usecases.UseItem

class ConditionUseCases(
    val addCondition: AddCondition,
    val removeCondition: RemoveCondition,
    val setExhaustionLevel: SetExhaustionLevel,
    val startConcentrating: StartConcentrating,
    val stopConcentrating: StopConcentrating,
)

class GearUseCases(
    val deleteWeapon: DeleteWeapon,
    val equipWeapon: EquipWeapon,
    val unequipWeapon: UnequipWeapon,
    val useItem: UseItem,
    val adjustItemCount: AdjustItemCount,
)

class SheetUseCases(
    val getCharacterSheet: GetCharacterSheet,
    val log: LogUseCases,
    val gear: GearUseCases,
    val conditions: ConditionUseCases,
    val resources: ResourceUseCases,
    val combat: CombatUseCases,
)

class LogUseCases(val getLog: GetLog, val undoLastEntry: UndoLastEntry)

class ResourceUseCases(
    val useFeature: UseFeature,
    val restoreFeatureUse: RestoreFeatureUse,
    val spendSpellSlot: SpendSpellSlot,
    val restoreSpellSlot: RestoreSpellSlot,
)
