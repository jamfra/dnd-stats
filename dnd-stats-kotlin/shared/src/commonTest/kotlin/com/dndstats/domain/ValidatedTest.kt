package com.dndstats.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class ValidatedTest {

    private fun pair(left: Validated<Int, String>, right: Int?, positive: Int) = validate {
        val validLeft = field(left)
        val validRight = required(right, "right missing")
        check(positive > 0) { "not positive" }
        build { Triple(validLeft(), validRight(), positive) }
    }

    @Test
    fun `builds the value when every rule passes`() {
        assertEquals(Validated.Valid(Triple(1, 2, 3)), pair(Validated.Valid(1), 2, 3))
    }

    @Test
    fun `collects every error in rule order and never builds`() {
        assertEquals(
            Validated.Invalid(listOf("left bad", "also bad", "right missing", "not positive")),
            pair(Validated.Invalid(listOf("left bad", "also bad")), null, 0),
        )
    }
}
