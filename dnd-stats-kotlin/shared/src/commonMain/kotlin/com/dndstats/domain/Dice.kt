package com.dndstats.domain

enum class Die(val sides: Int) {
    D4(4),
    D6(6),
    D8(8),
    D10(10),
    D12(12),
    D20(20),
    ;

    override fun toString(): String = "d$sides"

    companion object {
        fun of(sides: Int): Die? = entries.firstOrNull { it.sides == sides }
    }
}

sealed interface DiceError : WeaponError, ItemError {
    data class CountOutOfRange(val range: IntRange) : DiceError

    data class UnsupportedDie(val allowed: List<Die>) : DiceError
}

data class Dice(val count: Int, val die: Die) {
    init {
        require(count in COUNT_RANGE) { "Dice count must be in $COUNT_RANGE: $count" }
    }

    fun average(): Int = count * (die.sides + 1) / 2

    override fun toString(): String = "$count$die"

    companion object {
        val COUNT_RANGE = 1..10

        fun of(count: Int, sides: Int, allowed: List<Die> = Die.entries): Validated<Dice, DiceError> {
            val die = Die.of(sides)?.takeIf { it in allowed }
            val errors = buildList {
                if (count !in COUNT_RANGE) add(DiceError.CountOutOfRange(COUNT_RANGE))
                if (die == null) add(DiceError.UnsupportedDie(allowed))
            }
            return if (die == null || errors.isNotEmpty()) Validated.Invalid(errors) else Validated.Valid(Dice(count, die))
        }
    }
}
