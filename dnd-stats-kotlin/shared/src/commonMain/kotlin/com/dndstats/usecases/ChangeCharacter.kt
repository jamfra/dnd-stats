package com.dndstats.usecases

import com.dndstats.domain.Character
import kotlin.uuid.Uuid

internal fun CharacterStore.change(id: Uuid, transform: (Character) -> Character): Boolean {
    return atomically {
        val character = get(id)
        character != null && update(id, transform(character))
    }
}
