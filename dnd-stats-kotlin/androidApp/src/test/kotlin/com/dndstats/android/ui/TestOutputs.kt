package com.dndstats.android.ui

import com.dndstats.usecases.AddWeapon
import com.dndstats.usecases.CreateCharacter
import kotlin.uuid.Uuid

val CreateCharacter.Output.id: Uuid get() = (this as CreateCharacter.Output.Created).id

val AddWeapon.Output.weaponId: Uuid get() = (this as AddWeapon.Output.Added).weaponId
