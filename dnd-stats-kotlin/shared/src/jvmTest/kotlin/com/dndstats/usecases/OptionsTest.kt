package com.dndstats.usecases

import com.dndstats.domain.ActionCost
import com.dndstats.domain.Recharge
import com.dndstats.domain.ScoreName
import com.dndstats.domain.UsesKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class OptionsTest {

    @Test
    fun `every option matches a domain value one to one`() {
        assertEquals(ActionCost.entries.map { it.name }, ActionCostOption.entries.map { it.name })
        assertEquals(UsesKind.entries.map { it.name }, UsesOption.entries.map { it.name })
        assertEquals(Recharge.entries.map { it.name }, RechargeOption.entries.map { it.name })
        assertEquals(ScoreName.entries.map { it.name }, AbilityOption.entries.map { it.name })
    }

    @Test
    fun `options round trip through the domain`() {
        ActionCostOption.entries.forEach { assertEquals(it, it.toDomain().toOption()) }
        UsesOption.entries.forEach { assertEquals(it, it.toDomain().toOption()) }
        RechargeOption.entries.forEach { assertEquals(it, it.toDomain().toOption()) }
        AbilityOption.entries.forEach { assertEquals(it, it.toDomain().toOption()) }
    }
}
