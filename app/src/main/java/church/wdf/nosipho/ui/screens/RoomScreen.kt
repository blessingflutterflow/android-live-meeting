package church.wdf.nosipho.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ScreenShare
import androidx.compose.material.icons.automirrored.filled.StopScreenShare
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import io.livekit.android.compose.ui.ScaleType
import church.wdf.nosipho.data.MeetingsRepository
import church.wdf.nosipho.data.network.dto.AdminParticipant
import church.wdf.nosipho.data.network.dto.AttendeeDto
import church.wdf.nosipho.data.network.dto.JoinResponse
import church.wdf.nosipho.data.network.dto.WaitingParticipant
import church.wdf.nosipho.LocalIsInPip
import church.wdf.nosipho.data.network.networkJson
import church.wdf.nosipho.service.MeetingAudioService
import church.wdf.nosipho.ui.components.AlertBanner
import church.wdf.nosipho.ui.components.WdfButton
import church.wdf.nosipho.ui.components.WdfButtonVariant
import church.wdf.nosipho.ui.theme.WdfColors
import church.wdf.nosipho.ui.theme.WdfShapes
import church.wdf.nosipho.ui.theme.WdfTextStyles
import io.livekit.android.RoomOptions
import io.livekit.android.compose.flow.DataSendOptions
import io.livekit.android.compose.flow.rememberDataMessageHandler
import io.livekit.android.compose.flow.rememberEventSelector
import io.livekit.android.compose.local.RoomScope
import io.livekit.android.compose.state.rememberParticipants
import io.livekit.android.compose.state.rememberSpeakingParticipants
import io.livekit.android.compose.state.rememberTracks
import io.livekit.android.compose.types.TrackReference
import io.livekit.android.compose.ui.VideoTrackView
import io.livekit.android.events.DisconnectReason
import io.livekit.android.events.RoomEvent
import io.livekit.android.room.Room
import io.livekit.android.room.participant.Participant
import io.livekit.android.room.participant.VideoTrackPublishDefaults
import io.livekit.android.room.track.DataPublishReliability
import io.livekit.android.room.track.LocalVideoTrackOptions
import io.livekit.android.room.track.Track
import io.livekit.android.room.track.screencapture.ScreenCaptureParams
import io.livekit.android.room.track.VideoCodec
import io.livekit.android.room.track.VideoPreset169
import io.livekit.android.util.flow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString

/** The only emoji in the product — everything structural is a drawn icon (web/src/pages/Room.tsx). */
private val REACTIONS = listOf("❤️", "👍", "😂")

@Serializable
private data class ReactionPayload(val emoji: String)

@Serializable
private data class HandPayload(val name: String? = null)

/**
 * The live room. Ported from web/src/pages/Room.tsx's RoomInterior, using LiveKit's
 * Compose components (rememberParticipants/rememberTracks/RoomScope) rather than
 * @livekit/components-react's hooks, but the same focus/filmstrip/reaction logic.
 *
 * Arrives muted — never broadcast someone the instant they land (handover.md §6).
 */
/**
 * Publishing defaults ported from web/src/pages/Room.tsx's roomOptions.
 *
 * Video: capture 1080p and let simulcast carry three layers, so each subscriber
 * gets only the layer their screen and connection can use. h264 rather than
 * VP8/VP9 — it has hardware decode on essentially every Android handset, which
 * is battery and thermals over a two-hour meeting, and it is what the web
 * publishes too so the stage looks identical across platforms. adaptiveStream +
 * dynacast (room-level) mean quality follows attention: the large focus tile
 * requests the top layer, the filmstrip thumbnails a low one, and the top layer
 * is not produced at all when nobody is looking at it.
 *
 * Ceiling (tell the user before scaling): 1080p fanned out to hundreds of
 * full-screen viewers exceeds this box's 1 Gbit uplink — audio for 1000 is fine,
 * video for 1000 wants the HLS/CDN path (see DEPLOY.md). A "when you get there"
 * problem, not now.
 */
private val wdfRoomOptions = RoomOptions(
    adaptiveStream = true,
    dynacast = true,
    videoTrackCaptureDefaults = LocalVideoTrackOptions(
        captureParams = VideoPreset169.H1080.capture,
    ),
    videoTrackPublishDefaults = VideoTrackPublishDefaults(
        simulcast = true,
        videoCodec = VideoCodec.H264.codecName,
    ),
)

