package com.tasp.keyboard.clipboard

import android.app.PendingIntent
import android.app.Service
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.tasp.keyboard.TaspApplication
import com.tasp.keyboard.pairing.PairingManager
import com.tasp.keyboard.transport.DraftSyncStore
import com.tasp.keyboard.transport.TransportManager
import com.tasp.keyboard.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class ClipboardSyncService : Service() {

    private val serviceJob: Job = SupervisorJob()
    private val serviceScope = CoroutineScope(serviceJob)

    private lateinit var clipboardManager: ClipboardManager
    private lateinit var transportManager: TransportManager

    private lateinit var clipboardHistory: ClipboardHistoryStore
    private val clipboardListener = ClipboardManager.OnPrimaryClipChangedListener {
        onLocalClipboardChanged()
    }

    override fun onCreate() {
        runningHint = true
        super.onCreate()
        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboardManager.addPrimaryClipChangedListener(clipboardListener)
        clipboardHistory = ClipboardHistoryStore.load(applicationContext)
        transportManager = TransportManager(applicationContext, PairingManager(applicationContext))
        serviceScope.launch {
            DraftSyncStore.outgoingDraftRequests.collect { text ->
                if (text != null) transportManager.onLocalDraftChanged(text)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            startForeground(NOTIFICATION_ID, buildNotification())
        } catch (e: Exception) {
            // OS refused to promote us to foreground (background-start limits).
            android.util.Log.w("ClipboardSyncService", "startForeground refused: ${e.javaClass.simpleName}")
            stopSelf()
            return START_NOT_STICKY
        }

        transportManager.start()
        return START_STICKY
    }

    // Android 15+ caps dataSync foreground services at ~6h per day and calls this.
    // Not stopping within a few seconds crashes the app with
    // ForegroundServiceDidNotStopInTimeException. Stop cleanly; the watchdog
    // worker (SyncWatchdogWorker) can bring the service back later.
    override fun onTimeout(startId: Int, fgsType: Int) {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf(startId)
    }

    override fun onTimeout(startId: Int) {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf(startId)
    }

    override fun onTaskRemoved(rootIntent: Intent?) {

        val restartIntent = Intent(applicationContext, ClipboardSyncService::class.java).apply {
            setPackage(packageName)
        }
        val restartPendingIntent = PendingIntent.getService(
            applicationContext,
            1,
            restartIntent,
            PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
        // Use setWindow instead of setExactAndAllowWhileIdle — works on all Android versions
        // without requiring SCHEDULE_EXACT_ALARM permission (API 31+). SyncWatchdogWorker
        // also runs every 15 minutes as a fallback, so a slightly imprecise restart is fine.
        alarmManager.setWindow(
            android.app.AlarmManager.ELAPSED_REALTIME,
            android.os.SystemClock.elapsedRealtime() + 500,
            500, // window length in ms
            restartPendingIntent
        )
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        runningHint = false
        clipboardManager.removePrimaryClipChangedListener(clipboardListener)
        transportManager.stop()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun onLocalClipboardChanged() {
        val clip = clipboardManager.primaryClip ?: return
        if (clip.itemCount == 0) return
        val text = clip.getItemAt(0).coerceToText(this)?.toString() ?: return
        if (text.isBlank()) return
        transportManager.onLocalClipboardChanged(text)
        com.tasp.keyboard.sync.SyncStatusStore.markOutbound(applicationContext)
        com.tasp.keyboard.otp.OtpDetector.rememberFromClipboard(text)

        clipboardHistory.add(text)
        serviceScope.launch(Dispatchers.IO) { clipboardHistory.persistNow() }
    }

    private fun buildNotification() =
        NotificationCompat.Builder(this, TaspApplication.CLIPBOARD_SYNC_CHANNEL_ID)
            .setContentTitle("TASP Sync Clipboard")
            .setContentText("Hero vault live · copy here, paste on paired devices")
            .setSmallIcon(android.R.drawable.ic_menu_share)
            .setOngoing(true)
            .setContentIntent(
                PendingIntent.getActivity(
                    this,
                    0,
                    Intent(this, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE
                )
            )
            .build()

    companion object {
        @Volatile private var runningHint = false
        fun isRunningHint(): Boolean = runningHint

        private const val NOTIFICATION_ID = 42

        /**
         * Returns false instead of crashing when the OS refuses a foreground-service
         * start (Android 12+ background limits, Android 15 boot-time dataSync ban).
         */
        fun start(context: Context): Boolean = try {
            val intent = Intent(context, ClipboardSyncService::class.java)
            ContextCompat.startForegroundService(context, intent)
            true
        } catch (e: Exception) {
            android.util.Log.w("ClipboardSyncService", "Foreground start refused: ${e.javaClass.simpleName}")
            false
        }
    }
}
