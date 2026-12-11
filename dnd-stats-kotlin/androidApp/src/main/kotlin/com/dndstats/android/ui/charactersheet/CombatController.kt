package com.dndstats.android.ui.charactersheet

import com.dndstats.android.ui.characterNotFound
import com.dndstats.android.ui.message
import com.dndstats.usecases.combat.EndCombat
import com.dndstats.usecases.combat.SetMovement
import com.dndstats.usecases.combat.SetTurnSlot
import com.dndstats.usecases.combat.Slot
import com.dndstats.usecases.combat.StartCombat
import com.dndstats.usecases.combat.StartTurn
import kotlin.uuid.Uuid

interface CombatActions {
    fun startCombat()
    fun endCombat()
    fun startTurn()
    fun setSlot(slot: Slot, used: Boolean)
    fun setMovement(feet: Int)
}

class CombatUseCases(
    val startCombat: StartCombat,
    val endCombat: EndCombat,
    val startTurn: StartTurn,
    val setTurnSlot: SetTurnSlot,
    val setMovement: SetMovement,
)

class CombatController(
    private val useCases: CombatUseCases,
    private val characterId: Uuid,
    private val runThenReload: (() -> String?) -> Unit,
) : CombatActions {

    override fun startCombat() = runThenReload {
        when (useCases.startCombat.execute(StartCombat.Input(characterId))) {
            StartCombat.Output.Started -> null
            StartCombat.Output.NotFound -> characterNotFound(characterId)
        }
    }

    override fun endCombat() = runThenReload {
        when (useCases.endCombat.execute(EndCombat.Input(characterId))) {
            EndCombat.Output.Ended -> null
            EndCombat.Output.NotFound -> characterNotFound(characterId)
        }
    }

    override fun startTurn() = runThenReload {
        when (useCases.startTurn.execute(StartTurn.Input(characterId))) {
            StartTurn.Output.Started, StartTurn.Output.NotInCombat -> null
            StartTurn.Output.NotFound -> characterNotFound(characterId)
        }
    }

    override fun setSlot(slot: Slot, used: Boolean) = runThenReload {
        when (useCases.setTurnSlot.execute(SetTurnSlot.Input(characterId, slot, used))) {
            SetTurnSlot.Output.Applied, SetTurnSlot.Output.NotInCombat -> null
            SetTurnSlot.Output.NotFound -> characterNotFound(characterId)
        }
    }

    override fun setMovement(feet: Int) = runThenReload {
        when (val output = useCases.setMovement.execute(SetMovement.Input(characterId, feet))) {
            SetMovement.Output.Applied, SetMovement.Output.NotInCombat -> null
            is SetMovement.Output.Invalid -> output.errors.first().message()
            SetMovement.Output.NotFound -> characterNotFound(characterId)
        }
    }
}
