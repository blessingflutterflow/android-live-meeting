package church.wdf.nosipho.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import church.wdf.nosipho.MainActivity
import church.wdf.nosipho.R

/**
 * Keeps the app process alive while a meeting is in progress so LiveKit audio
 * survives a screen-lock or the member switching apps for the length of a
 * two-hour meeting — the single biggest Android-specific risk in handover.md §8.
 *
 * It doesn't own the connection: the [io.livekit.android.room.Room] created by
 * RoomScope keeps playing as long as the process isn't killed, and a
 * mediaPlayback foreground service is what stops Android from killing it in the
 * background. Started when the room opens, stopped when the member leaves.
 */
class MeetingAudioService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val title = intent?.getStringExtra(EXTRA_TITLE) ?: "WDF Live meeting"
        val notification = buildNotification(title)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(NOTIF_ID, notification)
        }
        // Don't resurrect a room-less service if the process is killed.
        return START_NOT_STICKY
    }

    private fun buildNotification(title: String): Notification {
        ensureChannel()
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText("You're in a live meeting — tap to return")
            .setSmallIcon(R.mipmap.ic_launcher_monochrome)
            .setContentIntent(openApp)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                manager.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID,
                        "Live meetings",
                        NotificationManager.IMPORTANCE_LOW,
                    ).apply { description = "Keeps meeting audio playing in the background" },
                )
            }
        }
    }

    companion object {
        private const val CHANNEL_ID = "meeting_audio"
        private const val NOTIF_ID = 42
        private const val EXTRA_TITLE = "title"

        fun start(context: Context, meetingTitle: String) {
            val intent = Intent(context, MeetingAudioService::class.java).putExtra(EXTRA_TITLE, meetingTitle)
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, MeetingAudioService::class.java))
        }
    }
}
