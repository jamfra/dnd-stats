package com.dndstats.usecases

import com.dndstats.domain.ActionCost
import com.dndstats.domain.CharacterClass
import com.dndstats.domain.DamageType
import com.dndstats.domain.Recharge
import com.dndstats.domain.ScoreName
import com.dndstats.domain.UsesFormula
import com.dndstats.domain.WeaponAbility
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class OptionsTest {

    @Test
    fun `every option matches a domain value one to one`() {
        assertEquals(ActionCost.entries.map { it.name }, ActionCostOption.entries.map { it.name })
        assertEquals(Recharge.entries.map { it.name }, RechargeOption.entries.map { it.name })
        assertEquals(ScoreName.entries.map { it.name }, AbilityOption.entries.map { it.name })
        assertEquals(DamageType.entries.map { it.name }, DamageTypeOption.entries.map { it.name })
        assertEquals(WeaponAbility.entries.map { it.name }, WeaponAbilityOption.entries.map { it.name })
        assertEquals(CharacterClass.entries.map { it.name }, ClassOption.entries.map { it.name })
    }

    @Test
    fun `options round trip through the domain`() {
        ActionCostOption.entries.forEach { assertEquals(it, it.toDomain().toOption()) }
        UsesOption.entries.forEach { assertEquals(it, it.toFormula(1, ScoreName.WISDOM)?.toOption()) }
        RechargeOption.entries.forEach { assertEquals(it, it.toDomain().toOption()) }
        AbilityOption.entries.forEach { assertEquals(it, it.toDomain().toOption()) }
        DamageTypeOption.entries.forEach { assertEquals(it, it.toDomain().toOption()) }
        WeaponAbilityOption.entries.forEach { assertEquals(it, it.toDomain().toOption()) }
        ClassOption.entries.forEach { assertEquals(it, it.toDomain().toOption()) }
    }

    @Test
    fun `fixed uses only matter for the fixed formula`() {
        assertEquals(UsesFormula.CharacterLevel, UsesOption.CHARACTER_LEVEL.toFormula(0, ScoreName.WISDOM))
        assertEquals(UsesFormula.AbilityModifier(ScoreName.WISDOM), UsesOption.ABILITY_MODIFIER.toFormula(0, ScoreName.WISDOM))
        assertNull(UsesOption.FIXED.toFormula(0, ScoreName.WISDOM))
    }
}
