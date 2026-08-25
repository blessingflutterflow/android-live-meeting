package church.wdf.nosipho.data.network.dto

import kotlinx.serialization.Serializable

/**
 * churchCode is optional server-side now: with a single organisation, no code
 * is needed to join (api/src/routes/auth.ts). Omitted here (null, not sent —
 * networkJson has explicitNulls = false) to match web/src/pages/Landing.tsx,
 * which dropped the field entirely.
 */
@Serializable
data class RegisterRequest(
    val name: String,
    val phone: String,
    val password: String,
    val churchCode: String? = null,
)

@Serializable
data class LoginRequest(val phone: String, val password: String)

@Serializable
data class RefreshRequest(val refresh: String)

@Serializable
data class UserDto(val id: String, val name: String, val phone: String, val role: String)

@Serializable
data class AuthResponse(val access: String, val refresh: String, val user: UserDto)

@Serializable
data class MeDto(
    val id: String,
    val name: String,
    val phone: String,
    val email: String? = null,
    val role: String,
    val canCreateMeetings: Boolean,
)

/** Matches the API's {error, message?} error body — see api/src/routes/auth.ts. */
@Serializable
data class ApiErrorBody(val error: String? = null, val message: String? = null)
