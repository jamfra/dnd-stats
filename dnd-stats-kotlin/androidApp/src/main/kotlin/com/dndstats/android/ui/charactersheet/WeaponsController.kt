package com.dndstats.android.ui.charactersheet

import com.dndstats.android.ui.WEAPON_NOT_FOUND
import com.dndstats.android.ui.characterNotFound
import com.dndstats.usecases.weapons.DeleteWeapon
import com.dndstats.usecases.weapons.EquipWeapon
import com.dndstats.usecases.weapons.UnequipWeapon
import kotlin.uuid.Uuid

interface WeaponCommands {
    fun equip(weaponId: Uuid)
    fun unequip()
    fun delete(weaponId: Uuid)
}

class WeaponsController(
    private val useCases: GearUseCases,
    private val characterId: Uuid,
    private val runThenReload: (() -> String?) -> Unit,
) : WeaponCommands {

    override fun equip(weaponId: Uuid) = runThenReload {
        when (useCases.equipWeapon.execute(EquipWeapon.Input(characterId, weaponId))) {
            EquipWeapon.Output.Equipped -> null
            EquipWeapon.Output.CharacterNotFound -> characterNotFound(characterId)
            EquipWeapon.Output.WeaponNotFound -> WEAPON_NOT_FOUND
        }
    }

    override fun unequip() = runThenReload {
        when (useCases.unequipWeapon.execute(UnequipWeapon.Input(characterId))) {
            UnequipWeapon.Output.Unequipped -> null
            UnequipWeapon.Output.CharacterNotFound -> characterNotFound(characterId)
        }
    }

    override fun delete(weaponId: Uuid) = runThenReload {
        when (useCases.deleteWeapon.execute(DeleteWeapon.Input(characterId, weaponId))) {
            DeleteWeapon.Output.Deleted -> null
            DeleteWeapon.Output.CharacterNotFound -> characterNotFound(characterId)
            DeleteWeapon.Output.WeaponNotFound -> WEAPON_NOT_FOUND
        }
    }
}
