package church.wdf.nosipho.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import church.wdf.nosipho.data.AuthRepository
import church.wdf.nosipho.data.MeetingsRepository
import church.wdf.nosipho.data.RoomSessionHolder
import church.wdf.nosipho.data.network.ApiException
import church.wdf.nosipho.data.network.dto.CreateMeetingRequest
import church.wdf.nosipho.data.network.dto.JoinOutcome
import church.wdf.nosipho.data.network.dto.JoinResponse
import church.wdf.nosipho.data.network.dto.MeetingDto
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Whether a join attempt is knocking on a waiting-room-gated meeting. */
sealed interface JoinGateState {
    data object None : JoinGateState
    data class Waiting(val meetingId: String, val title: String) : JoinGateState
    data class Denied(val title: String) : JoinGateState
}

data class MeetingsUiState(
    val meetings: List<MeetingDto>? = null, // null while first load is in flight
    val timezone: String = "Africa/Harare",
    val error: String? = null,
    val joiningId: String? = null,
    val startingId: String? = null, // admin: meeting currently being opened
    val refreshing: Boolean = false, // drives the pull-to-refresh indicator
    val schedulingBusy: Boolean = false, // admin: create-meeting request in flight
    val scheduleError: String? = null, // shown inside the schedule sheet, not the main list
    val joinGate: JoinGateState = JoinGateState.None,
)

/**
 * No SSE on mobile (handover.md §8: "SSE is a web-only nicety"), so this
 * leans on the 45s safety-net poll web/src/pages/Meetings.tsx already used
 * as its fallback path — here it's the only path.
 */
class MeetingsViewModel(
    private val meetingsRepository: MeetingsRepository,
    private val authRepository: AuthRepository,
    private val roomSessionHolder: RoomSessionHolder,
) : ViewModel() {
    private val _state = MutableStateFlow(MeetingsUiState())
    val state: StateFlow<MeetingsUiState> = _state.asStateFlow()

    private val _joined = MutableSharedFlow<JoinResponse>(extraBufferCapacity = 1)
    val joined: SharedFlow<JoinResponse> = _joined.asSharedFlow()

    private val _scheduled = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val scheduled: SharedFlow<Unit> = _scheduled.asSharedFlow()

    init {
        viewModelScope.launch {
            while (true) {
                load()
                delay(45_000)
            }
        }
    }

    private suspend fun load() {
        try {
            val res = meetingsRepository.meetings()
            _state.value = _state.value.copy(meetings = res.meetings, timezone = res.timezone, error = null)
        } catch (t: Throwable) {
            _state.value = _state.value.copy(error = t.message ?: "Could not load meetings.")
        }
    }

    fun refreshNow() {
        viewModelScope.launch { load() }
    }

    /** Pull-to-refresh: shows the spinner until the reload finishes. */
    fun refresh() {
        _state.value = _state.value.copy(refreshing = true)
        viewModelScope.launch {
            load()
            _state.value = _state.value.copy(refreshing = false)
        }
    }

    private var waitingPollJob: Job? = null

    fun join(meeting: MeetingDto) {
        _state.value = _state.value.copy(joiningId = meeting.id, error = null)
        viewModelScope.launch {
            try {
                attemptJoin(meeting)
            } finally {
                _state.value = _state.value.copy(joiningId = null)
            }
        }
    }

    private suspend fun attemptJoin(meeting: MeetingDto) {
        try {
            when (val outcome = meetingsRepository.join(meeting.id)) {
                is JoinOutcome.Joined -> {
                    waitingPollJob?.cancel()
                    waitingPollJob = null
                    roomSessionHolder.set(outcome.response)
                    _state.value = _state.value.copy(joinGate = JoinGateState.None)
                    _joined.emit(outcome.response)
                }
                is JoinOutcome.Waiting -> {
                    _state.value = _state.value.copy(joinGate = JoinGateState.Waiting(meeting.id, meeting.title))
                    startWaitingPoll(meeting)
                }
            }
        } catch (t: Throwable) {
            waitingPollJob?.cancel()
            waitingPollJob = null
            if (t is ApiException && t.errorCode == "admission_denied") {
                _state.value = _state.value.copy(joinGate = JoinGateState.Denied(meeting.title))
            } else {
                _state.value = _state.value.copy(error = t.message ?: "Could not join this meeting.")
                load()
            }
        }
    }

    /**
     * No SSE means there is no "the host let you in" push — this poll is the
     * only signal a waiting member gets, so it runs every 4s (matching web's
     * fallback interval, which is web's *safety net* but mobile's only path)
     * until admitted, denied, or [cancelWaiting] is called.
     */
    private fun startWaitingPoll(meeting: MeetingDto) {
        waitingPollJob?.cancel()
        waitingPollJob = viewModelScope.launch {
            while (true) {
                delay(4_000)
                try {
                    when (val outcome = meetingsRepository.join(meeting.id)) {
                        is JoinOutcome.Joined -> {
                            roomSessionHolder.set(outcome.response)
                            _state.value = _state.value.copy(joinGate = JoinGateState.None)
                            _joined.emit(outcome.response)
                            return@launch
                        }
                        is JoinOutcome.Waiting -> Unit // still waiting; poll again
                    }
                } catch (t: Throwable) {
                    if (t is ApiException && t.errorCode == "admission_denied") {
                        _state.value = _state.value.copy(joinGate = JoinGateState.Denied(meeting.title))
                        return@launch
                    }
                    // Transient network error — ignore and retry next tick
                    // (mirrors web Room.tsx's silently-caught poll failures).
                }
            }
        }
    }

    /** Member backs out of the waiting room before being let in. */
    fun cancelWaiting() {
        waitingPollJob?.cancel()
        waitingPollJob = null
        _state.value = _state.value.copy(joinGate = JoinGateState.None)
    }

    /** Member acknowledges a denial and returns to the meetings list. */
    fun dismissDenied() {
        _state.value = _state.value.copy(joinGate = JoinGateState.None)
    }

    /** Admin only: open a scheduled meeting so members can join. */
    fun startMeeting(meeting: MeetingDto) {
        _state.value = _state.value.copy(startingId = meeting.id, error = null)
        viewModelScope.launch {
            try {
                meetingsRepository.startMeeting(meeting.id)
                load() // reloads → the meeting is now live with a Join button
            } catch (t: Throwable) {
                _state.value = _state.value.copy(error = t.message ?: "Could not start this meeting.")
            } finally {
                _state.value = _state.value.copy(startingId = null)
            }
        }
    }

    /** Admin only: schedule a new meeting — mirrors web/src/pages/Admin.tsx's create(). */
    fun scheduleMeeting(request: CreateMeetingRequest) {
        _state.value = _state.value.copy(schedulingBusy = true, scheduleError = null)
        viewModelScope.launch {
            try {
                meetingsRepository.createMeeting(request)
                load() // the real, serialised meeting comes back through GET /meetings
                _scheduled.emit(Unit)
            } catch (t: Throwable) {
                _state.value = _state.value.copy(scheduleError = t.message ?: "Could not schedule this meeting.")
            } finally {
                _state.value = _state.value.copy(schedulingBusy = false)
            }
        }
    }

    fun signOut() {
        viewModelScope.launch { authRepository.logout() }
    }

    class Factory(
        private val meetingsRepository: MeetingsRepository,
        private val authRepository: AuthRepository,
        private val roomSessionHolder: RoomSessionHolder,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            MeetingsViewModel(meetingsRepository, authRepository, roomSessionHolder) as T
    }
}
