package com.dndstats.android.ui.charactersheet

import com.dndstats.android.ui.ITEM_NOT_FOUND
import com.dndstats.usecases.AdjustItemCount
import com.dndstats.usecases.UseItem
import kotlin.uuid.Uuid

interface ItemCommands {
    fun use(itemId: Uuid)
    fun adjust(itemId: Uuid, delta: Int)
}

class ItemsController(
    private val useCases: GearUseCases,
    private val characterId: Uuid,
    private val runThenReload: (() -> String?) -> Unit,
) : ItemCommands {

    override fun use(itemId: Uuid) = runThenReload {
        when (useCases.useItem.execute(UseItem.Input(characterId, itemId))) {
            UseItem.Output.Used, UseItem.Output.NoneLeft, UseItem.Output.NotUsable, UseItem.Output.SlotSpent -> null
            is UseItem.Output.Invalid, UseItem.Output.NotFound -> ITEM_NOT_FOUND
        }
    }

    override fun adjust(itemId: Uuid, delta: Int) = runThenReload {
        when (useCases.adjustItemCount.execute(AdjustItemCount.Input(characterId, itemId, delta))) {
            AdjustItemCount.Output.Adjusted -> null
            AdjustItemCount.Output.NotFound -> ITEM_NOT_FOUND
        }
    }
}
