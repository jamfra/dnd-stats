package com.dndstats.android.ui

import com.dndstats.usecases.character.CreateCharacter
import com.dndstats.usecases.weapons.AddWeapon
import kotlin.uuid.Uuid

val CreateCharacter.Output.id: Uuid get() = (this as CreateCharacter.Output.Created).id

val AddWeapon.Output.weaponId: Uuid get() = (this as AddWeapon.Output.Added).weaponId
