package com.dndstats.presentation

import com.dndstats.usecases.AddWeapon
import com.dndstats.usecases.CreateCharacter
import com.dndstats.usecases.DeleteCharacter
import com.dndstats.usecases.DeleteWeapon
import com.dndstats.usecases.EditCharacter
import com.dndstats.usecases.EditWeapon
import com.dndstats.usecases.EquipWeapon
import com.dndstats.usecases.GetCharacterSheet
import com.dndstats.usecases.ListCharacters
import com.dndstats.usecases.PreviewAttack
import com.dndstats.usecases.PreviewCharacter
import com.dndstats.usecases.UnequipWeapon

data class UseCases(
    val createCharacter: CreateCharacter,
    val getCharacterSheet: GetCharacterSheet,
    val listCharacters: ListCharacters,
    val deleteCharacter: DeleteCharacter,
    val editCharacter: EditCharacter,
    val addWeapon: AddWeapon,
    val editWeapon: EditWeapon,
    val deleteWeapon: DeleteWeapon,
    val equipWeapon: EquipWeapon,
    val unequipWeapon: UnequipWeapon,
    val previewCharacter: PreviewCharacter,
    val previewAttack: PreviewAttack,
)
