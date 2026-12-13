package com.dndstats.domain

sealed interface Validated<out T, out E> {
    data class Valid<out T>(val value: T) : Validated<T, Nothing>

    data class Invalid<out E>(val errors: List<E>) : Validated<Nothing, E>
}

fun <T, E, F> Validated<T, E>.mapErrors(transform: (E) -> F): Validated<T, F> = when (this) {
    is Validated.Valid -> this
    is Validated.Invalid -> Validated.Invalid(errors.map(transform))
}

fun <E> Validated<*, E>.errorsOrEmpty(): List<E> = (this as? Validated.Invalid)?.errors.orEmpty()

fun <T> Validated<T, *>.valueOrNull(): T? = (this as? Validated.Valid)?.value
