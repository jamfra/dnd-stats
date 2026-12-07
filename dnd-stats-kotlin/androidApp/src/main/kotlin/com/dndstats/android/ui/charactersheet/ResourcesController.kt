package com.dndstats.android.ui.charactersheet

import com.dndstats.android.ui.FEATURE_NOT_FOUND
import com.dndstats.android.ui.SLOT_NOT_FOUND
import com.dndstats.android.ui.characterNotFound
import com.dndstats.usecases.RestoreFeatureUse
import com.dndstats.usecases.RestoreSpellSlot
import com.dndstats.usecases.SpendSpellSlot
import com.dndstats.usecases.UseFeature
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
            UseFeature.Output.Used, UseFeature.Output.NoUsesLeft, UseFeature.Output.SlotSpent -> null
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
            SpendSpellSlot.Output.Spent, SpendSpellSlot.Output.NoSlotsLeft -> null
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
