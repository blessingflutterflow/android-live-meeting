package church.wdf.nosipho.data

import church.wdf.nosipho.data.network.NetworkModule
import church.wdf.nosipho.data.network.apiCall
import church.wdf.nosipho.data.network.dto.AdminParticipantsResponse
import church.wdf.nosipho.data.network.dto.AdmitAllResponse
import church.wdf.nosipho.data.network.dto.AttendeesResponse
import church.wdf.nosipho.data.network.dto.CreateMeetingRequest
import church.wdf.nosipho.data.network.dto.HandRequest
import church.wdf.nosipho.data.network.dto.JoinOutcome
import church.wdf.nosipho.data.network.dto.JoinResponse
import church.wdf.nosipho.data.network.dto.MeetingsResponse
import church.wdf.nosipho.data.network.dto.WaitingListResponse
import church.wdf.nosipho.data.network.dto.WaitingResponse
import church.wdf.nosipho.data.network.networkJson
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class MeetingsRepository(private val network: NetworkModule) {
    suspend fun meetings(): MeetingsResponse = apiCall { network.apiService.meetings() }

    /**
     * A gated meeting answers {waiting: true, meeting} instead of a token
     * (api/src/routes/meetings.ts) — the two shapes share no required field
     * other than "meeting", so the raw body is sniffed for "waiting" first
     * rather than fixing the Retrofit return type to one DTO.
     */
    suspend fun join(meetingId: String): JoinOutcome {
        val text = apiCall { network.apiService.join(meetingId) }.use { it.string() }
        val root = networkJson.parseToJsonElement(text).jsonObject
        val waiting = root["waiting"]?.jsonPrimitive?.booleanOrNull ?: false
        return if (waiting) {
            JoinOutcome.Waiting(networkJson.decodeFromString<WaitingResponse>(text).meeting)
        } else {
            JoinOutcome.Joined(networkJson.decodeFromString<JoinResponse>(text))
        }
    }

    suspend fun leave(meetingId: String) = apiCall { network.apiService.leave(meetingId) }

    suspend fun raiseHand(meetingId: String, raised: Boolean) =
        apiCall { network.apiService.raiseHand(meetingId, HandRequest(raised)) }

    suspend fun attendees(meetingId: String, offset: Int = 0, limit: Int = 100): AttendeesResponse =
        apiCall { network.apiService.attendees(meetingId, limit, offset) }

    // --- Admin: schedule a meeting ---------------------------------------------
    suspend fun createMeeting(request: CreateMeetingRequest) =
        apiCall { network.apiService.adminCreateMeeting(request) }

    // --- Admin: open/close a meeting ------------------------------------------
    suspend fun startMeeting(meetingId: String) =
        apiCall { network.apiService.adminStart(meetingId) }

    suspend fun endMeeting(meetingId: String) =
        apiCall { network.apiService.adminEnd(meetingId) }

    // --- Admin moderation ------------------------------------------------------
    suspend fun adminParticipants(meetingId: String): AdminParticipantsResponse =
        apiCall { network.apiService.adminParticipants(meetingId) }

    suspend fun promote(meetingId: String, identity: String) =
        apiCall { network.apiService.adminPromote(meetingId, identity) }

    suspend fun demote(meetingId: String, identity: String) =
        apiCall { network.apiService.adminDemote(meetingId, identity) }

    suspend fun mute(meetingId: String, identity: String) =
        apiCall { network.apiService.adminMute(meetingId, identity) }

    suspend fun removeParticipant(meetingId: String, identity: String) =
        apiCall { network.apiService.adminRemove(meetingId, identity) }

    // --- Waiting room (admissions) ----------------------------------------------
    suspend fun waitingList(meetingId: String): WaitingListResponse =
        apiCall { network.apiService.adminWaiting(meetingId) }

    suspend fun admit(meetingId: String, userId: String) =
        apiCall { network.apiService.adminAdmit(meetingId, userId) }

    suspend fun deny(meetingId: String, userId: String) =
        apiCall { network.apiService.adminDeny(meetingId, userId) }

    suspend fun admitAll(meetingId: String): AdmitAllResponse =
        apiCall { network.apiService.adminAdmitAll(meetingId) }
}
