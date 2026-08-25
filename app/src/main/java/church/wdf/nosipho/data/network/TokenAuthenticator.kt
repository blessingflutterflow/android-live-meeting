package church.wdf.nosipho.data.network

import church.wdf.nosipho.data.TokenStore
import church.wdf.nosipho.data.network.dto.RefreshRequest
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

/**
 * Refresh-and-retry-once, serialized behind a mutex.
 *
 * Mirrors web/src/api.ts's `refreshInFlight` promise: the backend rotates the
 * refresh token on every use, so if three requests 401 at once and each fires
 * its own refresh, only the first succeeds and the other two invalidate each
 * other's tokens — logging the member out mid-meeting. The mutex collapses
 * concurrent refreshes into one; everyone else just waits and reuses the result.
 */
class TokenAuthenticator(
    private val tokenStore: TokenStore,
    private val authApiService: AuthApiService,
) : Authenticator {
    private val mutex = Mutex()

    override fun authenticate(route: Route?, response: Response): Request? {
        if (responseCount(response) >= 2) return null // already retried once for this call — give up

        val failedToken = response.request.header("Authorization")?.removePrefix("Bearer ")

        val newAccess = runBlocking {
            mutex.withLock {
                val current = tokenStore.accessToken()
                if (current != null && current != failedToken) {
                    // Another caller already refreshed while we waited for the lock.
                    return@withLock current
                }

                val refreshToken = tokenStore.refreshToken() ?: run {
                    tokenStore.signalSignedOut()
                    return@withLock null
                }

                try {
                    val result = authApiService.refresh(RefreshRequest(refreshToken))
                    tokenStore.save(result.access, result.refresh)
                    result.access
                } catch (e: Exception) {
                    tokenStore.signalSignedOut()
                    null
                }
            }
        } ?: return null

        return response.request.newBuilder()
            .header("Authorization", "Bearer $newAccess")
            .build()
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }
}
