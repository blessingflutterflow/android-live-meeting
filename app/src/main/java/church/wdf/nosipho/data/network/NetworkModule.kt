package church.wdf.nosipho.data.network

import church.wdf.nosipho.BuildConfig
import church.wdf.nosipho.data.TokenStore
import church.wdf.nosipho.data.network.dto.ApiErrorBody
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

private const val BASE_URL = "https://join.wdf.church/api/"

val networkJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
}

/** Wires the two Retrofit clients described in TokenAuthenticator's kdoc: one plain, one authenticated. */
class NetworkModule(tokenStore: TokenStore) {
    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
    }

    private fun baseClientBuilder() = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .addInterceptor(loggingInterceptor)

    private val converterFactory = networkJson.asConverterFactory("application/json".toMediaType())

    // No auth header, no refresh-on-401 authenticator — used only for register/login/refresh/logout.
    private val authClient = baseClientBuilder().build()

    val authApiService: AuthApiService = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(authClient)
        .addConverterFactory(converterFactory)
        .build()
        .create(AuthApiService::class.java)

    private val mainClient = baseClientBuilder()
        .addInterceptor(AuthInterceptor(tokenStore))
        .authenticator(TokenAuthenticator(tokenStore, authApiService))
        .build()

    val apiService: ApiService = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(mainClient)
        .addConverterFactory(converterFactory)
        .build()
        .create(ApiService::class.java)
}

/**
 * Maps transport/HTTP failures onto [ApiException] / [NetworkUnavailableException] the way
 * web/src/api.ts's `request()` does — callers match on `.errorCode` for user-facing copy.
 */
suspend fun <T> apiCall(block: suspend () -> T): T {
    return try {
        block()
    } catch (e: HttpException) {
        val bodyText = e.response()?.errorBody()?.string()
        val parsed = bodyText?.takeIf { it.isNotBlank() }
            ?.let { runCatching { networkJson.decodeFromString<ApiErrorBody>(it) }.getOrNull() }
        throw ApiException(
            status = e.code(),
            errorCode = parsed?.error ?: "error",
            message = parsed?.message ?: "Request failed (${e.code()})",
        )
    } catch (e: IOException) {
        throw NetworkUnavailableException("We could not reach the server. Check your connection and try again.")
    }
}
