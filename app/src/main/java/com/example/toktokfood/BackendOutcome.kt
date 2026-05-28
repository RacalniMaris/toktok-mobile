package com.example.toktokfood

/**
 * Generic outcome wrapper used by all "backend" repositories in this app.
 *
 * These objects act as HTTP-shaped responses (Ok = 2xx, Err carries an [ErrorCode]
 * that mirrors common HTTP statuses: BAD_REQUEST = 400, FORBIDDEN = 403,
 * NOT_FOUND = 404, CONFLICT = 409). UI layers can branch on the code to render
 * the right message and to enforce the documented workflow contract.
 */
sealed class Outcome<out T> {
    data class Ok<T>(val value: T) : Outcome<T>()
    data class Err(val code: ErrorCode, val message: String) : Outcome<Nothing>()
}

enum class ErrorCode {
    BAD_REQUEST,
    FORBIDDEN,
    NOT_FOUND,
    CONFLICT,
}

inline fun <T, R> Outcome<T>.map(transform: (T) -> R): Outcome<R> = when (this) {
    is Outcome.Ok -> Outcome.Ok(transform(value))
    is Outcome.Err -> this
}

fun <T> ok(value: T): Outcome<T> = Outcome.Ok(value)
fun err(code: ErrorCode, message: String): Outcome<Nothing> = Outcome.Err(code, message)