@Composable
fun RoomScreen(
    join: JoinResponse,
    meetingsRepository: MeetingsRepository,
    onExit: (callLeave: Boolean) -> Unit,
) {
    var connectError by remember { mutableStateOf<String?>(null) }
    var bumped by remember { mutableStateOf(false) }

    if (bumped) {
        BumpedState(onBack = { onExit(false) })
        return
    }

    RoomScope(
        url = join.livekitUrl,
        token = join.token,
        audio = false,
        video = false,
        connect = true,
        roomOptions = wdfRoomOptions,
        onError = { _, e -> connectError = e?.message ?: "Could not connect to the room." },
    ) { room ->
        // A server-side disconnect while we're still on this screen. Same account
        // from a second device drops THIS (older) one with DUPLICATE_IDENTITY —
        // show the bumped screen and do NOT call /leave (the new device now owns
        // the session; leaving would wrongly empty the room for everyone).
        // Any other server reason (admin removed us, room ended) exits to the
        // meetings list. CLIENT_INITIATED is our own leave/dispose — ignore it.
        val disconnects = rememberEventSelector<RoomEvent.Disconnected>(room)
        LaunchedEffect(room) {
            disconnects.collect { event ->
                when (event.reason) {
                    DisconnectReason.DUPLICATE_IDENTITY -> bumped = true
                    DisconnectReason.CLIENT_INITIATED -> Unit
                    else -> onExit(true)
                }
            }
        }

        if (connectError != null) {
            RoomErrorState(message = connectError!!, onBack = { onExit(true) })
        } else {
            RoomContent(
                room = room,
                join = join,
                meetingsRepository = meetingsRepository,
                onExit = onExit,
            )
        }
    }
}

/** "You joined on another device" — ANDROID-PARITY.md §1. */
@Composable
private fun BumpedState(onBack: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().background(WdfColors.Canvas).statusBarsPadding().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("📱", fontSize = 46.sp)
        Spacer(Modifier.height(12.dp))
        Text(
            "You joined on another device",
            style = MaterialTheme.typography.headlineMedium,
            color = WdfColors.Ink,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "This meeting is now open on your other phone or tab. You can only be in a meeting from one place at a time.",
            style = MaterialTheme.typography.bodyMedium,
            color = WdfColors.Muted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(26.dp))
        WdfButton(text = "Back to meetings", onClick = onBack, fullWidth = true)
    }
}

