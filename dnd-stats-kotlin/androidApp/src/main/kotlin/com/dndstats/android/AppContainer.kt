package com.dndstats.android

import com.dndstats.android.ui.charactersheet.CombatUseCases
import com.dndstats.android.ui.charactersheet.ConditionUseCases
import com.dndstats.android.ui.charactersheet.GearUseCases
import com.dndstats.android.ui.charactersheet.LogUseCases
import com.dndstats.android.ui.charactersheet.ResourceUseCases
import com.dndstats.android.ui.charactersheet.SheetUseCases
import com.dndstats.android.ui.featureform.FeatureFormUseCases
import com.dndstats.android.ui.hitpoints.HitPointUseCases
import com.dndstats.android.ui.itemform.ItemFormUseCases
import com.dndstats.android.ui.rest.RestUseCases
import com.dndstats.usecases.AddCondition
import com.dndstats.usecases.AddFeature
import com.dndstats.usecases.AddItem
import com.dndstats.usecases.AddWeapon
import com.dndstats.usecases.AdjustItemCount
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.CreateCharacter
import com.dndstats.usecases.DeleteCharacter
import com.dndstats.usecases.DeleteFeature
import com.dndstats.usecases.DeleteItem
import com.dndstats.usecases.DeleteWeapon
import com.dndstats.usecases.EditCharacter
import com.dndstats.usecases.EditFeature
import com.dndstats.usecases.EditItem
import com.dndstats.usecases.EditWeapon
import com.dndstats.usecases.EndCombat
import com.dndstats.usecases.EquipWeapon
import com.dndstats.usecases.GainTemporaryHitPoints
import com.dndstats.usecases.GetCharacterSheet
import com.dndstats.usecases.GetLog
import com.dndstats.usecases.Heal
import com.dndstats.usecases.ListCharacters
import com.dndstats.usecases.LongRest
import com.dndstats.usecases.PreviewAttack
import com.dndstats.usecases.PreviewCharacter
import com.dndstats.usecases.PreviewFeature
import com.dndstats.usecases.PreviewHitPoints
import com.dndstats.usecases.PreviewItem
import com.dndstats.usecases.PreviewRest
import com.dndstats.usecases.RemoveCondition
import com.dndstats.usecases.RestoreFeatureUse
import com.dndstats.usecases.RestoreSpellSlot
import com.dndstats.usecases.SetExhaustionLevel
import com.dndstats.usecases.SetMovement
import com.dndstats.usecases.SetTurnSlot
import com.dndstats.usecases.ShortRest
import com.dndstats.usecases.SpendSpellSlot
import com.dndstats.usecases.StartCombat
import com.dndstats.usecases.StartConcentrating
import com.dndstats.usecases.StartTurn
import com.dndstats.usecases.StopConcentrating
import com.dndstats.usecases.TakeDamage
import com.dndstats.usecases.UndoLastEntry
import com.dndstats.usecases.UnequipWeapon
import com.dndstats.usecases.UseFeature
import com.dndstats.usecases.UseItem

/**
 * Manual dependency container following hexagonal architecture:
 * the presentation layer depends only on shared use cases.
 * Lives at application scope so all ViewModels share the same store.
 */
class AppContainer(store: CharacterStore) {
    val listCharacters = ListCharacters(store)
    val createCharacter = CreateCharacter(store)
    val getCharacterSheet = GetCharacterSheet(store)
    val editCharacter = EditCharacter(store)
    val deleteCharacter = DeleteCharacter(store)
    val addWeapon = AddWeapon(store)
    val editWeapon = EditWeapon(store)
    val deleteWeapon = DeleteWeapon(store)
    val equipWeapon = EquipWeapon(store)
    val unequipWeapon = UnequipWeapon(store)
    val previewAttack = PreviewAttack(store)
    val previewCharacter = PreviewCharacter()
    val sheet = SheetUseCases(
        getCharacterSheet,
        LogUseCases(GetLog(store), UndoLastEntry(store)),
        GearUseCases(deleteWeapon, equipWeapon, unequipWeapon, UseItem(store), AdjustItemCount(store)),
        ConditionUseCases(
            AddCondition(store),
            RemoveCondition(store),
            SetExhaustionLevel(store),
            StartConcentrating(store),
            StopConcentrating(store),
        ),
        ResourceUseCases(UseFeature(store), RestoreFeatureUse(store), SpendSpellSlot(store), RestoreSpellSlot(store)),
        CombatUseCases(StartCombat(store), EndCombat(store), StartTurn(store), SetTurnSlot(store), SetMovement(store)),
    )
    val featureForm = FeatureFormUseCases(
        AddFeature(store),
        EditFeature(store),
        DeleteFeature(store),
        PreviewFeature(store),
        getCharacterSheet,
    )
    val hitPoints = HitPointUseCases(
        TakeDamage(store),
        Heal(store),
        GainTemporaryHitPoints(store),
        PreviewHitPoints(store),
        UseItem(store),
    )
    val itemForm =
        ItemFormUseCases(AddItem(store), EditItem(store), DeleteItem(store), PreviewItem(), getCharacterSheet)
    val rest = RestUseCases(ShortRest(store), LongRest(store), PreviewRest(store), getCharacterSheet)
}
