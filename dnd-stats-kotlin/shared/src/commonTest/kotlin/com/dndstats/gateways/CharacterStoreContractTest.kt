package com.dndstats.gateways

import com.dndstats.domain.AbilityScore
import com.dndstats.domain.AbilityScores
import com.dndstats.domain.ActionCost
import com.dndstats.domain.Character
import com.dndstats.domain.CharacterClass
import com.dndstats.domain.CharacterDetails
import com.dndstats.domain.Combat
import com.dndstats.domain.Concentration
import com.dndstats.domain.Condition
import com.dndstats.domain.DamageType
import com.dndstats.domain.Dice
import com.dndstats.domain.Die
import com.dndstats.domain.ExhaustionLevel
import com.dndstats.domain.Feature
import com.dndstats.domain.Feet
import com.dndstats.domain.Healing
import com.dndstats.domain.HitPointAmount
import com.dndstats.domain.HitPoints
import com.dndstats.domain.Item
import com.dndstats.domain.Level
import com.dndstats.domain.LogEntry
import com.dndstats.domain.Name
import com.dndstats.domain.PlayEvent
import com.dndstats.domain.PlayState
import com.dndstats.domain.Recharge
import com.dndstats.domain.ScoreName
import com.dndstats.domain.Species
import com.dndstats.domain.SpellLevel
import com.dndstats.domain.Timestamp
import com.dndstats.domain.TurnSlot
import com.dndstats.domain.UsesFormula
import com.dndstats.domain.Vitality
import com.dndstats.domain.Weapon
import com.dndstats.domain.WeaponAbility
import com.dndstats.domain.addCondition
import com.dndstats.domain.addFeature
import com.dndstats.domain.addItem
import com.dndstats.domain.addWeapon
import com.dndstats.domain.adjustItemCount
import com.dndstats.domain.adjusted
import com.dndstats.domain.equip
import com.dndstats.domain.equipped
import com.dndstats.domain.equippedWeapon
import com.dndstats.domain.itemCount
import com.dndstats.domain.longRest
import com.dndstats.domain.removeFeature
import com.dndstats.domain.removeItem
import com.dndstats.domain.removeWeapon
import com.dndstats.domain.replaceWeapon
import com.dndstats.domain.restoreSlot
import com.dndstats.domain.restoreUse
import com.dndstats.domain.restored
import com.dndstats.domain.slotsOf
import com.dndstats.domain.spendSlot
import com.dndstats.domain.spent
import com.dndstats.domain.startCombat
import com.dndstats.domain.startConcentrating
import com.dndstats.domain.takeDamage
import com.dndstats.domain.unequip
import com.dndstats.domain.useFeature
import com.dndstats.domain.used
import com.dndstats.usecases.CharacterStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

abstract class CharacterStoreContractTest {

    abstract fun createStore(): CharacterStore

    private fun createCharacter(name: String) = Character(
        CharacterDetails(
            name = Name(name),
            species = Species("Human"),
            characterClass = CharacterClass.PALADIN,
            level = Level(1),
        )
    )

    @Test
    fun `getAll returns empty list when store is empty`() {
        val store = createStore()
        assertTrue(store.getAll().isEmpty())
    }

    @Test
    fun `getAll returns characters in insertion order (oldest first)`() {
        val store = createStore()
        val id1 = store.save(createCharacter("Aria"))
        val id2 = store.save(createCharacter("Borin"))
        val id3 = store.save(createCharacter("Cass"))

        val all = store.getAll()
        assertEquals(3, all.size)
        assertEquals(id1, all[0].id)
        assertEquals("Aria", all[0].character.details.name.value)
        assertEquals(id2, all[1].id)
        assertEquals("Borin", all[1].character.details.name.value)
        assertEquals(id3, all[2].id)
        assertEquals("Cass", all[2].character.details.name.value)
    }

    @Test
    fun `delete removes character and returns true`() {
        val store = createStore()
        val id = store.save(createCharacter("Aria"))

        val deleted = store.delete(id)
        assertTrue(deleted)
        assertTrue(store.getAll().isEmpty())
        assertNull(store.get(id))
    }

    @Test
    fun `delete non-existent character returns false`() {
        val store = createStore()
        val deleted = store.delete(Uuid.random())
        assertFalse(deleted)
    }

    @Test
    fun `update modifies existing character in-place and returns true`() {
        val store = createStore()
        val id = store.save(createCharacter("Aria"))
        val updatedCharacter = createCharacter("Aria the Great")

        val result = store.update(id, updatedCharacter)

        assertTrue(result)
        assertEquals("Aria the Great", assertNotNull(store.get(id)).details.name.value)
    }

    @Test
    fun `update non-existent character returns false`() {
        val store = createStore()
        val result = store.update(Uuid.random(), createCharacter("Ghost"))

        assertFalse(result)
    }

