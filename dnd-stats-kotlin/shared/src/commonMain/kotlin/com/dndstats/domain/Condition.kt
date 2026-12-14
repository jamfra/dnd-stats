package com.dndstats.domain

enum class Condition {
    BLINDED,
    CHARMED,
    DEAFENED,
    FRIGHTENED,
    GRAPPLED,
    INCAPACITATED,
    INVISIBLE,
    PARALYZED,
    PETRIFIED,
    POISONED,
    PRONE,
    RESTRAINED,
    STUNNED,
    UNCONSCIOUS,
    ;

    companion object {
        fun parse(value: String): Condition? = entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
    }
}
