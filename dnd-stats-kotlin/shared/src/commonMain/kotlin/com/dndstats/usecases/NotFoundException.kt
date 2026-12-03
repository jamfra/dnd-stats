package com.dndstats.usecases

import kotlin.uuid.Uuid

sealed class NotFoundException(message: String) : RuntimeException(message)

class CharacterNotFoundException(id: Uuid) : NotFoundException("No character with id: $id")

class WeaponNotFoundException(id: Uuid) : NotFoundException("No weapon with id: $id")
