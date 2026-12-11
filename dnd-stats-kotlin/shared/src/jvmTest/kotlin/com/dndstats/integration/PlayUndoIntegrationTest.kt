package com.dndstats.integration

import com.dndstats.gateways.InMemoryCharacterStore
import com.dndstats.usecases.ClassOption
import com.dndstats.usecases.character.CharacterInput
import com.dndstats.usecases.character.CreateCharacter
import com.dndstats.usecases.combat.SetMovement
import com.dndstats.usecases.combat.SetTurnSlot
import com.dndstats.usecases.combat.Slot
import com.dndstats.usecases.combat.StartCombat
import com.dndstats.usecases.log.UndoLastEntry
import com.dndstats.usecases.play.TakeDamage
import com.dndstats.usecases.sheet.GetCharacterSheet
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class PlayUndoIntegrationTest {

    private val store = InMemoryCharacterStore()
    private val scores = CharacterInput.AbilityScoreInput(15, 13, 14, 10, 12, 8)
    private val id = assertIs<CreateCharacter.Output.Created>(
        CreateCharacter(store).execute(CreateCharacter.Input(CharacterInput("Aria", "Human", ClassOption.PALADIN, 1, scores))),
    ).id

    private fun sheet() = assertIs<GetCharacterSheet.Output.Found>(GetCharacterSheet(store).execute(GetCharacterSheet.Input(id))).sheet

    private fun undo() = UndoLastEntry(store).execute(UndoLastEntry.Input(id))

    @Test
    fun `undo steps back through movement and turn slots one change at a time`() {
        StartCombat(store).execute(StartCombat.Input(id))
        TakeDamage(store).execute(TakeDamage.Input(id, 5))
        SetMovement(store).execute(SetMovement.Input(id, 30))
        SetTurnSlot(store).execute(SetTurnSlot.Input(id, Slot.REACTION, true))

        undo()
        assertEquals(false, sheet().combat?.reactionUsed)
        assertEquals(30, sheet().combat?.feetMoved)
        assertEquals(sheet().hitpoints - 5, sheet().currentHitpoints)

        undo()
        assertEquals(0, sheet().combat?.feetMoved)
        assertEquals(sheet().hitpoints - 5, sheet().currentHitpoints)

        undo()
        assertEquals(sheet().hitpoints, sheet().currentHitpoints)
    }
}