@Composable
private fun RoomErrorState(message: String, onBack: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().background(WdfColors.Canvas).padding(20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(message, color = WdfColors.Ink, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        WdfButton(text = "Back to meetings", onClick = onBack, fullWidth = true)
    }
}

@Composable
private fun RoomContent(
    room: Room,
    join: JoinResponse,
    meetingsRepository: MeetingsRepository,
    onExit: (callLeave: Boolean) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val participants by rememberParticipants(room)
    val speaking by rememberSpeakingParticipants(room)
    val tracks by rememberTracks(sources = listOf(Track.Source.SCREEN_SHARE, Track.Source.CAMERA), passedRoom = room)
    val dataHandler = rememberDataMessageHandler(room, topic = "reaction")
    val handDataHandler = rememberDataMessageHandler(room, topic = "hand")

    val localParticipant = room.localParticipant
    val localPermissions by localParticipant::permissions.flow.collectAsState(initial = localParticipant.permissions)
    val canPublish = localPermissions?.canPublish == true
    val localMicEnabled by localParticipant::isMicrophoneEnabled.flow.collectAsState(initial = localParticipant.isMicrophoneEnabled)
    val localCameraEnabled by localParticipant::isCameraEnabled.flow.collectAsState(initial = localParticipant.isCameraEnabled)
    val localScreenShareEnabled by localParticipant::isScreenShareEnabled.flow.collectAsState(initial = localParticipant.isScreenShareEnabled)

    val stage = participants.filter { p -> rememberCanPublishSnapshot(p) }

    var handRaised by remember { mutableStateOf(false) }
    var showSheet by remember { mutableStateOf(false) }
    var headcount by remember { mutableStateOf<Int?>(null) }
    val floats = remember { mutableStateOf(listOf<FloatingReaction>()) }
    var nextFloatId by remember { mutableIntStateOf(0) }
    var handNotice by remember { mutableStateOf<String?>(null) }
    // Zoom-style: the stage fills the screen and the chrome (header + controls)
    // overlays it, toggled by tapping the stage so the video can go full-bleed.
    var chromeVisible by remember { mutableStateOf(true) }

    LaunchedEffect(canPublish) {
        if (canPublish && handRaised) handRaised = false
    }

    // Headcount: the API, not the room — hidden listeners never show up in room.participants.
    LaunchedEffect(join.meeting.id) {
        while (true) {
            try {
                headcount = meetingsRepository.attendees(join.meeting.id, 0, 1).total
            } catch (_: Throwable) {
                // transient — keep showing the last known count
            }
            delay(20_000)
        }
    }

    fun burst(emoji: String) {
        val items = List(3) {
            FloatingReaction(id = nextFloatId++, emoji = emoji, leftPercent = 18f + (0..62).random().toFloat())
        }
        floats.value = floats.value + items
        scope.launch {
            delay(2600)
            floats.value = floats.value.filterNot { f -> items.any { it.id == f.id } }
        }
    }

    LaunchedEffect(dataHandler) {
        dataHandler.messageFlow.collect { msg ->
            val payload = runCatching {
                networkJson.decodeFromString<ReactionPayload>(msg.payload.toString(Charsets.UTF_8))
            }.getOrNull()
            if (payload != null) burst(payload.emoji)
        }
    }

    // The live nudge for a raised hand: float a ✋ and show a 5-second banner so
    // anyone on stage notices without opening the list (ANDROID-PARITY.md §2).
    LaunchedEffect(handDataHandler) {
        handDataHandler.messageFlow.collect { msg ->
            val payload = runCatching {
                networkJson.decodeFromString<HandPayload>(msg.payload.toString(Charsets.UTF_8))
            }.getOrNull() ?: return@collect
            burst("✋")
            handNotice = "${payload.name?.takeIf { it.isNotBlank() } ?: "Someone"} raised their hand"
        }
    }

    // Auto-dismiss the banner 5s after it last changed.
    LaunchedEffect(handNotice) {
        if (handNotice != null) {
            delay(5_000)
            handNotice = null
        }
    }

    fun react(emoji: String) {
        burst(emoji)
        scope.launch {
            runCatching {
                dataHandler.sendMessage(
                    networkJson.encodeToString(ReactionPayload(emoji)).toByteArray(Charsets.UTF_8),
                    DataSendOptions(reliability = DataPublishReliability.LOSSY),
                )
            }
        }
    }

    fun toggleHand() {
        val next = !handRaised
        handRaised = next
        // On raise (not lower), send the live nudge over the data channel — reliably,
        // because a missed hand is a person left waiting — AND record it via the API
        // (below), which is the durable record the admin list reads.
        if (next) {
            scope.launch {
                runCatching {
                    handDataHandler.sendMessage(
                        networkJson.encodeToString(HandPayload(localParticipant.name)).toByteArray(Charsets.UTF_8),
                        DataSendOptions(reliability = DataPublishReliability.RELIABLE),
                    )
                }
            }
        }
        scope.launch {
            runCatching { meetingsRepository.raiseHand(join.meeting.id, next) }
                .onFailure { handRaised = !next }
        }
    }

    // --- publishing: runtime permissions ----------------------------------------
    // RECORD_AUDIO and CAMERA are "dangerous" permissions: declaring them in the
    // manifest is not enough on Android 6+. Calling setMicrophoneEnabled(true) /
    // setCameraEnabled(true) without the grant throws SecurityException and would
    // crash the app — so we request the specific permission on first publish and
    // only enable the track once it is granted. Turning a track OFF never needs one.
    val context = LocalContext.current
    fun hasPermission(permission: String) =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) scope.launch { runCatching { localParticipant.setMicrophoneEnabled(true) } }
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) scope.launch { runCatching { localParticipant.setCameraEnabled(true) } }
    }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* the service runs regardless; this just lets its notification show */ }

    // Background audio: run a mediaPlayback foreground service for the length of
    // the meeting so Android doesn't kill the process (and the LiveKit Room with
    // it) when the screen locks or the member switches apps (handover.md §8).
    DisposableEffect(join.meeting.id) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !hasPermission(Manifest.permission.POST_NOTIFICATIONS)
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        MeetingAudioService.start(context, join.meeting.title)
        onDispose { MeetingAudioService.stop(context) }
    }

    fun toggleMic() {
        if (localMicEnabled) {
            scope.launch { runCatching { localParticipant.setMicrophoneEnabled(false) } }
        } else if (hasPermission(Manifest.permission.RECORD_AUDIO)) {
            scope.launch { runCatching { localParticipant.setMicrophoneEnabled(true) } }
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun toggleCamera() {
        if (localCameraEnabled) {
            scope.launch { runCatching { localParticipant.setCameraEnabled(false) } }
        } else if (hasPermission(Manifest.permission.CAMERA)) {
            scope.launch { runCatching { localParticipant.setCameraEnabled(true) } }
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // --- screen share -------------------------------------------------------
    // No RECORD_AUDIO/CAMERA-style runtime permission — MediaProjection uses its
    // own one-time system consent dialog per capture session instead. The SDK's
    // own manifest already bundles FOREGROUND_SERVICE_MEDIA_PROJECTION and a
    // ScreenCaptureService (mediaProjection type), merged in automatically; we
    // only need to launch the consent intent and hand the result to the SDK.
    val mediaProjectionManager = remember {
        context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
    }
    val screenCaptureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            scope.launch {
                runCatching {
                    localParticipant.setScreenShareEnabled(true, ScreenCaptureParams(mediaProjectionPermissionResultData = data))
                }
            }
        }
    }
    fun toggleScreenShare() {
        if (localScreenShareEnabled) {
            scope.launch { runCatching { localParticipant.setScreenShareEnabled(false) } }
        } else {
            screenCaptureLauncher.launch(mediaProjectionManager.createScreenCaptureIntent())
        }
    }

    // The POST /leave call and navigation are both owned by [onExit] (wired in
    // WdfApp on an app-lifetime scope) — firing the API call from this
    // composable's scope would cancel it the instant we navigate away.
    fun leave() = onExit(true)

    // Admin: ending the meeting closes it for everyone (server sets it to 'ended'
    // and drops all attendance). "Ending is always a person's decision" — the
    // clock never does this (handover.md §2). Only offered to admins.
    val isAdmin = join.role == "admin"

    // Waiting room (hosts only): who has knocked and is waiting to be let in.
    // No SSE on mobile, so this poll is the only signal — it's the primary
    // path here, not a fallback, so it runs tighter than AttendeeSheet's 5s.
    var waitingList by remember { mutableStateOf(listOf<WaitingParticipant>()) }
    var showWaitingSheet by remember { mutableStateOf(false) }
    LaunchedEffect(join.meeting.id) {
        if (!isAdmin) return@LaunchedEffect
        while (true) {
            try {
                waitingList = meetingsRepository.waitingList(join.meeting.id).waiting
            } catch (_: Throwable) {
                // transient — keep showing the last known list, retry next tick
            }
            delay(5_000)
        }
    }

    var showEndDialog by remember { mutableStateOf(false) }
    var ending by remember { mutableStateOf(false) }
    var endError by remember { mutableStateOf<String?>(null) }
    fun endForEveryone() {
        ending = true
        endError = null
        scope.launch {
            runCatching { meetingsRepository.endMeeting(join.meeting.id) }
                .onSuccess {
                    // /end already closes attendance for everyone server-side —
                    // calling /leave on top would be redundant, so skip it (false).
                    onExit(false)
                }
                .onFailure { t ->
                    // A silently-closed dialog with no feedback reads as "the
                    // button doesn't work" — show what actually went wrong instead.
                    ending = false
                    endError = t.message ?: "Could not end this meeting."
                }
        }
    }
    // The red button leaves for a member; for an admin it opens the end/leave choice.
    fun onLeaveButton() {
        if (isAdmin) showEndDialog = true else leave()
    }

    // --- focus selection: screenshare > current/last speaker (if on stage) > first on stage ---
    val screenShare = tracks.find { it.source == Track.Source.SCREEN_SHARE }
    var lastSpeaker by remember { mutableStateOf<Participant?>(null) }
    LaunchedEffect(speaking) {
        if (speaking.isNotEmpty()) lastSpeaker = speaking.first()
    }
    val focusParticipant: Participant? = screenShare?.participant
        ?: lastSpeaker.takeIf { p -> p != null && stage.any { it.identity == p.identity } }
        ?: stage.firstOrNull()
    val focusCamera: TrackReference? = if (screenShare != null) {
        null
    } else {
        tracks.find { it.source == Track.Source.CAMERA && it.participant.identity == focusParticipant?.identity }
    }
    val strip = stage.filter { it.identity != focusParticipant?.identity }
    val focusIsYou = focusParticipant?.identity == localParticipant.identity
    val focusSpeaking = focusParticipant != null && speaking.any { it.identity == focusParticipant.identity }
    val total = headcount ?: participants.size

    val focusStatusLine: String? = when {
        screenShare != null -> "${screenShare.participant.name ?: "Someone"} is sharing their screen"
        focusCamera != null -> (if (focusIsYou) "You" else focusParticipant?.name ?: "Someone") + if (focusSpeaking) " · speaking" else ""
        else -> null // audio tile shows its own name
    }

    // In the PiP floating window there's only room for the stage — hide all chrome.
    val inPip = LocalIsInPip.current
    val showChrome = chromeVisible && !inPip

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            // Tapping the stage (anywhere a control button doesn't consume) toggles chrome.
            .pointerInput(Unit) { detectTapGestures(onTap = { chromeVisible = !chromeVisible }) },
    ) {
        // --- FOCUS: fills the whole screen ---------------------------------------
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            when {
                screenShare != null -> {
                    // A shared screen is letterboxed, never cropped — cropping a slide
                    // hides the half somebody is talking about.
                    VideoTrackView(
                        trackReference = screenShare,
                        room = room,
                        scaleType = ScaleType.FitInside,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                focusCamera != null -> {
                    VideoTrackView(
                        trackReference = focusCamera,
                        room = room,
                        mirror = focusIsYou,
                        scaleType = ScaleType.Fill,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                focusParticipant != null -> {
                    FocusAudioTile(participant = focusParticipant, isYou = focusIsYou, speaking = focusSpeaking)
                }
                else -> {
                    Text("Nobody is on stage yet.", color = WdfColors.MutedSoft.copy(alpha = 0.85f))
                }
            }
        }

        // --- TOP CHROME: title, live, leave, focus status -----------------------
        AnimatedVisibility(
            visible = showChrome,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)))
                    .statusBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 28.dp),
            ) {
                if (isAdmin && waitingList.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp)
                            .clip(WdfShapes.Full)
                            .background(WdfColors.Primary, WdfShapes.Full)
                            .clickable { showWaitingSheet = true }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(8.dp).background(WdfColors.Canvas, CircleShape))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "${waitingList.size} waiting to join — tap to admit",
                            style = MaterialTheme.typography.bodyMedium,
                            color = WdfColors.Canvas,
                            modifier = Modifier.weight(1f),
                        )
                        Text("›", style = MaterialTheme.typography.titleLarge, color = WdfColors.Canvas)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(join.meeting.title, style = MaterialTheme.typography.titleLarge, color = WdfColors.Canvas)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(8.dp).background(WdfColors.Primary, CircleShape))
                            Spacer(Modifier.width(8.dp))
                            Text("Live · $total here", style = MaterialTheme.typography.bodyMedium, color = WdfColors.Primary)
                        }
                    }
                    Box(modifier = Modifier.size(46.dp).clip(CircleShape).background(WdfColors.Primary).clickable(onClick = ::onLeaveButton), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.CallEnd, contentDescription = if (isAdmin) "End or leave meeting" else "Leave meeting", tint = WdfColors.Canvas)
                    }
                }
                if (focusStatusLine != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(focusStatusLine, style = MaterialTheme.typography.bodySmall, color = WdfColors.Canvas.copy(alpha = 0.85f))
                }
            }
        }

        // --- BOTTOM CHROME: filmstrip + compact control bar ---------------------
        AnimatedVisibility(
            visible = showChrome,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))))
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp)
                    .padding(top = 44.dp, bottom = 14.dp),
            ) {
                if (strip.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(strip, key = { it.identity?.value ?: it.sid.value }) { p ->
                            StripTile(participant = p, isYou = p.identity == localParticipant.identity)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                // One compact row of circular controls (Zoom-style). Horizontally
                // scrollable: mic/camera/screen-share + reactions + the "who's
                // here" button don't all fit on narrow phones at once, so the
                // row slides instead of clipping the last icon off-screen.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (canPublish) {
                        RoomCircleButton(onClick = ::toggleMic, bg = if (localMicEnabled) null else WdfColors.Primary) {
                            Icon(if (localMicEnabled) Icons.Filled.Mic else Icons.Filled.MicOff, contentDescription = if (localMicEnabled) "Mute" else "Unmute", tint = WdfColors.Canvas)
                        }
                        RoomCircleButton(onClick = ::toggleCamera, bg = if (localCameraEnabled) null else WdfColors.Primary) {
                            Icon(if (localCameraEnabled) Icons.Filled.Videocam else Icons.Filled.VideocamOff, contentDescription = if (localCameraEnabled) "Camera off" else "Camera on", tint = WdfColors.Canvas)
                        }
                        RoomCircleButton(onClick = ::toggleScreenShare, bg = if (localScreenShareEnabled) WdfColors.Primary else null) {
                            Icon(
                                if (localScreenShareEnabled) Icons.AutoMirrored.Filled.StopScreenShare else Icons.AutoMirrored.Filled.ScreenShare,
                                contentDescription = if (localScreenShareEnabled) "Stop sharing" else "Share screen",
                                tint = WdfColors.Canvas,
                            )
                        }
                    } else {
                        RoomCircleButton(onClick = ::toggleHand, bg = if (handRaised) WdfColors.Primary else null) {
                            Text("✋", fontSize = 22.sp)
                        }
                    }
                    REACTIONS.forEach { e ->
                        RoomCircleButton(onClick = { react(e) }) { Text(e, fontSize = 22.sp) }
                    }
                    RoomCircleButton(onClick = { showSheet = true }) {
                        Icon(Icons.Filled.People, contentDescription = "Who is here", tint = WdfColors.Canvas)
                    }
                }
            }
        }

        // --- floating reactions (always over everything, except in PiP) ---------
        if (!inPip) floats.value.forEach { f -> RisingEmoji(f) }

        // --- raised-hand banner (top-center overlay) ----------------------------
        if (!inPip) handNotice?.let { notice ->
            Box(
                modifier = Modifier.fillMaxSize().statusBarsPadding().padding(top = 72.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .clip(WdfShapes.Full)
                        .background(WdfColors.Primary, WdfShapes.Full)
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("✋", fontSize = 20.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(notice, style = MaterialTheme.typography.labelMedium, color = WdfColors.Canvas)
                }
            }
        }
    }

    if (showSheet) {
        AttendeeSheet(
            meetingId = join.meeting.id,
            isAdmin = isAdmin,
            localIdentity = localParticipant.identity?.value,
            meetingsRepository = meetingsRepository,
            onClose = { showSheet = false },
        )
    }

    if (showWaitingSheet) {
        WaitingSheet(
            meetingId = join.meeting.id,
            waitingList = waitingList,
            meetingsRepository = meetingsRepository,
            onListChanged = { waitingList = it },
            onClose = { showWaitingSheet = false },
        )
    }

    if (showEndDialog) {
        AlertDialog(
            onDismissRequest = { if (!ending) { showEndDialog = false; endError = null } },
            title = { Text("Leave the meeting?", color = WdfColors.Ink) },
            text = {
                Column {
                    Text(
                        "End it for everyone, or just leave yourself?",
                        color = WdfColors.Body,
                    )
                    if (endError != null) {
                        Spacer(Modifier.height(12.dp))
                        AlertBanner(message = endError!!)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = ::endForEveryone, enabled = !ending) {
                    Text(if (ending) "Ending…" else "End for everyone", color = WdfColors.Error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndDialog = false; endError = null; leave() }, enabled = !ending) {
                    Text("Just leave", color = WdfColors.Ink)
                }
            },
            containerColor = WdfColors.Canvas,
        )
    }
}

