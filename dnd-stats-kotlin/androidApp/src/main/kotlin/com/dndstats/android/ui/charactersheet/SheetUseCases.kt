package com.dndstats.android.ui.charactersheet

import com.dndstats.usecases.features.RestoreFeatureUse
import com.dndstats.usecases.features.UseFeature
import com.dndstats.usecases.items.AdjustItemCount
import com.dndstats.usecases.items.UseItem
import com.dndstats.usecases.log.GetLog
import com.dndstats.usecases.log.UndoLastEntry
import com.dndstats.usecases.play.AddCondition
import com.dndstats.usecases.play.RemoveCondition
import com.dndstats.usecases.play.RestoreSpellSlot
import com.dndstats.usecases.play.SetExhaustionLevel
import com.dndstats.usecases.play.SpendSpellSlot
import com.dndstats.usecases.play.StartConcentrating
import com.dndstats.usecases.play.StopConcentrating
import com.dndstats.usecases.sheet.GetCharacterSheet
import com.dndstats.usecases.weapons.DeleteWeapon
import com.dndstats.usecases.weapons.EquipWeapon
import com.dndstats.usecases.weapons.UnequipWeapon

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
