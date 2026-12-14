package com.dndstats.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.uuid.Uuid

class ItemTest {

    private val id = Uuid.parse("00000000-0000-0000-0000-0000000000b1")
    private val potion = Item(id, Name("Potion of healing"), ActionCost.ACTION, Healing(Dice(2, Die.D4), 2))
    private val brakka = Character(
        CharacterDetails(Name("Brakka"), Species("Dwarf"), CharacterClass.FIGHTER, Level(5))
    ).addItem(potion, count = 2)

    @Test
    fun `a valid draft builds a trimmed item, with or without healing`() {
        assertEquals(Validated.Valid(potion), ItemDraft(" Potion of healing ", 2, ActionCost.ACTION, 2, 4, 2).validate(id))
        assertEquals(Validated.Valid(Item(id, Name("Rope"))), ItemDraft("Rope", 1, null, null, 4, 0).validate(id))
    }

    @Test
    fun `validation collects every error`() {
        assertEquals(
            Validated.Invalid(
                listOf(
                    ItemError.InvalidName(NameError.Required),
                    ItemError.CountOutOfRange(0..999),
                    ItemError.InvalidHealingDice(DiceError.CountOutOfRange(1..10)),
                    ItemError.InvalidHealingDice(DiceError.UnsupportedDie(Healing.DICE)),
                    ItemError.HealingBonusOutOfRange(0..20),
                ),
            ),
            ItemDraft(" ", 1000, null, 11, 20, 21).validate(id),
        )
        assertEquals(
            Validated.Invalid(listOf(ItemError.InvalidName(NameError.TooLong(50)))),
            ItemDraft("x".repeat(51), 1, null, null, 4, 0).validate(id),
        )
    }

    @Test
    fun `the healing average rounds down`() {
        assertEquals(7, Healing(Dice(2, Die.D4), 2).average())
        assertEquals(3, Healing(Dice(1, Die.D6), 0).average())
        assertEquals("2d4 + 2", Healing(Dice(2, Die.D4), 2).toString())
        assertEquals("1d6", Healing(Dice(1, Die.D6), 0).toString())
    }

    @Test
    fun `using a healing item counts it down and heals in one change`() {
        val hurt = brakka.takeDamage(HitPointAmount(10))

        val used = assertIs<ItemUse.Used>(hurt.useItem(potion.id, HitPointAmount(5))).character

        assertEquals(1, used.itemCount(potion))
        assertEquals(hurt.currentHitPoints() + HitPoints(5), used.currentHitPoints())
    }

    @Test
    fun `a healing item heals by its average when no amount is given`() {
        val hurt = brakka.takeDamage(HitPointAmount(10))

        val used = assertIs<ItemUse.Used>(hurt.useItem(potion.id)).character

        assertEquals(hurt.currentHitPoints() + HitPoints(7), used.currentHitPoints())
    }

    @Test
    fun `using with none left or without an action cost is an outcome`() {
        assertEquals(ItemUse.NoneLeft, brakka.replaceItem(potion, count = 0).useItem(potion.id))
        val rope = Item(Uuid.random(), Name("Rope"))
        assertEquals(ItemUse.NotUsable, brakka.addItem(rope, count = 1).useItem(rope.id))
    }

    @Test
    fun `in combat using an item uses its turn slot`() {
        val fighting = brakka.startCombat()

        val used = assertIs<ItemUse.Used>(fighting.useItem(potion.id)).character

        assertEquals(true, used.playState.combat?.isUsed(TurnSlot.ACTION))
        assertEquals(ItemUse.SlotSpent, used.useItem(id))
    }

    @Test
    fun `an item the character does not carry is not found`() {
        val stranger = Uuid.random()

        assertEquals(ItemUse.NotFound, brakka.useItem(stranger))
        assertEquals(ItemAdjustment.NotFound, brakka.adjustItemCount(stranger, 1))
    }

    @Test
    fun `adjusting reports the item and its count before and after`() {
        val adjustment = assertIs<ItemAdjustment.Adjusted>(brakka.adjustItemCount(potion.id, 2))
        assertEquals(Triple(potion, 2, 4), Triple(adjustment.item, adjustment.from, adjustment.to))
        assertEquals(4, adjustment.character.itemCount(potion))
    }

    @Test
    fun `counts stay between 0 and 999`() {
        assertEquals(0, brakka.adjustItemCount(potion.id, -5).adjusted().itemCount(potion))
        assertEquals(999, brakka.adjustItemCount(potion.id, 2000).adjusted().itemCount(potion))
        assertEquals(3, brakka.adjustItemCount(potion.id, 1).adjusted().itemCount(potion))
        assertFailsWith<IllegalArgumentException> { brakka.replaceItem(potion, count = 1000) }
    }

    @Test
    fun `items can be replaced and removed`() {
        val replaced = brakka.replaceItem(potion.copy(name = Name("Greater healing")), count = 5)
        assertEquals("Greater healing", replaced.item(id)?.name?.value)
        assertEquals(5, replaced.itemCount(potion))
        val removed = brakka.removeItem(id)
        assertEquals(emptyList(), removed.items)
        assertEquals(emptyMap(), removed.playState.itemCounts)
    }

    @Test
    fun `changing an item count is play, not a change to the build`() {
        assertEquals(brakka.buildVersion, brakka.adjustItemCount(potion.id, 1).adjusted().buildVersion)
        assertEquals(brakka.buildVersion + 1, brakka.replaceItem(potion, count = 3).buildVersion)
    }
}
