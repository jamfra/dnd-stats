package com.dndstats.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class NameTest {

    @Test
    fun `a name is trimmed`() {
        assertEquals(Validated.Valid(Name("Aria")), Name.of("  Aria "))
    }

    @Test
    fun `a name is required`() {
        assertEquals(Validated.Invalid(listOf(NameError.Required)), Name.of("   "))
    }

    @Test
    fun `a name is at most 50 characters`() {
        assertEquals(Validated.Valid(Name("x".repeat(50))), Name.of("x".repeat(50)))
        assertEquals(Validated.Invalid(listOf(NameError.TooLong(50))), Name.of("x".repeat(51)))
    }

    @Test
    fun `cannot be constructed blank, untrimmed or too long`() {
        assertFailsWith<IllegalArgumentException> { Name("") }
        assertFailsWith<IllegalArgumentException> { Name(" Aria") }
        assertFailsWith<IllegalArgumentException> { Name("x".repeat(51)) }
    }
}
