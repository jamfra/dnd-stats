package com.dndstats.domain

import kotlin.uuid.Uuid

fun Character.item(id: Uuid): Item? = items.firstOrNull { it.id == id }

fun Character.addItem(item: Item): Character = copy(items = items + item)

fun Character.replaceItem(item: Item): Character = copy(items = items.map { if (it.id == item.id) item else it })

fun Character.removeItem(id: Uuid): Character = copy(items = items.filterNot { it.id == id })

fun Character.adjustItemCount(item: Item, delta: Int): Character =
    replaceItem(item.copy(count = (item.count + delta).coerceIn(Item.COUNT_RANGE)))

sealed interface ItemUse {
    data class Used(val character: Character) : ItemUse

    data object NoneLeft : ItemUse

    data object NotUsable : ItemUse

    data object SlotSpent : ItemUse
}

fun Character.useItem(item: Item, healAmount: HitPointAmount? = null): ItemUse {
    val cost = item.actionCost ?: return ItemUse.NotUsable
    if (item.count == 0) return ItemUse.NoneLeft
    val ticked = when (val tick = tick(cost)) {
        Tick.SlotSpent -> return ItemUse.SlotSpent
        is Tick.Ticked -> tick.character
    }
    val counted = ticked.replaceItem(item.copy(count = item.count - 1))
    val healing = item.healing?.let { healAmount ?: HitPointAmount(it.average()) }
    return ItemUse.Used(healing?.let { counted.heal(it) } ?: counted)
}
