package com.galib.dghsattendance.ui.viewmodel

import com.galib.dghsattendance.data.ApiResult
import com.galib.dghsattendance.data.isLoginRedirect
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface ReportState<out T> {
    data object Loading : ReportState<Nothing>
    data class Loaded<T>(val report: T) : ReportState<T>
    data class Failed(val message: String) : ReportState<Nothing>
    /** The server sent the user back to sign-in. The screen should go to the login page. */
    data object SessionExpired : ReportState<Nothing>
}

private const val UNEXPECTED_RESPONSE = "Unexpected response from the server. Please try again."

/**
 * Fetches a report and parses it off the main thread. Every outcome is a [ReportState], so the
 * caller never has to catch network or parse errors itself.
 */
suspend fun <T> loadReport(
    fetch: suspend () -> ApiResult,
    parse: (String) -> T
): ReportState<T> = when (val result = fetch()) {
    is ApiResult.Success -> try {
        ReportState.Loaded(withContext(Dispatchers.Default) { parse(result.data) })
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        ReportState.Failed(e.message ?: "The report could not be read.")
    }

    is ApiResult.Error -> if (result.isLoginRedirect()) ReportState.SessionExpired
    else ReportState.Failed(result.exception.message ?: "Something went wrong")

    is ApiResult.Redirect -> if (result.isLoginRedirect()) ReportState.SessionExpired
    else ReportState.Failed(UNEXPECTED_RESPONSE)
}
