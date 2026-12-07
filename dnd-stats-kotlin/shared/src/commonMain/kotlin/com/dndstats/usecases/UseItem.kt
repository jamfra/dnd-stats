package com.dndstats.usecases

import com.dndstats.domain.Character
import com.dndstats.domain.HitPointAmount
import com.dndstats.domain.Item
import com.dndstats.domain.ItemUse
import com.dndstats.domain.Validated
import com.dndstats.domain.item
import com.dndstats.domain.useItem
import kotlin.uuid.Uuid

class UseItem(private val store: CharacterStore) {
    data class Input(val characterId: Uuid, val itemId: Uuid, val healAmount: Int? = null)

    sealed interface Output {
        data object Used : Output

        data object NoneLeft : Output

        data object NotUsable : Output

        data class Invalid(val errors: List<HitPointInputError>) : Output

        data object SlotSpent : Output

        data object NotFound : Output
    }

    fun execute(input: Input): Output = when (val amount = healAmount(input.healAmount)) {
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
            is ItemUse.Used -> if (store.update(characterId, used.character)) Output.Used else Output.NotFound
        }
}
