package church.wdf.nosipho.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import church.wdf.nosipho.data.AuthRepository
import church.wdf.nosipho.data.AuthState
import church.wdf.nosipho.data.MeetingsRepository
import church.wdf.nosipho.data.RoomSessionHolder
import church.wdf.nosipho.ui.screens.AuthScreen
import church.wdf.nosipho.ui.screens.MeetingsScreen
import church.wdf.nosipho.ui.screens.RoomScreen
import church.wdf.nosipho.ui.theme.WdfColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * One NavController for the app's whole lifetime — not recreated per auth
 * state. A prior version rebuilt the entire NavHost on every [AuthState]
 * change, which orphaned the "meetings" back-stack entry's ViewModelStore
 * instead of clearing it: MeetingsViewModel's 45s poll loop kept running
 * (and hitting the API with no valid token) minutes after sign-out — caught
 * by watching real logcat traffic post-logout, not by reading the code.
 *
 * Auth transitions now go through explicit `navigate(..., popUpTo(0))` calls,
 * which pop the old back-stack entries and actually clear their ViewModels.
 */
@Composable
fun WdfApp(
    authRepository: AuthRepository,
    meetingsRepository: MeetingsRepository,
    roomSessionHolder: RoomSessionHolder,
    appScope: CoroutineScope,
) {
    val navController = rememberNavController()
    val authState by authRepository.state.collectAsState()

    // Keep the branded splash up for a minimum beat even when auth resolves
    // instantly (fresh token → /me returns in <100ms), so the splash is actually
    // seen rather than flashing past behind the system icon-splash. Only the very
    // first transition off "loading" is gated; later auth changes are immediate.
    var splashMinElapsed by remember { mutableStateOf(false) }
    var didInitialNav by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(1200)
        splashMinElapsed = true
    }

    LaunchedEffect(authState, splashMinElapsed) {
        val target = when (authState) {
            AuthState.Loading -> return@LaunchedEffect // still bootstrapping — stay on splash
            AuthState.SignedOut -> "auth"
            is AuthState.SignedIn -> "meetings"
        }
        if (!didInitialNav && !splashMinElapsed) return@LaunchedEffect // hold the splash a moment longer
        didInitialNav = true
        navController.navigate(target) {
            popUpTo(0) { inclusive = true }
            launchSingleTop = true
        }
    }

    NavHost(navController = navController, startDestination = "loading") {
        composable("loading") { SplashScreen() }

        composable("auth") { AuthScreen(authRepository) }

        composable("meetings") {
            val state = authState
            if (state is AuthState.SignedIn) {
                MeetingsScreen(
                    meetingsRepository = meetingsRepository,
                    authRepository = authRepository,
                    roomSessionHolder = roomSessionHolder,
                    user = state.user,
                    onJoined = { navController.navigate("room") },
                )
            }
        }

        composable("room") {
            // Captured once, NOT observed — clearing the holder on leave must not
            // recompose this into a null state and fire a second popBackStack
            // (that double-pop popped past "meetings" into a blank screen).
            val current = remember { roomSessionHolder.active.value }
            if (current == null) {
                // Reached with no active session (e.g. process restored here) — bounce back.
                LaunchedEffect(Unit) { navController.popBackStack() }
            } else {
                RoomScreen(
                    join = current,
                    meetingsRepository = meetingsRepository,
                    onExit = { callLeave ->
                        // callLeave=false for the DUPLICATE_IDENTITY case: the new
                        // device owns the session now, so marking attendance left
                        // would wrongly empty the room for everyone (ANDROID-PARITY §1).
                        // Otherwise fire /leave on the app scope so it survives this
                        // composable leaving composition; then pop exactly once.
                        if (callLeave) {
                            appScope.launch { runCatching { meetingsRepository.leave(current.meeting.id) } }
                        }
                        roomSessionHolder.clear()
                        navController.popBackStack()
                    },
                )
            }
        }
    }
}

/**
 * App-drawn splash shown during the auth bootstrap ([AuthState.Loading]).
 *
 * On Android 12+ the OS splash can only be a solid colour + centred icon (the
 * brief WDF-globe flash); a full-bleed illustration must be drawn by the app.
 * This is that illustration. Fit (not Crop) keeps the whole design visible on
 * every aspect ratio — the letterbox bars are white, matching the image's own
 * white background, so they're invisible. A small brand-red spinner sits near
 * the bottom so a slow refresh never looks frozen.
 */
@Composable
private fun SplashScreen() {
    androidx.compose.foundation.layout.Box(
        modifier = Modifier.fillMaxSize().background(WdfColors.Canvas),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(church.wdf.nosipho.R.drawable.splash),
            contentDescription = null,
            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
        androidx.compose.foundation.layout.Box(
            modifier = Modifier.fillMaxSize().padding(bottom = 48.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            CircularProgressIndicator(
                color = WdfColors.Primary,
                strokeWidth = 3.dp,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}
