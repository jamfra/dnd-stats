package com.dndstats.domain

import kotlin.uuid.Uuid

fun Character.item(id: Uuid): Item? = items.firstOrNull { it.id == id }

fun Character.addItem(item: Item): Character = copy(items = items + item, buildVersion = buildVersion + 1)

fun Character.replaceItem(item: Item): Character = withItem(item).copy(buildVersion = buildVersion + 1)

fun Character.removeItem(id: Uuid): Character =
    copy(items = items.filterNot { it.id == id }, buildVersion = buildVersion + 1)

fun Character.adjustItemCount(item: Item, delta: Int): Character =
    withItem(item.copy(count = (item.count + delta).coerceIn(Item.COUNT_RANGE)))

private fun Character.withItem(item: Item): Character = copy(items = items.map { if (it.id == item.id) item else it })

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
    val counted = ticked.withItem(item.copy(count = item.count - 1))
    val healing = item.healing?.let { healAmount ?: HitPointAmount(it.average()) }
    return ItemUse.Used(healing?.let { counted.heal(it) } ?: counted)
}
