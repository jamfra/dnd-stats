package com.dndstats.android.ui.charactersheet

import com.dndstats.android.ui.ITEM_NOT_FOUND
import com.dndstats.android.ui.ITEM_NOT_USABLE
import com.dndstats.android.ui.NONE_LEFT
import com.dndstats.android.ui.SLOT_ALREADY_USED
import com.dndstats.android.ui.message
import com.dndstats.usecases.items.AdjustItemCount
import com.dndstats.usecases.items.UseItem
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
        when (val output = useCases.useItem.execute(UseItem.Input(characterId, itemId))) {
            UseItem.Output.Used -> null
            UseItem.Output.NoneLeft -> NONE_LEFT
            UseItem.Output.NotUsable -> ITEM_NOT_USABLE
            UseItem.Output.SlotSpent -> SLOT_ALREADY_USED
            is UseItem.Output.Invalid -> output.errors.first().message()
            UseItem.Output.NotFound -> ITEM_NOT_FOUND
        }
    }

    override fun adjust(itemId: Uuid, delta: Int) = runThenReload {
        when (useCases.adjustItemCount.execute(AdjustItemCount.Input(characterId, itemId, delta))) {
            AdjustItemCount.Output.Adjusted -> null
            AdjustItemCount.Output.NotFound -> ITEM_NOT_FOUND
        }
    }
}
