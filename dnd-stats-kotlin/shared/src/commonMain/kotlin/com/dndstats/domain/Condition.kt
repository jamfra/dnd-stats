package com.dndstats.domain

enum class Condition(val displayName: String) {
    BLINDED("Blinded"),
    CHARMED("Charmed"),
    DEAFENED("Deafened"),
    FRIGHTENED("Frightened"),
    GRAPPLED("Grappled"),
    INCAPACITATED("Incapacitated"),
    INVISIBLE("Invisible"),
    PARALYZED("Paralyzed"),
    PETRIFIED("Petrified"),
    POISONED("Poisoned"),
    PRONE("Prone"),
    RESTRAINED("Restrained"),
    STUNNED("Stunned"),
    UNCONSCIOUS("Unconscious");

    companion object {
        fun parse(value: String): Condition? =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) || it.displayName.equals(value, ignoreCase = true) }
    }
}
