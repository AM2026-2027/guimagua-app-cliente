package pt.guimagua.cliente.data.repository

import kotlin.coroutines.cancellation.CancellationException

/** Como `runCatching`, mas deixa passar o cancelamento das coroutines. */
internal suspend fun <T> safeCall(block: suspend () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
