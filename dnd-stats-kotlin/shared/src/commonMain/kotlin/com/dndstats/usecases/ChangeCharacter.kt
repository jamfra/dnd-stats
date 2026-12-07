package com.dndstats.usecases

import com.dndstats.domain.Character
import kotlin.uuid.Uuid

internal fun CharacterStore.change(id: Uuid, transform: (Character) -> Character): Boolean {
    val character = get(id) ?: return false
    return update(id, transform(character))
}
