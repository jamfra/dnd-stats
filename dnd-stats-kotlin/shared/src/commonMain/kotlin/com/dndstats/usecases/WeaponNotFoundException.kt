package com.dndstats.usecases

import kotlin.uuid.Uuid

class WeaponNotFoundException(weaponId: Uuid) : NoSuchElementException("No weapon with id: $weaponId")
