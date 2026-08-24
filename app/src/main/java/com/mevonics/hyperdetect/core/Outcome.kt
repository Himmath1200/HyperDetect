package com.mevonics.hyperdetect.core

/**
 * Explicit success/failure envelope for repository calls.
 *
 * Deliberately not `kotlin.Result`: we want a user-facing [message] that the UI
 * can render directly, without every screen having to translate exceptions.
 */
sealed interface Outcome<out T> {
    data class Success<T>(val value: T) : Outcome<T>
    data class Failure(val message: String, val cause: Throwable? = null) : Outcome<Nothing>

    val successOrNull: T? get() = (this as? Success)?.value
    val isSuccess: Boolean get() = this is Success
}

inline fun <T, R> Outcome<T>.map(transform: (T) -> R): Outcome<R> = when (this) {
    is Outcome.Success -> Outcome.Success(transform(value))
    is Outcome.Failure -> this
}

/** Runs [block], converting any throwable into a [Outcome.Failure] with a readable message. */
inline fun <T> outcomeOf(fallbackMessage: String, block: () -> T): Outcome<T> = try {
    Outcome.Success(block())
} catch (t: Throwable) {
    Outcome.Failure(t.message?.takeIf { it.isNotBlank() } ?: fallbackMessage, t)
}
