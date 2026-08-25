package church.wdf.nosipho.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import church.wdf.nosipho.data.AuthRepository
import church.wdf.nosipho.data.MeetingsRepository
import church.wdf.nosipho.data.RoomSessionHolder
import church.wdf.nosipho.data.network.dto.JoinResponse
import church.wdf.nosipho.data.network.dto.MeDto
import church.wdf.nosipho.data.network.dto.MeetingDto
import church.wdf.nosipho.ui.components.AlertBanner
import church.wdf.nosipho.ui.components.Brand
import church.wdf.nosipho.ui.components.StatusBadge
import church.wdf.nosipho.ui.components.WdfButton
import church.wdf.nosipho.ui.components.WdfButtonVariant
import church.wdf.nosipho.ui.theme.WdfColors
import church.wdf.nosipho.ui.theme.WdfShapes
import church.wdf.nosipho.ui.theme.WdfTextStyles

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeetingsScreen(
    meetingsRepository: MeetingsRepository,
    authRepository: AuthRepository,
    roomSessionHolder: RoomSessionHolder,
    user: MeDto,
    onJoined: (JoinResponse) -> Unit,
) {
    val viewModel: MeetingsViewModel = viewModel(
        factory = MeetingsViewModel.Factory(meetingsRepository, authRepository, roomSessionHolder),
    )
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.joined.collect { onJoined(it) }
    }

    // Force a fresh fetch every time this screen is (re)entered — including
    // right after leaving or ending a meeting — rather than waiting on the 45s
    // poll. Without this, a meeting an admin just ended could still show as
    // "Live" for up to 45s after returning, reading as if ending had failed.
    LaunchedEffect(Unit) {
        viewModel.refreshNow()
    }

    var showScheduleSheet by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        viewModel.scheduled.collect { showScheduleSheet = false }
    }

    val meetings = state.meetings
    val live = meetings?.filter { it.status == "live" }.orEmpty()
    val upcoming = meetings?.filter { it.status == "scheduled" }.orEmpty()
    val isAdmin = user.role == "admin"
    // Ended meetings are intentionally not shown — a member only cares about
    // what's live or coming up; a stack of greyed-out "Ended" cards is clutter.

    // A gated meeting substitutes the whole list for a knock-and-wait (or
    // denied) screen — there is no LiveKit connection to enter yet, so this
    // has to happen here rather than inside RoomScreen.
    when (val gate = state.joinGate) {
        is JoinGateState.Waiting -> {
            WaitingToJoinScreen(title = gate.title, onCancel = viewModel::cancelWaiting)
            return
        }
        is JoinGateState.Denied -> {
            DeniedScreen(title = gate.title, onBack = viewModel::dismissDenied)
            return
        }
        JoinGateState.None -> Unit
    }

    PullToRefreshBox(
        isRefreshing = state.refreshing,
        onRefresh = viewModel::refresh,
        modifier = Modifier
            .fillMaxSize()
            .background(WdfColors.Canvas)
            .statusBarsPadding(),
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 26.dp, bottom = 56.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Brand()
                WdfButton(text = "Sign out", onClick = viewModel::signOut, variant = WdfButtonVariant.Quiet, small = true)
            }

            Spacer(Modifier.height(28.dp))

            Text(
                text = "${greeting()},\n${user.name.substringBefore(' ')}",
                style = MaterialTheme.typography.headlineLarge,
                color = WdfColors.Ink,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = when {
                    live.isNotEmpty() -> "A meeting is happening right now."
                    upcoming.isNotEmpty() -> "Here is what is coming up."
                    else -> "Nothing scheduled at the moment."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = WdfColors.Muted,
            )

            if (isAdmin) {
                Spacer(Modifier.height(20.dp))
                WdfButton(text = "Schedule a meeting", onClick = { showScheduleSheet = true }, fullWidth = true)
            }

            if (state.error != null) {
                Spacer(Modifier.height(18.dp))
                AlertBanner(message = state.error!!)
            }

            if (meetings == null) {
                Spacer(Modifier.height(40.dp))
                Text("Loading…", style = MaterialTheme.typography.bodyMedium, color = WdfColors.Muted)
            }

            if (live.isNotEmpty()) {
                SectionLabel("Happening now")
                live.forEach { m ->
                    LiveMeetingCard(
                        meeting = m,
                        joining = state.joiningId == m.id,
                        onJoin = { viewModel.join(m) },
                    )
                }
            }

            if (upcoming.isNotEmpty()) {
                SectionLabel("Coming up")
                upcoming.forEach { m ->
                    UpcomingMeetingCard(
                        meeting = m,
                        timezone = state.timezone,
                        isAdmin = isAdmin,
                        starting = state.startingId == m.id,
                        onStart = { viewModel.startMeeting(m) },
                    )
                }
            }

            // Nothing live or coming up → an empty feed with a calm empty state,
            // even if the server still returns recently-ended meetings.
            if (meetings != null && live.isEmpty() && upcoming.isEmpty()) {
                Spacer(Modifier.height(56.dp))
                Text(
                    "No meetings yet",
                    style = MaterialTheme.typography.titleLarge,
                    color = WdfColors.Ink,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "You will see them here as soon as they are scheduled.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WdfColors.Muted,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }

            Spacer(Modifier.height(40.dp))
            Text(
                "Signed in as ${initials(user.name)} · ${user.phone}",
                style = MaterialTheme.typography.bodySmall,
                color = WdfColors.Muted,
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
    }

    if (showScheduleSheet) {
        ScheduleMeetingSheet(
            busy = state.schedulingBusy,
            error = state.scheduleError,
            onSchedule = viewModel::scheduleMeeting,
            onDismiss = { showScheduleSheet = false },
        )
    }
}

/** Shown in place of the meetings list while knocking on a gated meeting. */
@Composable
private fun WaitingToJoinScreen(title: String, onCancel: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WdfColors.Canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("🚪", style = MaterialTheme.typography.displayMedium)
        Spacer(Modifier.height(18.dp))
        Text(
            "Waiting to be let in…",
            style = MaterialTheme.typography.headlineMedium,
            color = WdfColors.Ink,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "You've knocked on $title. The host will let you in shortly — keep this screen open.",
            style = MaterialTheme.typography.bodyMedium,
            color = WdfColors.Muted,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Spacer(Modifier.height(30.dp))
        WdfButton(text = "Cancel", onClick = onCancel, variant = WdfButtonVariant.Quiet, fullWidth = true)
    }
}

/** Shown in place of the meetings list when a host has denied entry. */
@Composable
private fun DeniedScreen(title: String, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WdfColors.Canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("🚪", style = MaterialTheme.typography.displayMedium)
        Spacer(Modifier.height(18.dp))
        Text(
            "The host didn't let you in",
            style = MaterialTheme.typography.headlineMedium,
            color = WdfColors.Ink,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "You weren't admitted to $title. If you think that's a mistake, speak to a WDF admin.",
            style = MaterialTheme.typography.bodyMedium,
            color = WdfColors.Muted,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Spacer(Modifier.height(30.dp))
        WdfButton(text = "Back to meetings", onClick = onBack, fullWidth = true)
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = WdfTextStyles.Eyebrow.copy(color = WdfColors.Muted),
        color = WdfColors.Muted,
        modifier = Modifier.padding(top = 26.dp, bottom = 12.dp),
    )
}

private val PlateShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

@Composable
private fun MeetingCardShell(faded: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 18.dp)
            .alpha(if (faded) 0.62f else 1f)
            .clip(WdfShapes.Card)
            .border(BorderStroke(1.dp, WdfColors.Hairline), WdfShapes.Card)
            .background(WdfColors.Canvas, WdfShapes.Card),
        content = content,
    )
}

