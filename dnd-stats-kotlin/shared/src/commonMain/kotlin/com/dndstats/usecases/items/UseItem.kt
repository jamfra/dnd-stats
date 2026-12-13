package com.dndstats.usecases.items

import com.dndstats.domain.Character
import com.dndstats.domain.HitPointAmount
import com.dndstats.domain.Item
import com.dndstats.domain.ItemUse
import com.dndstats.domain.PlayEvent
import com.dndstats.domain.Validated
import com.dndstats.domain.currentHitPoints
import com.dndstats.domain.item
import com.dndstats.domain.useItem
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.Clock
import com.dndstats.usecases.Played
import com.dndstats.usecases.play.HitPointInputError
import com.dndstats.usecases.play.hitPointAmount
import com.dndstats.usecases.recordPlay
import com.dndstats.usecases.systemClock
import kotlin.uuid.Uuid

class UseItem(private val store: CharacterStore, private val clock: Clock = systemClock) {
    data class Input(val characterId: Uuid, val itemId: Uuid, val healAmount: Int? = null)

    sealed interface Output {
        data object Used : Output

        data object NoneLeft : Output

        data object NotUsable : Output

        data class Invalid(val errors: List<HitPointInputError>) : Output

        data object SlotSpent : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output = store.atomically { attempt(input) }

    private fun attempt(input: Input): Output = when (val amount = healAmount(input.healAmount)) {
        is Validated.Invalid -> Output.Invalid(amount.errors)
        is Validated.Valid -> find(input, amount.value)
    }

    private fun healAmount(value: Int?): Validated<HitPointAmount?, HitPointInputError> =
        value?.let { hitPointAmount(it) } ?: Validated.Valid(null)

    private fun find(input: Input, amount: HitPointAmount?): Output {
        val character = store.get(input.characterId)
        val item = character?.item(input.itemId) ?: return Output.NotFound
        return use(input.characterId, character, item, amount)
    }

    private fun use(characterId: Uuid, character: Character, item: Item, amount: HitPointAmount?): Output =
        when (val used = character.useItem(item, amount)) {
            ItemUse.NoneLeft -> Output.NoneLeft
            ItemUse.NotUsable -> Output.NotUsable
            ItemUse.SlotSpent -> Output.SlotSpent
            is ItemUse.Used -> {
                val healed = if (item.healing != null) used.character.currentHitPoints() - character.currentHitPoints() else null
                val played = Played(used.character, PlayEvent.ItemUsed(item.name.value, healed))
                if (store.recordPlay(characterId, character, played, clock)) Output.Used else Output.NotFound
            }
        }
}
