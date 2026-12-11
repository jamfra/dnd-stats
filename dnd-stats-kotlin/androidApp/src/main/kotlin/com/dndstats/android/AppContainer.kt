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
import com.dndstats.android.ui.weaponform.WeaponFormUseCases
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.character.CreateCharacter
import com.dndstats.usecases.character.DeleteCharacter
import com.dndstats.usecases.character.EditCharacter
import com.dndstats.usecases.character.ListCharacters
import com.dndstats.usecases.character.PreviewCharacter
import com.dndstats.usecases.combat.EndCombat
import com.dndstats.usecases.combat.SetMovement
import com.dndstats.usecases.combat.SetTurnSlot
import com.dndstats.usecases.combat.StartCombat
import com.dndstats.usecases.combat.StartTurn
import com.dndstats.usecases.features.AddFeature
import com.dndstats.usecases.features.DeleteFeature
import com.dndstats.usecases.features.EditFeature
import com.dndstats.usecases.features.GetFeature
import com.dndstats.usecases.features.PreviewFeature
import com.dndstats.usecases.features.RestoreFeatureUse
import com.dndstats.usecases.features.UseFeature
import com.dndstats.usecases.items.AddItem
import com.dndstats.usecases.items.AdjustItemCount
import com.dndstats.usecases.items.DeleteItem
import com.dndstats.usecases.items.EditItem
import com.dndstats.usecases.items.GetItem
import com.dndstats.usecases.items.PreviewItem
import com.dndstats.usecases.items.UseItem
import com.dndstats.usecases.log.GetLog
import com.dndstats.usecases.log.UndoLastEntry
import com.dndstats.usecases.play.AddCondition
import com.dndstats.usecases.play.GainTemporaryHitPoints
import com.dndstats.usecases.play.Heal
import com.dndstats.usecases.play.PreviewHitPoints
import com.dndstats.usecases.play.RemoveCondition
import com.dndstats.usecases.play.RestoreSpellSlot
import com.dndstats.usecases.play.SetExhaustionLevel
import com.dndstats.usecases.play.SpendSpellSlot
import com.dndstats.usecases.play.StartConcentrating
import com.dndstats.usecases.play.StopConcentrating
import com.dndstats.usecases.play.TakeDamage
import com.dndstats.usecases.rest.LongRest
import com.dndstats.usecases.rest.PreviewRest
import com.dndstats.usecases.rest.ShortRest
import com.dndstats.usecases.sheet.GetCharacterSheet
import com.dndstats.usecases.weapons.AddWeapon
import com.dndstats.usecases.weapons.DeleteWeapon
import com.dndstats.usecases.weapons.EditWeapon
import com.dndstats.usecases.weapons.EquipWeapon
import com.dndstats.usecases.weapons.GetWeapon
import com.dndstats.usecases.weapons.PreviewAttack
import com.dndstats.usecases.weapons.UnequipWeapon

class AppContainer(store: CharacterStore) {
    val listCharacters = ListCharacters(store)
    val createCharacter = CreateCharacter(store)
    val getCharacterSheet = GetCharacterSheet(store)
    val editCharacter = EditCharacter(store)
    val deleteCharacter = DeleteCharacter(store)
    val previewCharacter = PreviewCharacter()
    private val useItem = UseItem(store)

    val sheet = SheetUseCases(
        getCharacterSheet,
        LogUseCases(GetLog(store), UndoLastEntry(store)),
        GearUseCases(DeleteWeapon(store), EquipWeapon(store), UnequipWeapon(store), useItem, AdjustItemCount(store)),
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
        GetFeature(store),
    )
    val hitPoints = HitPointUseCases(
        TakeDamage(store),
        Heal(store),
        GainTemporaryHitPoints(store),
        PreviewHitPoints(store),
        useItem,
    )
    val itemForm =
        ItemFormUseCases(AddItem(store), EditItem(store), DeleteItem(store), PreviewItem(), GetItem(store))
    val weaponForm =
        WeaponFormUseCases(AddWeapon(store), EditWeapon(store), getCharacterSheet, GetWeapon(store), PreviewAttack(store))
    val rest = RestUseCases(ShortRest(store), LongRest(store), PreviewRest(store), getCharacterSheet)
}
