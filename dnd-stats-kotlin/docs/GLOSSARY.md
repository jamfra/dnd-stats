# Domain glossary

The terms used in `com.dndstats.domain` (`shared/src/commonMain/kotlin/com/dndstats/domain`). Code names are in backticks. Where the code encodes a 5e rule, the rule is given.

## Character, build and play state

- **Character** (`Character`): The aggregate root. A character is made of its **build** (what the character *is*) and its **play state** (what has happened to it at the table). Every change goes through `Character`, which keeps the two consistent.
- **Build**: The parts of a character set by its player outside of play: `CharacterDetails`, weapons, features and items. Every build change goes through `rebuild`, which bumps the **build version** and **fits** the play state to the new build.
- **Build version** (`Character.buildVersion`): A counter that goes up by one on every build change. Used by the play log to stop undo from crossing a build change.
- **Character details** (`CharacterDetails`): Name, species, class, level, ability scores, armour class override and speed. Validated together by `CharacterDetails.validate`.
- **Play state** (`PlayState`): Everything that changes during play: vitality, conditions, exhaustion, concentration, spent feature uses, spent spell slots, item counts, the current combat and the session number.
- **Fitting** (`PlayState.fittedTo`): Clamping the play state after a build change so it still makes sense. Damage is capped at the new max hit points, spent hit dice at the new level, spent uses and slots at the new maximums, movement at the new speed. Counts for removed items are dropped. `Character` requires its play state to be already fitted.
- **Session** (`PlayState.session`): A play session, numbered from 1. A long rest starts the next session.
- **Character preview** (`CharacterPreview`): Derived numbers (modifiers, armour class, max hit points, proficiency bonus, hit die, saving throws) worked out from raw form input, which may be partly invalid. Each value is `null` when the input needed for it is invalid.

## Identity and descriptive values

- **Name** (`Name`): A trimmed, non-blank name of up to 50 characters. Used for characters, weapons, features and items.
- **Species** (`Species`): Free text of up to 50 characters, possibly empty (e.g. "Elf").
- **Class** (`CharacterClass`): One of the twelve 5e classes. Fixes the **hit die**, the **saving throw proficiencies**, the **spellcasting ability** and the **caster type**.
- **Level** (`Level`): Character level, 1 to 20.

## Abilities and proficiency

- **Ability** (`ScoreName`): One of Strength, Dexterity, Constitution, Intelligence, Wisdom and Charisma.
- **Ability score** (`AbilityScore`): An ability's value, 1 to 30. Defaults are the 5e standard array (15, 13, 14, 10, 12, 8).
- **Ability modifier** (`AbilityScore.modifier`): `floor((score - 10) / 2)`.
- **Proficiency bonus** (`Level.proficiencyBonus`): `2 + (level - 1) / 4`, so +2 at level 1 up to +6 at level 17.
- **Saving throw** (`Character.StatResult.savingThrow`): The ability modifier, plus the proficiency bonus if the class is proficient in that save.
- **Stat result** (`Character.StatResult`): One ability's score, modifier, saving throw and whether the character is proficient in that save.
- **Armour class** (`Character.armourClass`): The **armour class override** if one is set, otherwise unarmoured AC: `10 + Dexterity modifier`.
- **Armour class override** (`CharacterDetails.armourClassOverride`): A fixed AC from 1 to 30 that the player enters to account for armour and shields, which aren't modelled.
- **Speed** (`CharacterDetails.speed`): Walking speed in feet, 0 to 120. Defaults to 30.
- **Feet** (`Feet`): A distance: a non-negative multiple of 5.

## Hit points and vitality

