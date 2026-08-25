package church.wdf.nosipho.data.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class MeetingDto(
    val id: String,
    val title: String,
    val description: String? = null,
    val startsAt: String,
    val durationMins: Int,
    val status: String, // scheduled | live | ended | cancelled
    val canJoin: Boolean,
    val secondsUntilStart: Int,
    val participantCount: Int? = null,
)

@Serializable
data class MeetingsResponse(val timezone: String, val meetings: List<MeetingDto>)

@Serializable
data class MeetingRef(val id: String, val title: String)

@Serializable
data class JoinResponse(
    val livekitUrl: String,
    val token: String,
    val roomName: String,
    val role: String,
    val canPublish: Boolean,
    val audienceVisible: Boolean,
    val meeting: MeetingRef,
)

/**
 * A meeting with a waiting room returns this shape instead of [JoinResponse]
 * until a host admits the member (api/src/routes/meetings.ts). The two are
 * told apart by the raw JSON's "waiting" key — see
 * [church.wdf.nosipho.data.MeetingsRepository.join].
 */
@Serializable
data class WaitingResponse(val waiting: Boolean = true, val meeting: MeetingRef)

/** Result of attempting to join a meeting: either straight in, or knocking. */
sealed interface JoinOutcome {
    data class Joined(val response: JoinResponse) : JoinOutcome
    data class Waiting(val meeting: MeetingRef) : JoinOutcome
}

@Serializable
data class AttendeeDto(val name: String, val role: String, val hand_raised: Boolean)

@Serializable
data class AttendeesResponse(
    val total: Int,
    val limit: Int,
    val offset: Int,
    val attendees: List<AttendeeDto>,
)

@Serializable
data class HandRequest(val raised: Boolean)

@Serializable
data class HandResponse(val ok: Boolean, val raised: Boolean)

@Serializable
data class OkResponse(val ok: Boolean = true)

// --- Admin moderation (GET /admin/meetings/:id/participants) -----------------
@Serializable
data class AdminParticipant(
    val identity: String,
    val name: String,
    val role: String,
    val canPublish: Boolean,
    val connected: Boolean,
    val handRaised: Boolean,
)

@Serializable
data class AdminParticipantsResponse(
    val stageCap: Int,
    val onStage: Int,
    val total: Int,
    val handsRaised: Int,
    val participants: List<AdminParticipant>,
)

// --- Admin: schedule a meeting (POST /admin/meetings) -------------------------
@Serializable
data class CreateMeetingRequest(
    val title: String,
    val description: String? = null,
    val startsAt: String, // ISO-8601 UTC, e.g. Instant.toString()
    val durationMins: Int,
    val autoOpen: Boolean,
    val audienceVisible: Boolean,
    val requireAdmission: Boolean = false,
)

// --- Waiting room (admissions) ------------------------------------------------
@Serializable
data class WaitingParticipant(val userId: String, val name: String, val requestedAt: String)

@Serializable
data class WaitingListResponse(val waiting: List<WaitingParticipant>)

@Serializable
data class AdmitAllResponse(val ok: Boolean = true, val admitted: Int = 0)

/**
 * The create endpoint's `returning *` is the raw DB row (snake_case columns),
 * not the camelCase shape /meetings serialises — so this only reads the two
 * columns whose names happen to match either way. The caller reloads the real
 * list via GET /meetings afterward rather than trusting this response's shape,
 * same as web/src/pages/Admin.tsx's create() does.
 */
@Serializable
data class CreateMeetingResponse(val id: String? = null, val title: String? = null)
