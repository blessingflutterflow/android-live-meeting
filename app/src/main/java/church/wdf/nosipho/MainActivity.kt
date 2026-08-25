package church.wdf.nosipho

import android.app.PictureInPictureParams
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import church.wdf.nosipho.ui.WdfApp
import church.wdf.nosipho.ui.theme.WdfColors
import church.wdf.nosipho.ui.theme.WdfLiveTheme

/** True while the activity is showing in a Picture-in-Picture window. */
val LocalIsInPip = compositionLocalOf { false }

class MainActivity : ComponentActivity() {

    private var isInPip by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as WdfApplication
        setContent {
            CompositionLocalProvider(LocalIsInPip provides isInPip) {
                WdfLiveTheme {
                    Surface(modifier = Modifier.fillMaxSize(), color = WdfColors.Canvas) {
                        WdfApp(app.authRepository, app.meetingsRepository, app.roomSessionHolder, app.appScope)
                    }
                }
            }
        }
    }

    /**
     * Leaving the app (home / recents) while a meeting is active shrinks it to a
     * floating window instead of stopping it, like Zoom — the meeting keeps
     * playing in the corner. Only when actually in a room; otherwise normal exit.
     */
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val app = application as WdfApplication
        val inMeeting = app.roomSessionHolder.active.value != null
        if (inMeeting &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
        ) {
            runCatching {
                enterPictureInPictureMode(
                    PictureInPictureParams.Builder()
                        .setAspectRatio(Rational(9, 16))
                        .build(),
                )
            }
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPip = isInPictureInPictureMode
    }
}
