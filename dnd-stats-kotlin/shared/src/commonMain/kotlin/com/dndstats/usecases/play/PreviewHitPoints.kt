package com.dndstats.usecases.play

import com.dndstats.domain.Character
import com.dndstats.domain.HitPointAmount
import com.dndstats.domain.Validated
import com.dndstats.domain.currentHitPoints
import com.dndstats.domain.temporaryHitPoints
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.change
import kotlin.uuid.Uuid

class PreviewHitPoints(private val store: CharacterStore) {
    data class Input(val id: Uuid, val change: HitPointChange, val amount: Int)

    data class HitPoints(val current: Int, val max: Int, val temporary: Int)

    sealed interface Output {
        data class Preview(val before: HitPoints, val after: HitPoints) : Output

        data class Invalid(val errors: List<HitPointInputError>) : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output = when (val amount = hitPointAmount(input.amount)) {
        is Validated.Invalid -> Output.Invalid(amount.errors)
        is Validated.Valid -> preview(input.id, input.change, amount.value)
    }

    private fun preview(id: Uuid, change: HitPointChange, amount: HitPointAmount): Output {
        val character = store.get(id) ?: return Output.NotFound
        val after = character.apply(change, amount)
        return Output.Preview(before = character.hitPoints(), after = after.hitPoints())
    }

    private fun Character.hitPoints() = HitPoints(currentHitPoints().value, maxHitPoints().value, temporaryHitPoints().value)
}