    @Test
    fun `get returns saved character with all stats intact`() {
        val store = createStore()
        val character = Character(
            CharacterDetails(
                name = Name("Aria"),
                species = Species("Elf"),
                characterClass = CharacterClass.WIZARD,
                level = Level(7),
                abilityScores = AbilityScores(
                    AbilityScore(8),
                    AbilityScore(14),
                    AbilityScore(13),
                    AbilityScore(18),
                    AbilityScore(12),
                    AbilityScore(10)
                ),
                armourClassOverride = 15,
            )
        )

        val id = store.save(character)

        val loaded = assertNotNull(store.get(id))
        assertEquals(character, loaded)
        assertEquals(18, loaded.getStat(ScoreName.INTELLIGENCE).score.value)
        assertEquals(15, loaded.armourClass())
    }

    @Test
    fun `get preserves absent armour class override`() {
        val store = createStore()
        val id = store.save(createCharacter("Aria"))

        assertEquals(null, assertNotNull(store.get(id)).details.armourClassOverride)
    }

    @Test
    fun `get unknown id returns null`() {
        val store = createStore()
        assertNull(store.get(Uuid.random()))
    }

    @Test
    fun `update replaces all stats`() {
        val store = createStore()
        val id = store.save(createCharacter("Aria"))
        val updated = Character(
            CharacterDetails(
                name = Name("Aria"),
                species = Species("Human"),
                characterClass = CharacterClass.PALADIN,
                level = Level(5),
                abilityScores = AbilityScores(
                    AbilityScore(16),
                    AbilityScore(10),
                    AbilityScore(14),
                    AbilityScore(8),
                    AbilityScore(12),
                    AbilityScore(17)
                ),
                armourClassOverride = 18,
            )
        )

        store.update(id, updated)

        assertEquals(updated, store.get(id))
    }

    private fun weapon(name: String, proficient: Boolean = true) = Weapon(
        id = Uuid.random(),
        name = Name(name),
        damageDice = Dice(2, Die.D6),
        damageType = DamageType.PIERCING,
        ability = WeaponAbility.DEXTERITY,
        magicBonus = 2,
        proficient = proficient,
    )

    @Test
    fun `saved weapons round trip in order`() {
        val store = createStore()
        val bow = weapon("Bow")
        val dagger = weapon("Dagger", proficient = false)

        val id = store.save(createCharacter("Aria").addWeapon(bow).addWeapon(dagger))

        assertEquals(listOf(bow, dagger), assertNotNull(store.get(id)).weapons)
        assertEquals(listOf(bow, dagger), store.getAll().single().character.weapons)
    }

    @Test
    fun `update replaces the weapon list`() {
        val store = createStore()
        val bow = weapon("Bow")
        val dagger = weapon("Dagger")
        val character = createCharacter("Aria").addWeapon(bow).addWeapon(dagger)
        val id = store.save(character)

        store.update(id, character.removeWeapon(bow.id).replaceWeapon(dagger.copy(name = Name("Stiletto"))))

        assertEquals(listOf(dagger.copy(name = Name("Stiletto"))), assertNotNull(store.get(id)).weapons)
    }

    @Test
    fun `equipped weapon round trips`() {
        val store = createStore()
        val bow = weapon("Bow")
        val dagger = weapon("Dagger")

        val id = store.save(createCharacter("Aria").addWeapon(bow).addWeapon(dagger).equip(dagger.id).equipped())

        assertEquals(dagger, assertNotNull(store.get(id)).equippedWeapon())
        assertEquals(dagger, store.getAll().single().character.equippedWeapon())
    }

    @Test
    fun `update changes and clears the equipped weapon`() {
        val store = createStore()
        val bow = weapon("Bow")
        val dagger = weapon("Dagger")
        val character = createCharacter("Aria").addWeapon(bow).addWeapon(dagger).equip(bow.id).equipped()
        val id = store.save(character)

        store.update(id, character.equip(dagger.id).equipped())
        assertEquals(dagger, assertNotNull(store.get(id)).equippedWeapon())

        store.update(id, character.unequip())
        assertNull(assertNotNull(store.get(id)).equippedWeapon())
    }

    @Test
    fun `weapons stay with their own character`() {
        val store = createStore()
        val bow = weapon("Bow")
        val ariaId = store.save(createCharacter("Aria").addWeapon(bow))
        val borinId = store.save(createCharacter("Borin"))

        assertEquals(listOf(bow), assertNotNull(store.get(ariaId)).weapons)
        assertTrue(assertNotNull(store.get(borinId)).weapons.isEmpty())
    }

