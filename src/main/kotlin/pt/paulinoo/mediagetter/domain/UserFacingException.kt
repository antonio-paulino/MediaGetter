package pt.paulinoo.mediagetter.domain

import kotlinx.coroutines.CancellationException

/** A failure whose [message] is written for the user. Anything else is a bug or a surprise. */
class UserFacingException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** What to tell the user about this failure, without leaking technical details. */
val Throwable.userMessage: String
    get() = (this as? UserFacingException)?.message ?: "Ocorreu um erro inesperado."

/** Like [runCatching], but lets coroutine cancellation through. */
inline fun <T> attempt(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Result.failure(e)
}
