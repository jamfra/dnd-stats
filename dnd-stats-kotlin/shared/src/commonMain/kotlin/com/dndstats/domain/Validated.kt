package com.dndstats.domain

sealed interface Validated<out T, out E> {
    data class Valid<out T>(val value: T) : Validated<T, Nothing>

    data class Invalid<out E>(val errors: List<E>) : Validated<Nothing, E>
}

fun <T, E, F> Validated<T, E>.mapErrors(transform: (E) -> F): Validated<T, F> = when (this) {
    is Validated.Valid -> this
    is Validated.Invalid -> Validated.Invalid(errors.map(transform))
}

fun <T, E> validate(rules: Validation<E>.() -> Validation.Build<T>): Validated<T, E> {
    val validation = Validation<E>()
    val build = validation.rules()
    return validation.result(build)
}

class Validation<E> internal constructor() {
    private val errors = mutableListOf<E>()

    class Field<out T> internal constructor(private val present: Boolean, private val value: T?) {
        @Suppress("UNCHECKED_CAST")
        operator fun invoke(): T {
            check(present) { "Field read before validation succeeded" }
            return value as T
        }
    }

    class Build<out T> internal constructor(internal val build: () -> T)

    fun <T> field(validated: Validated<T, E>): Field<T> = when (validated) {
        is Validated.Valid -> Field(true, validated.value)
        is Validated.Invalid -> {
            errors += validated.errors
            Field(false, null)
        }
    }

    fun <T : Any> required(value: T?, error: E): Field<T> {
        if (value == null) errors += error
        return Field(value != null, value)
    }

    fun check(condition: Boolean, error: () -> E) {
        if (!condition) errors += error()
    }

    fun check(errors: List<E>) {
        this.errors += errors
    }

    fun <T> build(build: () -> T): Build<T> = Build(build)

    internal fun <T> result(build: Build<T>): Validated<T, E> =
        if (errors.isEmpty()) Validated.Valid(build.build()) else Validated.Invalid(errors.toList())
}
