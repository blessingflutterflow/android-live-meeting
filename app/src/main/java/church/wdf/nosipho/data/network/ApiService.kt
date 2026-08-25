package church.wdf.nosipho.data.network

import church.wdf.nosipho.data.network.dto.AdminParticipantsResponse
import church.wdf.nosipho.data.network.dto.AdmitAllResponse
import church.wdf.nosipho.data.network.dto.AttendeesResponse
import church.wdf.nosipho.data.network.dto.CreateMeetingRequest
import church.wdf.nosipho.data.network.dto.CreateMeetingResponse
import church.wdf.nosipho.data.network.dto.HandRequest
import church.wdf.nosipho.data.network.dto.HandResponse
import church.wdf.nosipho.data.network.dto.MeDto
import church.wdf.nosipho.data.network.dto.MeetingsResponse
import church.wdf.nosipho.data.network.dto.OkResponse
import church.wdf.nosipho.data.network.dto.WaitingListResponse
import okhttp3.ResponseBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/** Bearer-authenticated endpoints — carries the AuthInterceptor + TokenAuthenticator. */
interface ApiService {
    @GET("me")
    suspend fun me(): MeDto

    @GET("meetings")
    suspend fun meetings(): MeetingsResponse

    // Raw body: a meeting with a waiting room returns {waiting: true, meeting}
    // instead of a token, so the shape can't be fixed to one DTO here — see
    // church.wdf.nosipho.data.MeetingsRepository.join for the discrimination.
    @POST("meetings/{id}/join")
    suspend fun join(@Path("id") id: String): ResponseBody

    @POST("meetings/{id}/leave")
    suspend fun leave(@Path("id") id: String): OkResponse

    @GET("meetings/{id}/attendees")
    suspend fun attendees(
        @Path("id") id: String,
        @Query("limit") limit: Int = 100,
        @Query("offset") offset: Int = 0,
    ): AttendeesResponse

    @POST("meetings/{id}/hand")
    suspend fun raiseHand(@Path("id") id: String, @Body body: HandRequest): HandResponse

    // --- Admin: schedule a meeting (gated client-side on role == "admin") -----
    @POST("admin/meetings")
    suspend fun adminCreateMeeting(@Body body: CreateMeetingRequest): CreateMeetingResponse

    // --- Admin: open/close a meeting (gated client-side on role == "admin") ---
    @POST("admin/meetings/{id}/start")
    suspend fun adminStart(@Path("id") id: String): OkResponse

    @POST("admin/meetings/{id}/end")
    suspend fun adminEnd(@Path("id") id: String): OkResponse

    // --- Admin moderation (gated client-side on join.role == "admin") ---------
    @GET("admin/meetings/{id}/participants")
    suspend fun adminParticipants(@Path("id") id: String): AdminParticipantsResponse

    @POST("admin/meetings/{id}/participants/{identity}/promote")
    suspend fun adminPromote(@Path("id") id: String, @Path("identity") identity: String): OkResponse

    @POST("admin/meetings/{id}/participants/{identity}/demote")
    suspend fun adminDemote(@Path("id") id: String, @Path("identity") identity: String): OkResponse

    @POST("admin/meetings/{id}/participants/{identity}/mute")
    suspend fun adminMute(@Path("id") id: String, @Path("identity") identity: String): OkResponse

    @POST("admin/meetings/{id}/participants/{identity}/remove")
    suspend fun adminRemove(@Path("id") id: String, @Path("identity") identity: String): OkResponse

    // --- Waiting room (gated client-side on join.role == "admin") -------------
    @GET("admin/meetings/{id}/waiting")
    suspend fun adminWaiting(@Path("id") id: String): WaitingListResponse

    @POST("admin/meetings/{id}/admissions/{userId}/admit")
    suspend fun adminAdmit(@Path("id") id: String, @Path("userId") userId: String): OkResponse

    @POST("admin/meetings/{id}/admissions/{userId}/deny")
    suspend fun adminDeny(@Path("id") id: String, @Path("userId") userId: String): OkResponse

    @POST("admin/meetings/{id}/admissions/admit-all")
    suspend fun adminAdmitAll(@Path("id") id: String): AdmitAllResponse
}
