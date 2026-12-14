package com.dndstats.domain

import kotlin.uuid.Uuid

fun Character.item(id: Uuid): Item? = items.firstOrNull { it.id == id }

fun Character.itemCount(item: Item): Int = playState.itemCount(item.id)

fun Character.addItem(item: Item, count: Int): Character =
    rebuild(items = items + item, playState = playState.withItemCount(item.id, count))

fun Character.replaceItem(item: Item, count: Int): Character = rebuild(
    items = items.map { if (it.id == item.id) item else it },
    playState = playState.withItemCount(item.id, count),
)

fun Character.removeItem(id: Uuid): Character = rebuild(items = items.filterNot { it.id == id })

fun Character.adjustItemCount(id: Uuid, delta: Int): Character {
    val item = item(id) ?: return this
    return withItemCount(item, (itemCount(item) + delta).coerceIn(Item.COUNT_RANGE))
}

private fun Character.withItemCount(item: Item, count: Int): Character = withPlayState(playState.withItemCount(item.id, count))

sealed interface ItemUse {
    data class Used(val character: Character, val item: Item) : ItemUse

    data object NoneLeft : ItemUse

    data object NotUsable : ItemUse

    data object SlotSpent : ItemUse

    data object NotFound : ItemUse
}

fun Character.useItem(id: Uuid, healAmount: HitPointAmount? = null): ItemUse {
    val item = item(id) ?: return ItemUse.NotFound
    val cost = item.actionCost ?: return ItemUse.NotUsable
    if (itemCount(item) == 0) return ItemUse.NoneLeft
    val acted = when (val attempt = takeAction(cost)) {
        ActionAttempt.SlotAlreadyUsed -> return ItemUse.SlotSpent
        is ActionAttempt.Taken -> attempt.character
    }
    val counted = acted.withItemCount(item, itemCount(item) - 1)
    val healing = item.healing?.let { healAmount ?: HitPointAmount(it.average()) }
    return ItemUse.Used(healing?.let { counted.heal(it) } ?: counted, item)
}
