package com.dndstats.presentation

import com.dndstats.usecases.character.CreateCharacter
import com.dndstats.usecases.character.DeleteCharacter
import com.dndstats.usecases.character.EditCharacter
import com.dndstats.usecases.character.ListCharacters
import com.dndstats.usecases.character.PreviewCharacter
import com.dndstats.usecases.sheet.GetCharacterSheet
import com.dndstats.usecases.weapons.AddWeapon
import com.dndstats.usecases.weapons.DeleteWeapon
import com.dndstats.usecases.weapons.EditWeapon
import com.dndstats.usecases.weapons.EquipWeapon
import com.dndstats.usecases.weapons.PreviewAttack
import com.dndstats.usecases.weapons.UnequipWeapon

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
