package com.dndstats.usecases.play

import com.dndstats.domain.HitPointAmount
import com.dndstats.domain.PlayEvent
import com.dndstats.domain.Validated
import com.dndstats.domain.currentHitPoints
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.Clock
import com.dndstats.usecases.Played
import com.dndstats.usecases.play
import com.dndstats.usecases.systemClock
import kotlin.uuid.Uuid

class Heal(private val store: CharacterStore, private val clock: Clock = systemClock) {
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
        val played = store.play(id, clock) { character ->
            val healed = character.apply(HitPointChange.HEALING, amount)
            Played(healed, PlayEvent.Healed(healed.currentHitPoints() - character.currentHitPoints()))
        }
        return if (played) Output.Applied else Output.NotFound
    }
}
