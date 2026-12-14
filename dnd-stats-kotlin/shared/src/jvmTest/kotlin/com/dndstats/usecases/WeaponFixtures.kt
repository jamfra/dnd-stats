package com.dndstats.usecases

import com.dndstats.domain.Character
import com.dndstats.domain.CharacterClass
import com.dndstats.domain.CharacterDetails
import com.dndstats.domain.DamageType
import com.dndstats.domain.Dice
import com.dndstats.domain.Die
import com.dndstats.domain.Level
import com.dndstats.domain.Name
import com.dndstats.domain.Species
import com.dndstats.domain.Weapon
import com.dndstats.domain.WeaponAbility
import com.dndstats.usecases.weapons.WeaponInput
import kotlin.uuid.Uuid

val validWeaponInput = WeaponInput(
    name = "Longsword",
    diceCount = 1,
    dieSize = 8,
    damageType = DamageTypeOption.SLASHING,
    ability = WeaponAbilityOption.STRENGTH,
    magicBonus = 1,
    proficient = true,
)

fun weaponWithId(id: Uuid, name: String = "Longsword") = Weapon(
    id = id,
    name = Name(name),
    damageDice = Dice(1, Die.D8),
    damageType = DamageType.SLASHING,
    ability = WeaponAbility.STRENGTH,
    magicBonus = 1,
    proficient = true,
)

fun characterWith(vararg weapons: Weapon) = Character(
    CharacterDetails(
        name = Name("Aria"),
        species = Species("Elf"),
        characterClass = CharacterClass.PALADIN,
        level = Level(1),
    ),
    weapons = weapons.toList()
)
