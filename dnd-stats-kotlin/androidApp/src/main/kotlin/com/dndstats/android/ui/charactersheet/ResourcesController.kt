package com.dndstats.android.ui.charactersheet

import com.dndstats.android.ui.FEATURE_NOT_FOUND
import com.dndstats.android.ui.NO_SLOTS_LEFT
import com.dndstats.android.ui.NO_USES_LEFT
import com.dndstats.android.ui.SLOT_ALREADY_USED
import com.dndstats.android.ui.SLOT_NOT_FOUND
import com.dndstats.android.ui.characterNotFound
import com.dndstats.usecases.features.RestoreFeatureUse
import com.dndstats.usecases.features.UseFeature
import com.dndstats.usecases.play.RestoreSpellSlot
import com.dndstats.usecases.play.SpendSpellSlot
import kotlin.uuid.Uuid

interface ResourceCommands {
    fun useFeature(featureId: Uuid)
    fun restoreFeatureUse(featureId: Uuid)
    fun spendSlot(level: Int)
    fun restoreSlot(level: Int)
}

class ResourcesController(
    private val useCases: ResourceUseCases,
    private val characterId: Uuid,
    private val runThenReload: (() -> String?) -> Unit,
) : ResourceCommands {

    override fun useFeature(featureId: Uuid) = runThenReload {
        when (useCases.useFeature.execute(UseFeature.Input(characterId, featureId))) {
            UseFeature.Output.Used -> null
            UseFeature.Output.NoUsesLeft -> NO_USES_LEFT
            UseFeature.Output.SlotSpent -> SLOT_ALREADY_USED
            UseFeature.Output.NotFound -> FEATURE_NOT_FOUND
        }
    }

    override fun restoreFeatureUse(featureId: Uuid) = runThenReload {
        when (useCases.restoreFeatureUse.execute(RestoreFeatureUse.Input(characterId, featureId))) {
            RestoreFeatureUse.Output.Restored -> null
            RestoreFeatureUse.Output.NotFound -> FEATURE_NOT_FOUND
        }
    }

    override fun spendSlot(level: Int) = runThenReload {
        when (useCases.spendSpellSlot.execute(SpendSpellSlot.Input(characterId, level))) {
            SpendSpellSlot.Output.Spent -> null
            SpendSpellSlot.Output.NoSlotsLeft -> NO_SLOTS_LEFT
            SpendSpellSlot.Output.NoSuchSlotLevel -> SLOT_NOT_FOUND
            SpendSpellSlot.Output.NotFound -> characterNotFound(characterId)
        }
    }

    override fun restoreSlot(level: Int) = runThenReload {
        when (useCases.restoreSpellSlot.execute(RestoreSpellSlot.Input(characterId, level))) {
            RestoreSpellSlot.Output.Restored -> null
            RestoreSpellSlot.Output.NoSuchSlotLevel -> SLOT_NOT_FOUND
            RestoreSpellSlot.Output.NotFound -> characterNotFound(characterId)
        }
    }
}
