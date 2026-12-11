package com.dndstats.android.ui.charactersheet

import com.dndstats.android.ui.characterNotFound
import com.dndstats.android.ui.message
import com.dndstats.usecases.play.AddCondition
import com.dndstats.usecases.play.RemoveCondition
import com.dndstats.usecases.play.SetExhaustionLevel
import com.dndstats.usecases.play.StartConcentrating
import com.dndstats.usecases.play.StopConcentrating
import kotlin.uuid.Uuid

internal class ConditionCommands(private val useCases: ConditionUseCases, private val characterId: Uuid) {

    fun addCondition(name: String): String? =
        when (val output = useCases.addCondition.execute(AddCondition.Input(characterId, name))) {
            AddCondition.Output.Applied -> null
            is AddCondition.Output.Invalid -> output.errors.first().message()
            AddCondition.Output.NotFound -> characterNotFound(characterId)
        }

    fun removeCondition(name: String): String? =
        when (val output = useCases.removeCondition.execute(RemoveCondition.Input(characterId, name))) {
            RemoveCondition.Output.Applied -> null
            is RemoveCondition.Output.Invalid -> output.errors.first().message()
            RemoveCondition.Output.NotFound -> characterNotFound(characterId)
        }

    fun exhaustion(level: Int): String? =
        when (val output = useCases.setExhaustionLevel.execute(SetExhaustionLevel.Input(characterId, level))) {
            SetExhaustionLevel.Output.Applied -> null
            is SetExhaustionLevel.Output.Invalid -> output.errors.first().message()
            SetExhaustionLevel.Output.NotFound -> characterNotFound(characterId)
        }

    fun concentrate(label: String): String? =
        when (val output = useCases.startConcentrating.execute(StartConcentrating.Input(characterId, label))) {
            StartConcentrating.Output.Applied -> null
            is StartConcentrating.Output.Invalid -> output.errors.first().message()
            StartConcentrating.Output.NotFound -> characterNotFound(characterId)
        }

    fun stopConcentrating(): String? =
        when (useCases.stopConcentrating.execute(StopConcentrating.Input(characterId))) {
            StopConcentrating.Output.Applied -> null
            StopConcentrating.Output.NotFound -> characterNotFound(characterId)
        }
}
