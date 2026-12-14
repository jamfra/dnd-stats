package com.dndstats.domain

import kotlin.uuid.Uuid

fun Character.hasWeapon(id: Uuid): Boolean = weapons.any { it.id == id }

fun Character.addWeapon(weapon: Weapon): Character = rebuild(weapons = weapons + weapon)

fun Character.replaceWeapon(weapon: Weapon): Character =
    rebuild(weapons = weapons.map { if (it.id == weapon.id) weapon else it })

fun Character.removeWeapon(id: Uuid): Character =
    rebuild(weapons = weapons.filterNot { it.id == id }, equippedWeaponId = equippedWeaponId.takeUnless { it == id })

fun Character.equippedWeapon(): Weapon? = weapons.firstOrNull { it.id == equippedWeaponId }

fun Character.equip(id: Uuid): Equip = if (hasWeapon(id)) Equip.Equipped(withEquippedWeapon(id)) else Equip.NotCarried

fun Character.unequip(): Character = withEquippedWeapon(null)

sealed interface Equip {
    data class Equipped(val character: Character) : Equip

    data object NotCarried : Equip
}
