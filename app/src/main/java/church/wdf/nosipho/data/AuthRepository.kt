package church.wdf.nosipho.data

import church.wdf.nosipho.data.network.ApiException
import church.wdf.nosipho.data.network.NetworkModule
import church.wdf.nosipho.data.network.apiCall
import church.wdf.nosipho.data.network.dto.LoginRequest
import church.wdf.nosipho.data.network.dto.MeDto
import church.wdf.nosipho.data.network.dto.RefreshRequest
import church.wdf.nosipho.data.network.dto.RegisterRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AuthState {
    data object Loading : AuthState
    data class SignedIn(val user: MeDto) : AuthState
    data object SignedOut : AuthState
}

/**
 * Owns the signed-in/out truth for the whole app — mirrors web/src/auth.tsx's
 * useAuth: a silent bootstrap on launch (has a refresh token? try /me), and a
 * live reaction to [TokenStore.signOutSignal] so a refresh failure anywhere
 * (e.g. mid-meeting, from [church.wdf.nosipho.data.network.TokenAuthenticator])
 * drops the whole app back to the auth screen, not just the request that failed.
 */
class AuthRepository(
    private val tokenStore: TokenStore,
    private val network: NetworkModule,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow<AuthState>(AuthState.Loading)
    val state: StateFlow<AuthState> = _state.asStateFlow()

    init {
        scope.launch {
            tokenStore.signOutSignal.collect { _state.value = AuthState.SignedOut }
        }
        scope.launch { bootstrap() }
    }

    private suspend fun bootstrap() {
        if (tokenStore.refreshToken() == null) {
            _state.value = AuthState.SignedOut
            return
        }
        runCatching { apiCall { network.apiService.me() } }
            .onSuccess { _state.value = AuthState.SignedIn(it) }
            .onFailure {
                tokenStore.clear()
                _state.value = AuthState.SignedOut
            }
    }

    suspend fun register(name: String, phone: String, password: String) {
        val auth = apiCall {
            network.authApiService.register(RegisterRequest(name, phone, password))
        }
        tokenStore.save(auth.access, auth.refresh)
        refreshCurrentUser()
    }

    suspend fun login(phone: String, password: String) {
        val auth = apiCall { network.authApiService.login(LoginRequest(phone, password)) }
        tokenStore.save(auth.access, auth.refresh)
        refreshCurrentUser()
    }

    suspend fun logout() {
        val refresh = tokenStore.refreshToken()
        if (refresh != null) {
            runCatching { apiCall { network.authApiService.logout(RefreshRequest(refresh)) } }
        }
        tokenStore.clear()
        _state.value = AuthState.SignedOut
    }

    private suspend fun refreshCurrentUser() {
        val me = apiCall { network.apiService.me() }
        _state.value = AuthState.SignedIn(me)
    }
}

/** The API's error codes → member-facing copy, ported 1:1 from Landing.tsx's explain(). */
fun explainAuthError(t: Throwable): Pair<String, String?> {
    val e = t as? ApiException
        ?: return "We could not reach the server. Check your connection and try again." to null
    return when (e.errorCode) {
        // No group-code field exists anymore (single organisation, no code needed
        // to join — api/src/routes/auth.ts). These two only fire in the edge case
        // the server ever becomes multi-tenant again without an app update.
        "invalid_code", "code_required" -> e.message.orEmpty().ifBlank { "Please ask your group admin for help signing up." } to null
        "already_registered" -> "You already have an account with that number. Try signing in instead." to "phone"
        "invalid_phone" -> "That does not look like a phone number. Try 082 123 4567 or +27 82 123 4567." to "phone"
        "invalid_credentials" -> "That phone number or password is not right." to "password"
        "account_blocked" -> "This account has been blocked. Speak to a WDF admin." to null
        else -> e.message.orEmpty().ifBlank { "Something went wrong. Please try again." } to null
    }
}