/** Reads permissions?.canPublish reactively for a single participant, for use in a filter{}. */
@Composable
private fun rememberCanPublishSnapshot(participant: Participant): Boolean {
    val permissions by participant::permissions.flow.collectAsState(initial = participant.permissions)
    return permissions?.canPublish == true
}

@Composable
private fun FocusAudioTile(participant: Participant, isYou: Boolean, speaking: Boolean) {
    val name = participant.name?.takeIf { it.isNotBlank() } ?: (participant.identity?.value ?: "")
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(160.dp)
                .background(WdfColors.SurfaceStrong, CircleShape)
                .border(BorderStroke(if (speaking) 6.dp else 0.dp, WdfColors.Primary), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(initials(name), style = WdfTextStyles.Mbig.copy(fontSize = 40.sp), color = WdfColors.Ink)
        }
        Spacer(Modifier.height(14.dp))
        Text(if (isYou) "You" else name, style = MaterialTheme.typography.headlineSmall, color = WdfColors.Canvas)
        Text(
            if (speaking) "speaking" else if (participant.isMicrophoneEnabled) "on stage" else "muted",
            style = MaterialTheme.typography.bodyMedium,
            color = WdfColors.Canvas.copy(alpha = 0.72f),
        )
    }
}

@Composable
private fun StripTile(participant: Participant, isYou: Boolean) {
    val name = participant.name?.takeIf { it.isNotBlank() } ?: (participant.identity?.value ?: "")
    val micEnabled by participant::isMicrophoneEnabled.flow.collectAsState(initial = participant.isMicrophoneEnabled)
    Column(
        modifier = Modifier
            .width(84.dp)
            .clip(WdfShapes.Tile)
            .background(WdfColors.Canvas.copy(alpha = 0.06f), WdfShapes.Tile)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(44.dp).background(WdfColors.SurfaceStrong, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(initials(name), style = MaterialTheme.typography.labelMedium, color = WdfColors.Ink)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            if (isYou) "You" else name.substringBefore(' '),
            style = MaterialTheme.typography.labelMedium,
            color = WdfColors.Canvas,
            maxLines = 1,
        )
        if (!micEnabled) {
            Icon(Icons.Filled.MicOff, contentDescription = "Muted", tint = WdfColors.MutedSoft, modifier = Modifier.size(14.dp))
        }
    }
}