    @Test
    fun `play state round trips and survives updates`() {
        val store = createStore()
        val playState = PlayState(vitality = Vitality(damageTaken = HitPoints(4), temporaryHitPoints = HitPoints(3)))
        val id = store.save(createCharacter("Aria").withPlayState(playState))

        assertEquals(playState, assertNotNull(store.get(id)).playState)
        assertEquals(playState, store.getAll().single().character.playState)

        store.update(id, createCharacter("Aria").withPlayState(PlayState(vitality = Vitality(damageTaken = HitPoints(1)))))
        assertEquals(PlayState(vitality = Vitality(damageTaken = HitPoints(1))), assertNotNull(store.get(id)).playState)
    }

    @Test
    fun `conditions, exhaustion and concentration round trip and survive updates`() {
        val store = createStore()
        val playState = PlayState(
            conditions = setOf(Condition.POISONED, Condition.PRONE),
            exhaustionLevel = ExhaustionLevel(2),
            concentration = Concentration("Bless"),
        )
        val id = store.save(createCharacter("Aria").withPlayState(playState))

        assertEquals(playState, assertNotNull(store.get(id)).playState)
        assertEquals(playState, store.getAll().single().character.playState)

        val changed = PlayState(conditions = setOf(Condition.BLINDED), concentration = Concentration(null))
        store.update(id, createCharacter("Aria").withPlayState(changed))
        assertEquals(changed, assertNotNull(store.get(id)).playState)
    }

    @Test
    fun `features and spent uses round trip and survive updates`() {
        val store = createStore()
        val surge =
            Feature(Uuid.random(), Name("Action Surge"), ActionCost.FREE, UsesFormula.Fixed(2), Recharge.SHORT_REST)
        val inspiration = Feature(
            Uuid.random(),
            Name("Bardic Inspiration"),
            ActionCost.BONUS_ACTION,
            UsesFormula.AbilityModifier(ScoreName.CHARISMA),
            Recharge.LONG_REST,
        )
        val ki = Feature(Uuid.random(), Name("Ki"), ActionCost.ACTION, UsesFormula.CharacterLevel, Recharge.SHORT_REST)
        val character =
            createCharacter("Aria").addFeature(surge).addFeature(inspiration).addFeature(ki).useFeature(surge.id).used()
        val id = store.save(character)

        assertEquals(character, store.get(id))
        assertEquals(character, store.getAll().single().character)

        val edited = character.removeFeature(inspiration.id).restoreUse(surge.id).restored()
        store.update(id, edited)
        assertEquals(edited, store.get(id))
    }

    @Test
    fun `combat state round trips and survives updates`() {
        val store = createStore()
        val fighting =
            PlayState(combat = Combat(round = 3, usedSlots = setOf(TurnSlot.ACTION, TurnSlot.REACTION), feetMoved = Feet(15)))
        val id = store.save(createCharacter("Aria").withPlayState(fighting))

        assertEquals(fighting, assertNotNull(store.get(id)).playState)

        store.update(id, createCharacter("Aria"))
        assertEquals(null, assertNotNull(store.get(id)).playState.combat)
    }

    @Test
    fun `spent spell slots round trip and survive updates`() {
        val store = createStore()
        val bard = Character(CharacterDetails(Name("Aria"), Species("Human"), CharacterClass.BARD, Level(3)))
        val spent = bard.spendSlot(SpellLevel(1)).spent().spendSlot(SpellLevel(2)).spent()
        val id = store.save(spent)

        assertEquals(slotsOf(1 to 1, 2 to 1), assertNotNull(store.get(id)).playState.spentSlots)
        assertEquals(spent, store.getAll().single().character)

        store.update(id, spent.restoreSlot(SpellLevel(2)).restored())
        assertEquals(slotsOf(1 to 1), assertNotNull(store.get(id)).playState.spentSlots)
    }

    @Test
    fun `items round trip and survive updates`() {
        val store = createStore()
        val potion = Item(Uuid.random(), Name("Potion of healing"), ActionCost.ACTION, Healing(Dice(2, Die.D4), 2))
        val rope = Item(Uuid.random(), Name("Rope"))
        val packed = createCharacter("Aria").addItem(potion, count = 2).addItem(rope, count = 1)
        val id = store.save(packed)

        assertEquals(packed, store.get(id))
        assertEquals(packed, store.getAll().single().character)

        store.update(id, packed.removeItem(rope.id).adjustItemCount(potion.id, -1).adjusted())
        val updated = assertNotNull(store.get(id))
        assertEquals(listOf(potion), updated.items)
        assertEquals(mapOf(potion.id to 1), updated.playState.itemCounts)

        store.update(id, updated.adjustItemCount(potion.id, -1).adjusted())
        assertEquals(0, assertNotNull(store.get(id)).itemCount(potion))
    }

