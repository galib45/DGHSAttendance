package com.galib.dghsattendance.data

import android.content.Context
import android.util.Log
import com.franmontiel.persistentcookiejar.PersistentCookieJar
import com.franmontiel.persistentcookiejar.cache.SetCookieCache
import com.franmontiel.persistentcookiejar.persistence.SharedPrefsCookiePersistor
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

sealed class ApiResult {
    data class Success(val data: String) : ApiResult()

    /** Absolute URL the server redirected to. */
    data class Redirect(val location: String) : ApiResult()
    data class Error(val exception: ApiException) : ApiResult()
}

/**
 * True when the server sent us back to the login page (not logged in, or session expired).
 * Compares the path only, because the server may name either its IP or its domain in Location.
 */
fun ApiResult.isLoginRedirect(): Boolean {
    if (this !is ApiResult.Redirect) return false
    val url = location.toHttpUrlOrNull() ?: return false
    return url.encodedPath.trimEnd('/') == AttendanceApi.LOGIN_PATH
}

sealed class ApiException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class NoInternet : ApiException("No internet connection. Please check your network.")
    class ServerError : ApiException("Server is temporarily unavailable. Please try again later.")
    class Timeout : ApiException("Request timed out. Please check your connection and try again.")

    data class HttpError(val code: Int) : ApiException("Request failed with code $code")
    data class ParseError(val originalError: String) : ApiException("Failed to parse server response")
    data class UnknownError(val originalError: String) : ApiException("An unexpected error occurred: $originalError")
}

/**
 * Client for the DGHS attendance web application.
 *
 * All calls are `suspend` functions: results are delivered on the caller's dispatcher (the main
 * thread for UI code), and cancelling the caller cancels the HTTP call.
 */
object AttendanceApi {
    private const val TAG = "AttendanceApi"
    private const val TIMEOUT_SECONDS = 60L
    private const val USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:109.0) Gecko/20100101 Firefox/121.0"

    // The server that serves the current app is the IP address over plain HTTP.
    // The domain's HTTPS endpoint does not serve it. Cleartext is allowed only for this IP
    // (see res/xml/network_security_config.xml).
    const val HOST = "103.247.238.92"
    private const val ORIGIN = "http://$HOST"
    const val BASE_URL = "$ORIGIN/biometric"

    internal const val LOGIN_PATH = "/biometric/login"

    /** Where the server sends unauthenticated requests and where failed logins end up. */
    const val LOGIN_URL = "$BASE_URL/login"

    lateinit var cookieJar: PersistentCookieJar
        private set
    private lateinit var client: OkHttpClient

    fun init(context: Context) {
        cookieJar = PersistentCookieJar(
            SetCookieCache(), SharedPrefsCookiePersistor(context)
        )
        client = OkHttpClient.Builder()
            .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .followRedirects(false)
            .cookieJar(cookieJar)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", USER_AGENT)
                    .header("Origin", ORIGIN)
                    .build()
                chain.proceed(request)
            }
            .build()
    }

    suspend fun checkIfLoggedIn(): ApiResult =
        execute(Request.Builder().url("$BASE_URL/home").build())

    suspend fun login(email: String, password: String): ApiResult {
        val form = FormBody.Builder()
            .add("username", email)
            .add("password", password)
            // The web form's submit button is named "submit_my"; the server ignores the request without it.
            .add("submit_my", "Login")
            .build()
        return post("$BASE_URL/login", form)
    }

    fun logout() {
        cookieJar.clear()
    }

    suspend fun searchIndividual(
        hrisId: String,
        fromDate: String,
        toDate: String
    ): ApiResult {
        val form = FormBody.Builder()
            .add("from_date", fromDate)
            .add("to_date", toDate)
            .add("hris_id", hrisId)
            .add("year_report", toDate.split("/").last())
            .add("search", "Search")
            .build()
        return post("$BASE_URL/report/individual_attendance", form)
    }

    suspend fun searchFacility(facilityCode: String): ApiResult =
        execute(Request.Builder().url("$BASE_URL/report/daily_attendance/$facilityCode").build())

    private suspend fun post(url: String, form: FormBody): ApiResult =
        execute(
            Request.Builder()
                .url(url)
                .post(form)
                .header("Referer", url)
                .build()
        )

    private suspend fun execute(request: Request): ApiResult =
        suspendCancellableCoroutine { continuation ->
            val call = client.newCall(request)
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    Log.e(TAG, "Request failed", e)
                    val error = when (e) {
                        is UnknownHostException -> ApiException.NoInternet()
                        is SocketTimeoutException -> ApiException.Timeout()
                        else -> ApiException.UnknownError(e.message ?: "Unknown network error")
                    }
                    continuation.resume(ApiResult.Error(error))
                }

                override fun onResponse(call: Call, response: Response) {
                    val result = response.use { toApiResult(request, it) }
                    continuation.resume(result)
                }
            })
        }

    private fun toApiResult(request: Request, response: Response): ApiResult = try {
        when {
            response.isSuccessful -> {
                val body = response.body.string()
                if (body.isEmpty()) {
                    ApiResult.Error(ApiException.ParseError("Empty response from server"))
                } else {
                    ApiResult.Success(body)
                }
            }
            response.isRedirect -> {
                val raw = response.header("Location").orEmpty()
                // Resolve relative Location headers so comparisons against LOGIN_URL are reliable.
                val absolute = request.url.resolve(raw)?.toString() ?: raw
                ApiResult.Redirect(absolute)
            }
            response.code in 500..599 -> ApiResult.Error(ApiException.ServerError())
            else -> ApiResult.Error(ApiException.HttpError(response.code))
        }
    } catch (e: Exception) {
        Log.e(TAG, "Error processing response", e)
        ApiResult.Error(ApiException.ParseError(e.message ?: "Failed to read response"))
    }
}