/** A circular control in the room's compact bottom bar. Null [bg] = translucent white. */
@Composable
private fun RoomCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    bg: Color? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .size(54.dp)
            .clip(CircleShape)
            .background(bg ?: WdfColors.Canvas.copy(alpha = 0.14f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

private data class FloatingReaction(val id: Int, val emoji: String, val leftPercent: Float)

@Composable
private fun RisingEmoji(item: FloatingReaction) {
    val offsetY = remember { Animatable(0f) }
    val alpha = remember { Animatable(1f) }
    LaunchedEffect(item.id) {
        launch { offsetY.animateTo(-600f, tween(2400, easing = LinearOutSlowInEasing)) }
        launch {
            delay(1800)
            alpha.animateTo(0f, tween(600))
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 150.dp),
        contentAlignment = Alignment.BottomStart,
    ) {
        Text(
            item.emoji,
            fontSize = 30.sp,
            modifier = Modifier
                .fillMaxWidth(item.leftPercent / 100f)
                .offset(y = offsetY.value.dp),
        )
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
/**
 * The who's-here sheet, in two modes (ANDROID-PARITY.md §3).
 *
 * A member sees names — paged, searchable — from GET /meetings/:id/attendees.
 * An admin sees live room state per person (on stage / listening / disconnected,
 * hand up) from GET /admin/meetings/:id/participants, refreshed every ~5s, and
 * can act without leaving the room: give the mic, take off stage, mute, remove.
 *
 * LiveKit lets an admin MUTE someone but never force their mic ON — "Give mic"
 * grants the ability; the person still unmutes themselves. There is deliberately
 * no "force unmute" button; the server would reject it.
 */
@Composable
private fun AttendeeSheet(
    meetingId: String,
    isAdmin: Boolean,
    localIdentity: String?,
    meetingsRepository: MeetingsRepository,
    onClose: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }

    // Member mode
    var rows by remember { mutableStateOf(listOf<AttendeeDto>()) }
    var total by remember { mutableIntStateOf(0) }

    // Admin mode
    var adminRows by remember { mutableStateOf(listOf<AdminParticipant>()) }
    var stageCap by remember { mutableIntStateOf(12) }
    var busyIdentity by remember { mutableStateOf<String?>(null) }
    var actionError by remember { mutableStateOf<String?>(null) }

    suspend fun load(offset: Int) {
        try {
            if (isAdmin) {
                val res = meetingsRepository.adminParticipants(meetingId)
                adminRows = res.participants
                total = res.total
                stageCap = res.stageCap
            } else {
                val res = meetingsRepository.attendees(meetingId, offset, 100)
                total = res.total
                rows = if (offset == 0) res.attendees else rows + res.attendees
            }
        } catch (_: Throwable) {
            // transient — the sheet shows what it has
        } finally {
            loading = false
        }
    }

    LaunchedEffect(Unit) {
        load(0)
        // Admins are moderating live, so refresh their view every 5s while open.
        if (isAdmin) {
            while (true) {
                delay(5_000)
                load(0)
            }
        }
    }

    fun act(identity: String, block: suspend () -> Unit) {
        busyIdentity = identity
        actionError = null
        scope.launch {
            try {
                block()
                load(0)
            } catch (t: Throwable) {
                actionError = t.message ?: "That did not work."
            } finally {
                busyIdentity = null
            }
        }
    }

    val onStage = adminRows.count { it.canPublish }
    val shownMembers = if (query.isBlank()) rows else rows.filter { it.name.contains(query, ignoreCase = true) }
    val shownAdmin = if (query.isBlank()) adminRows else adminRows.filter { it.name.contains(query, ignoreCase = true) }

    ModalBottomSheet(onDismissRequest = onClose, sheetState = sheetState, containerColor = WdfColors.Canvas) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("In this meeting", style = MaterialTheme.typography.headlineSmall, color = WdfColors.Ink)
                Text(
                    if (isAdmin) "$onStage/$stageCap on stage · $total" else "$total",
                    color = WdfColors.Muted,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search names") },
                singleLine = true,
                keyboardOptions = KeyboardOptions.Default,
                modifier = Modifier.fillMaxWidth(),
            )
            if (actionError != null) {
                Spacer(Modifier.height(10.dp))
                AlertBanner(message = actionError!!)
            }
            Spacer(Modifier.height(12.dp))
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                if (loading) {
                    Text("Loading…", color = WdfColors.Muted, modifier = Modifier.padding(vertical = 8.dp))
                }

                if (!isAdmin) {
                    if (!loading && shownMembers.isEmpty()) {
                        Text("Nobody matches that.", color = WdfColors.Muted, modifier = Modifier.padding(vertical = 8.dp))
                    }
                    shownMembers.forEach { attendee -> MemberRow(attendee) }
                    if (query.isBlank() && rows.size < total) {
                        WdfButton(
                            text = "Load ${minOf(100, total - rows.size)} more",
                            onClick = { scope.launch { load(rows.size) } },
                            variant = WdfButtonVariant.Quiet,
                            fullWidth = true,
                        )
                    }
                } else {
                    if (!loading && shownAdmin.isEmpty()) {
                        Text("Nobody here yet.", color = WdfColors.Muted, modifier = Modifier.padding(vertical = 8.dp))
                    }
                    shownAdmin.forEach { p ->
                        AdminRow(
                            p = p,
                            isYou = p.identity == localIdentity,
                            busy = busyIdentity == p.identity,
                            onGiveMic = { act(p.identity) { meetingsRepository.promote(meetingId, p.identity) } },
                            onMute = { act(p.identity) { meetingsRepository.mute(meetingId, p.identity) } },
                            onOffStage = { act(p.identity) { meetingsRepository.demote(meetingId, p.identity) } },
                            onRemove = { act(p.identity) { meetingsRepository.removeParticipant(meetingId, p.identity) } },
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                WdfButton(text = "Close", onClick = onClose, fullWidth = true)
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
/**
 * Admin-only: who has knocked on this meeting's waiting room and is waiting to
 * be let in (api/src/routes/admin.ts's /waiting, /admissions/.../admit|deny,
 * /admissions/admit-all). Mirrors AttendeeSheet's shape — a bottom sheet with
 * per-row actions — but there is no "member mode": a non-admin never sees this,
 * since it's only reachable from the waiting banner shown to hosts.
 */
@Composable
private fun WaitingSheet(
    meetingId: String,
    waitingList: List<WaitingParticipant>,
    meetingsRepository: MeetingsRepository,
    onListChanged: (List<WaitingParticipant>) -> Unit,
    onClose: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()
    var busyUserId by remember { mutableStateOf<String?>(null) }
    var actionError by remember { mutableStateOf<String?>(null) }
    var admittingAll by remember { mutableStateOf(false) }

    fun admit(userId: String) {
        busyUserId = userId
        actionError = null
        onListChanged(waitingList.filterNot { it.userId == userId })
        scope.launch {
            runCatching { meetingsRepository.admit(meetingId, userId) }
                .onFailure { t -> actionError = t.message ?: "Could not admit them." }
            busyUserId = null
        }
    }

    fun deny(userId: String) {
        busyUserId = userId
        actionError = null
        onListChanged(waitingList.filterNot { it.userId == userId })
        scope.launch {
            runCatching { meetingsRepository.deny(meetingId, userId) }
                .onFailure { t -> actionError = t.message ?: "Could not deny them." }
            busyUserId = null
        }
    }

    fun admitEveryone() {
        admittingAll = true
        actionError = null
        val cleared = waitingList
        onListChanged(emptyList())
        scope.launch {
            runCatching { meetingsRepository.admitAll(meetingId) }
                .onFailure { t ->
                    actionError = t.message ?: "Could not admit everyone."
                    onListChanged(cleared)
                }
            admittingAll = false
        }
    }

    ModalBottomSheet(onDismissRequest = onClose, sheetState = sheetState, containerColor = WdfColors.Canvas) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Waiting to join · ${waitingList.size}", style = MaterialTheme.typography.headlineSmall, color = WdfColors.Ink)
            }
            if (actionError != null) {
                AlertBanner(message = actionError!!)
                Spacer(Modifier.height(12.dp))
            }
            if (waitingList.size > 1) {
                WdfButton(
                    text = if (admittingAll) "Admitting…" else "Admit everyone (${waitingList.size})",
                    onClick = ::admitEveryone,
                    enabled = !admittingAll,
                    fullWidth = true,
                )
                Spacer(Modifier.height(12.dp))
            }
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                if (waitingList.isEmpty()) {
                    Text("Nobody is waiting.", color = WdfColors.Muted, modifier = Modifier.padding(vertical = 8.dp))
                }
                waitingList.forEach { w ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Avatar(w.name)
                        Spacer(Modifier.width(14.dp))
                        Text(w.name, style = MaterialTheme.typography.bodyLarge, color = WdfColors.Ink, modifier = Modifier.weight(1f))
                        val busy = busyUserId == w.userId || admittingAll
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SheetActionButton("Admit", WdfButtonVariant.Primary, !busy, onClick = { admit(w.userId) })
                            SheetActionButton("Deny", WdfButtonVariant.Danger, !busy, onClick = { deny(w.userId) })
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                WdfButton(text = "Close", onClick = onClose, fullWidth = true)
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun MemberRow(attendee: AttendeeDto) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(attendee.name)
        Spacer(Modifier.width(14.dp))
        Text(attendee.name, style = MaterialTheme.typography.bodyLarge, color = WdfColors.Ink, modifier = Modifier.weight(1f))
        if (attendee.hand_raised) Text("✋")
        if (attendee.role == "speaker" || attendee.role == "admin") {
            Spacer(Modifier.width(8.dp))
            RolePill(attendee.role)
        }
    }
}

@Composable
private fun AdminRow(
    p: AdminParticipant,
    isYou: Boolean,
    busy: Boolean,
    onGiveMic: () -> Unit,
    onMute: () -> Unit,
    onOffStage: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Avatar(p.name)
        Spacer(Modifier.width(12.dp))
        // Everything else — name, status, and (if present) the action buttons —
        // lives in one weighted column so the buttons never compete with the
        // name/status text for width. Previously the actions sat in a Row
        // sibling here, which on narrow screens squeezed this column to ~0
        // width and made "on stage" wrap one letter per line.
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (p.handRaised) {
                    Text("✋", fontSize = 15.sp)
                    Spacer(Modifier.width(6.dp))
                }
                Text(p.name, style = MaterialTheme.typography.bodyLarge, color = WdfColors.Ink, maxLines = 1)
            }
            val state = when {
                !p.connected -> "disconnected"
                p.canPublish -> "on stage"
                else -> "listening"
            }
            Text(
                state + if (p.role != "member") " · ${p.role}" else "",
                style = MaterialTheme.typography.bodySmall,
                color = WdfColors.Muted,
            )
            if (!isYou) {
                // Wraps to a second line on narrow screens instead of
                // overflowing or squeezing the text above.
                val enabled = !busy && p.connected
                FlowRow(
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (p.canPublish) {
                        SheetActionButton("Mute", WdfButtonVariant.Outline, enabled, onMute)
                        SheetActionButton("Off stage", WdfButtonVariant.Outline, enabled, onOffStage)
                    } else {
                        SheetActionButton("Give mic", WdfButtonVariant.Primary, enabled, onGiveMic)
                    }
                    SheetActionButton("Remove", WdfButtonVariant.Danger, !busy, onRemove)
                }
            }
        }
    }
}

@Composable
private fun SheetActionButton(text: String, variant: WdfButtonVariant, enabled: Boolean, onClick: () -> Unit) {
    WdfButton(text = text, onClick = onClick, variant = variant, enabled = enabled, small = true)
}

@Composable
private fun Avatar(name: String) {
    Box(
        modifier = Modifier.size(40.dp).background(WdfColors.SurfaceStrong, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(initials(name), style = MaterialTheme.typography.labelMedium, color = WdfColors.Ink)
    }
}

@Composable
private fun RolePill(role: String) {
    Text(
        role.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = WdfColors.Primary,
        modifier = Modifier
            .clip(WdfShapes.Full)
            .background(WdfColors.PrimarySoft)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}