    @Test
    fun `spent hit dice round trip`() {
        val store = createStore()
        val id = store.save(createCharacter("Aria").withPlayState(PlayState(vitality = Vitality(spentHitDice = 1))))

        assertEquals(1, assertNotNull(store.get(id)).playState.vitality.spentHitDice)
    }

    private fun entry(event: PlayEvent, before: Character, after: Character) = LogEntry(
        id = Uuid.random(),
        at = Timestamp(1_700_000_000_000),
        round = after.playState.combat?.round,
        event = event,
        snapshot = before.playState,
        session = after.playState.session,
        buildVersion = after.buildVersion,
    )

    @Test
    fun `recording saves the character and appends the entry together`() {
        val store = createStore()
        val aria = createCharacter("Aria").addItem(Item(Uuid.random(), Name("Rope")), count = 2).startCombat()
        val id = store.save(aria)
        val hurt = aria.takeDamage(HitPointAmount(3)).addCondition(Condition.PRONE).startConcentrating(Concentration("Bless"))
        val damage = entry(PlayEvent.Damage(HitPointAmount(3)), aria, hurt)
        val healed = entry(PlayEvent.ItemUsed(Name("Rope"), null), hurt, hurt)

        assertTrue(store.record(id, hurt, damage))
        assertTrue(store.record(id, hurt, healed))

        assertEquals(hurt, store.get(id))
        assertEquals(listOf(damage, healed), store.log(id))
    }

    @Test
    fun `recording for an unknown character changes nothing`() {
        val store = createStore()
        val missing = Uuid.random()
        val aria = createCharacter("Aria")

        assertFalse(store.record(missing, aria, entry(PlayEvent.LongRested, aria, aria)))
        assertTrue(store.log(missing).isEmpty())
    }

    @Test
    fun `undo restores the character and removes the entry together`() {
        val store = createStore()
        val aria = createCharacter("Aria")
        val id = store.save(aria)
        val hurt = aria.takeDamage(HitPointAmount(3))
        val damage = entry(PlayEvent.Damage(HitPointAmount(3)), aria, hurt)
        store.record(id, hurt, damage)

        assertFalse(store.undo(id, aria, Uuid.random()))
        assertTrue(store.undo(id, aria, damage.id))

        assertEquals(aria.playState, assertNotNull(store.get(id)).playState)
        assertTrue(store.log(id).isEmpty())
    }

    @Test
    fun `entries from earlier sessions or build versions lose their snapshots`() {
        val store = createStore()
        val aria = createCharacter("Aria")
        val id = store.save(aria)
        val hurt = aria.takeDamage(HitPointAmount(3))
        store.record(id, hurt, entry(PlayEvent.Damage(HitPointAmount(3)), aria, hurt))
        val rested = hurt.longRest().character

        store.record(id, rested, entry(PlayEvent.LongRested, hurt, rested))

        assertEquals(listOf(null, hurt.playState), store.log(id).map { it.snapshot })
    }

    @Test
    fun `deleting a character deletes its log`() {
        val store = createStore()
        val aria = createCharacter("Aria")
        val id = store.save(aria)
        store.record(id, aria, entry(PlayEvent.CombatStarted, aria, aria))

        store.delete(id)

        assertTrue(store.log(id).isEmpty())
    }

    @Test
    fun `speed round trips and survives updates`() {
        val store = createStore()
        val slow = createCharacter("Aria").let { it.withDetails(it.details.copy(speed = Feet(25))) }
        val id = store.save(slow)

        assertEquals(Feet(25), assertNotNull(store.get(id)).details.speed)

        store.update(id, slow.withDetails(slow.details.copy(speed = Feet(40))))
        assertEquals(Feet(40), assertNotNull(store.get(id)).details.speed)
    }

    @Test
    fun `characters saved without play state are at full hit points`() {
        val store = createStore()
        val id = store.save(createCharacter("Aria"))

        assertEquals(PlayState(), assertNotNull(store.get(id)).playState)
    }

    @Test
    fun `atomically returns the block result and keeps writes made inside it`() {
        val store = createStore()
        val id = store.save(createCharacter("Aria"))

        val result = store.atomically {
            val character = assertNotNull(store.get(id))
            store.update(id, character.withDetails(character.details.copy(name = Name("Aria the Bold"))))
        }

        assertTrue(result)
        assertEquals("Aria the Bold", assertNotNull(store.get(id)).details.name.value)
    }

    @Test
    fun `atomically can be nested`() {
        val store = createStore()

        val id = store.atomically { store.atomically { store.save(createCharacter("Aria")) } }

        assertEquals("Aria", assertNotNull(store.get(id)).details.name.value)
    }
}

class InMemoryCharacterStoreTest : CharacterStoreContractTest() {
    override fun createStore(): CharacterStore = InMemoryCharacterStore()
}
