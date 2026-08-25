package church.wdf.nosipho.data.network

import church.wdf.nosipho.data.network.dto.AuthResponse
import church.wdf.nosipho.data.network.dto.LoginRequest
import church.wdf.nosipho.data.network.dto.OkResponse
import church.wdf.nosipho.data.network.dto.RefreshRequest
import church.wdf.nosipho.data.network.dto.RegisterRequest
import retrofit2.http.Body
import retrofit2.http.POST

/**
 * The auth endpoints (register, login, refresh, logout), called over a client
 * with no Authorization interceptor and no refresh-on-401 Authenticator
 * attached — refresh must not try to refresh itself.
 */
interface AuthApiService {
    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): AuthResponse

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): AuthResponse

    @POST("auth/refresh")
    suspend fun refresh(@Body body: RefreshRequest): AuthResponse

    @POST("auth/logout")
    suspend fun logout(@Body body: RefreshRequest): OkResponse
}
