package com.dndstats.usecases

import com.dndstats.domain.HitPointAmount
import com.dndstats.domain.Validated
import kotlin.uuid.Uuid

class GainTemporaryHitPoints(private val store: CharacterStore) {
    data class Input(val id: Uuid, val amount: Int)

    sealed interface Output {
        data object Applied : Output

        data class Invalid(val errors: List<HitPointInputError>) : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output = when (val amount = hitPointAmount(input.amount)) {
        is Validated.Invalid -> Output.Invalid(amount.errors)
        is Validated.Valid -> apply(input.id, amount.value)
    }

    private fun apply(id: Uuid, amount: HitPointAmount): Output {
        val character = store.get(id) ?: return Output.NotFound
        val updated = store.update(id, character.apply(HitPointChange.TEMPORARY_HIT_POINTS, amount))
        return if (updated) Output.Applied else Output.NotFound
    }
}