- **Hit points** (`HitPoints`): A non-negative hit point total. Subtraction stops at zero.
- **Hit point amount** (`HitPointAmount`): A positive amount (at least 1) of damage, healing or temporary hit points to apply.
- **Max hit points** (`Character.maxHitPoints`): Hit die maximum + Constitution modifier at level 1, then for each later level the hit die's fixed average (`sides / 2 + 1`) + Constitution modifier, at least 1 per level.
- **Current hit points** (`Character.currentHitPoints`): Max hit points minus damage taken.
- **Vitality** (`Vitality`): The part of play state that tracks hit points and hit dice. It stores **damage taken** rather than current hit points, so a change to max hit points carries current hit points along with it.
- **Damage taken** (`Vitality.damageTaken`): How far below max hit points the character is. Never more than max hit points.
- **Temporary hit points** (`Vitality.temporaryHitPoints`): A buffer that absorbs damage first. Gaining more keeps the larger amount; they don't stack. Healing doesn't restore them, and a long rest clears them.
- **Hit die** (`CharacterClass.hitDie`): The class's die (d6 to d12). It sets max hit points and is rolled to heal on a short rest.
- **Hit dice** (`Vitality.spentHitDice`, `Character.remainingHitDice`): The pool of hit dice, one per level. Spent on a short rest and partly recovered on a long rest.

## Conditions, exhaustion and concentration

- **Condition** (`Condition`): One of the 14 standard 5e conditions (blinded, charmed, …, unconscious). A character has a set of them. Stored by name.
- **Exhaustion level** (`ExhaustionLevel`): 0 (none) to 6. A long rest lowers it by one.
- **Concentration** (`Concentration`): The character is concentrating on a spell or effect, with an optional label of up to 60 characters (e.g. "Bless"). Only one at a time.

## Combat and actions

- **Combat** (`Combat`): Present in play state while the character is in an encounter. Tracks the **round**, the turn slots used and the feet moved this turn. Ended by a rest or explicitly.
- **Round** (`Combat.round`): Starts at 1. Starting a turn moves to the next round and resets turn slots and movement.
- **Turn slot** (`TurnSlot`): Action, bonus action or reaction, each usable once per turn.
- **Action cost** (`ActionCost`): What using a feature or item costs: an action, bonus action, reaction or nothing (`FREE`). Outside combat the cost is not enforced. In combat a used slot blocks the use (`SlotAlreadyUsed`, `SlotSpent`).
- **Movement** (`Character.withMovement`, `Combat.feetMoved`): Feet moved this turn. Can't go above the character's speed.

## Weapons and attacks

- **Weapon** (`Weapon`): A carried weapon with damage dice, a damage type, an attack ability, a magic bonus (0 to 3) and whether the character is proficient with it.
- **Equipped weapon** (`Character.equippedWeaponId`): At most one carried weapon is equipped. Removing it unequips it.
- **Weapon ability** (`WeaponAbility`): The ability the weapon attacks with: Strength or Dexterity.
- **Damage type** (`DamageType`): One of the 13 5e damage types.
- **Attack** (`Attack`, `Character.attackWith`): A weapon's worked-out bonuses. **Attack bonus** = ability modifier + proficiency bonus (if proficient) + magic bonus. **Damage bonus** = ability modifier + magic bonus.
- **Die** (`Die`): d4, d6, d8, d10, d12 or d20.
- **Dice** (`Dice`): A count (1 to 10) of one kind of die, e.g. `2d6`. Its **average** is `count × (sides + 1) / 2`, rounded down.

## Features

- **Feature** (`Feature`): A class feature, feat or similar ability with limited uses, e.g. Second Wind or Rage. It has an action cost, a uses formula and a recharge.
- **Uses formula** (`UsesFormula`): How a feature's **max uses** are worked out: a fixed number (1 to 20), the character's level, or an ability modifier (at least 1).
- **Recharge** (`Recharge`): When spent uses come back: on a short rest (which a long rest also covers) or only on a long rest.
- **Spent uses / remaining uses** (`PlayState.spentUses`, `Character.remainingUses`): Play state counts uses spent per feature. Remaining = max uses − spent.
- **Restore use** (`Character.restoreUse`): Gives back one spent use by hand, e.g. to correct a mistake.

## Items

