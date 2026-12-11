package com.dndstats.usecases.play

import com.dndstats.domain.HitPointAmount
import com.dndstats.domain.PlayEvent
import com.dndstats.domain.Validated
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.Clock
import com.dndstats.usecases.Played
import com.dndstats.usecases.play
import com.dndstats.usecases.systemClock
import kotlin.uuid.Uuid

class GainTemporaryHitPoints(private val store: CharacterStore, private val clock: Clock = systemClock) {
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
        val played = store.play(
            id,
            clock
        ) { Played(it.apply(HitPointChange.TEMPORARY_HIT_POINTS, amount), PlayEvent.TemporaryHitPointsGained(amount.value)) }
        return if (played) Output.Applied else Output.NotFound
    }
}