@Composable
private fun LiveMeetingCard(meeting: MeetingDto, joining: Boolean, onJoin: () -> Unit) {
    MeetingCardShell {
        Column(Modifier.fillMaxWidth().clip(PlateShape).background(WdfColors.PrimarySoft).padding(22.dp, 24.dp, 22.dp, 20.dp)) {
            StatusBadge("Live now", WdfColors.Primary, pulse = true)
            Spacer(Modifier.height(20.dp))
            Text((meeting.participantCount ?: 0).toString(), style = WdfTextStyles.Mbig, color = WdfColors.Ink)
            Spacer(Modifier.height(6.dp))
            Text(
                if (meeting.participantCount == 1) "person in the room" else "people in the room",
                style = MaterialTheme.typography.bodyMedium,
                color = WdfColors.Muted,
            )
        }
        Column(Modifier.padding(22.dp, 18.dp, 22.dp, 20.dp)) {
            Text(meeting.title, style = MaterialTheme.typography.titleLarge, color = WdfColors.Ink)
            meeting.description?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, style = MaterialTheme.typography.bodyMedium, color = WdfColors.Muted)
            }
        }
        Column(Modifier.padding(start = 22.dp, end = 22.dp, bottom = 22.dp)) {
            WdfButton(
                text = if (joining) "Joining…" else "Join now",
                onClick = onJoin,
                enabled = !joining,
                fullWidth = true,
            )
        }
    }
}

@Composable
private fun UpcomingMeetingCard(
    meeting: MeetingDto,
    timezone: String,
    isAdmin: Boolean,
    starting: Boolean,
    onStart: () -> Unit,
) {
    // Past its start time but still not open means it is waiting for the host to
    // press start — say that, don't imply it is imminent (ANDROID-PARITY.md §5).
    val waiting = meeting.secondsUntilStart <= 0
    MeetingCardShell {
        Column(Modifier.fillMaxWidth().clip(PlateShape).background(WdfColors.SurfaceSoft).padding(22.dp, 24.dp, 22.dp, 20.dp)) {
            StatusBadge(if (waiting) "Waiting" else "Starts in", WdfColors.Muted)
            Spacer(Modifier.height(20.dp))
            Text(
                if (waiting) "Any time now" else countdown(meeting.secondsUntilStart),
                style = WdfTextStyles.MbigSm,
                color = WdfColors.Ink,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                if (waiting) "Set for ${formatWhen(meeting.startsAt, timezone)}" else formatWhen(meeting.startsAt, timezone),
                style = MaterialTheme.typography.bodyMedium,
                color = WdfColors.Muted,
            )
        }
        Column(Modifier.padding(22.dp, 18.dp, 22.dp, 20.dp)) {
            Text(meeting.title, style = MaterialTheme.typography.titleLarge, color = WdfColors.Ink)
            Spacer(Modifier.height(4.dp))
            Text("${meeting.durationMins} minutes", style = MaterialTheme.typography.bodyMedium, color = WdfColors.Muted)
        }
        Column(Modifier.padding(start = 22.dp, end = 22.dp, bottom = 22.dp)) {
            // Admins can open the meeting from here, just like the web; everyone
            // else sees the meeting isn't joinable yet.
            if (isAdmin) {
                WdfButton(
                    text = if (starting) "Starting…" else "Start meeting",
                    onClick = onStart,
                    enabled = !starting,
                    fullWidth = true,
                )
            } else {
                WdfButton(text = "Not open yet", onClick = {}, enabled = false, variant = WdfButtonVariant.Quiet, fullWidth = true)
            }
        }
    }
}