- **Item** (`Item`): Something the character carries in quantity, e.g. a Potion of Healing or rations. It may have an action cost (which makes it **usable**) and **healing**.
- **Item count** (`PlayState.itemCounts`): How many the character holds, 0 to 999. Kept in play state, so using or adjusting it isn't a build change.
- **Healing** (`Healing`): Dice (d4 to d12) plus a flat bonus (0 to 20) an item heals when used, e.g. `2d4 + 2`. Without a roll the average is used.
- **Using an item** (`Character.useItem`): Takes one from the count, pays the action cost and applies any healing.

## Spellcasting

- **Caster type** (`CasterType`): How a class gets spell slots: **full** (bard, cleric, druid, sorcerer, wizard), **half** (paladin, ranger), **pact** (warlock) or none.
- **Spellcasting ability** (`CharacterClass.spellcastingAbility`): The ability a class casts with, e.g. Wisdom for clerics.
- **Spellcasting** (`Spellcasting`, `Character.spellcasting`): The character's casting numbers. **Spell save DC** = 8 + proficiency bonus + spellcasting modifier. **Spell attack bonus** = proficiency bonus + spellcasting modifier. `null` for classes that don't cast.
- **Spell level** (`SpellLevel`): 1 to 9. Cantrips (level 0) aren't tracked.
- **Spell slot** (`SlotLevel`, `PlayState.spentSlots`): Max slots per spell level come from `SpellSlotTables` by caster type and level. Play state counts slots spent per level.
- **Pact magic** (`CasterType.PACT`): The warlock's slots: all at one level (`(level + 1) / 2`, at most 5) and recovered on a short rest as well as a long rest.

## Rests

- **Short rest** (`Character.shortRest`): Spends hit dice: each roll heals `roll + Constitution modifier` (at least 0). Rolls must be in the hit die's range and can't use more dice than remain. Recovers short-rest features and pact slots, and ends combat.
- **Long rest** (`Character.longRest`): Heals fully, clears temporary hit points, recovers half the character's level in hit dice (at least 1), recovers all feature uses and spell slots, lowers exhaustion by one, ends combat and starts a new session.
- **Rest summary** (`RestSummary`): What a rest changed: hit points before and after, healing per hit die, hit dice spent and recovered, features and slots recovered, exhaustion before and after, and whether combat ended.

## Play log and undo

- **Play event** (`PlayEvent`): Something that happened in play (damage, a condition added, a feature used, a rest, a turn started, …).
- **Log entry** (`LogEntry`): A play event with when it happened, the combat round (if any), the session, the build version and a **snapshot**.
- **Snapshot** (`LogEntry.snapshot`): The play state from *before* the event, so the event can be undone.
- **Sealing** (`LogEntry.isSealedBy`, `sealsEntryAt`): Once a later entry is logged in a newer session or build version, earlier entries are sealed: stores drop their snapshots and they can no longer be undone.
- **Undo** (`Character.undo`, `undoable`): Puts back the snapshot of the last log entry. Only allowed while that entry is in the character's current session and build version.

## Validation

- **Validated** (`Validated`): The result of a validating factory: `Valid(value)` or `Invalid(errors)`. Collects every error, not only the first.
- **Draft** (`WeaponDraft`, `FeatureDraft`, `ItemDraft`): Raw, unvalidated input for a weapon, feature or item. `validate(id)` turns it into the entity. The id comes from the caller because the domain never generates ids.
- **Domain errors** (`CharacterError`, `WeaponError`, `FeatureError`, `ItemError`, `NameError`, `DiceError`, `RestError`, …): Sealed types describing why input is invalid, with enough data (allowed range, maximum length) for a presenter to word the message.
- **Outcome types** (`FeatureUse`, `ItemUse`, `SlotSpend`, `Movement`, `Equip`, `Undo`, …): Sealed results of play operations that can be refused, e.g. `NoneLeft`, `NotFound`, `NotInCombat`. The domain returns these instead of throwing.
