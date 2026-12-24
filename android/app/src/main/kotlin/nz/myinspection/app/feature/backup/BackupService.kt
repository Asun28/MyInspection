package nz.myinspection.app.feature.backup

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import nz.myinspection.app.MainActivity

/** Tells Android that a backup runs, so that it keeps the process when the user leaves the app. The backup runs outside of this service, which knows nothing of it. */
class BackupService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Android can start the service again in a new process, if the one with the work ended before this call.
        // With startId, this stops nothing that a later start asked for.
        if (working) try { startForeground(NOTIFICATION_ID, notification()) } catch (_: RuntimeException) { stopSelf(startId) } else stopSelf(startId)
        return START_NOT_STICKY
    }

    private fun notification(): Notification {
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(CHANNEL_ID, BackupTexts.NOTIFICATION_CHANNEL, NotificationManager.IMPORTANCE_LOW))
        val open = Intent(this, MainActivity::class.java).setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_sync).setContentTitle(BackupTexts.NOTIFICATION).setProgress(0, 0, true)
            .setContentIntent(PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE)).build()
    }

    /** Android 15 and later: the six hours of this type are over. A service that stays would end the app. */
    override fun onTimeout(startId: Int, fgsType: Int) {
        Log.i("BackupService", "The time of the service is over.")
        stopSelf()
    }

    companion object {
        private const val CHANNEL_ID = "backups"
        private const val NOTIFICATION_ID = 1
        private const val LIMIT_MS = 6 * 60 * 60 * 1000L
        @Volatile private var working = false

        /** Runs [work], one at a time and not on the main thread, and asks Android to keep the process and the processor awake until it ends. The app must be on the screen when this starts. */
        fun during(context: Context, work: () -> Unit) {
            var awake: PowerManager.WakeLock? = null
            between(listOf({ working = true }, {
                awake = context.getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MyInspection:backup")
                    .apply { setReferenceCounted(false); acquire(LIMIT_MS) }
            }, { context.startService(Intent(context, BackupService::class.java)) }),
                listOf({ working = false }, { context.stopService(Intent(context, BackupService::class.java)) }, { awake?.release() }), work)
        }

        /** Runs [work] between all of [before] and all of [after]. Only a failure of [work] comes out. */
        internal fun between(before: List<() -> Unit>, after: List<() -> Unit>, work: () -> Unit) {
            fun each(steps: List<() -> Unit>) = steps.forEach { step -> try { step() } catch (_: RuntimeException) {} }
            each(before)
            try { work() } finally { each(after) }
        }
    }
}
