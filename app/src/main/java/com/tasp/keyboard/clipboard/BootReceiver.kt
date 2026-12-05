package com.tasp.keyboard.clipboard

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.tasp.keyboard.theme.TaspPreferences

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            "android.intent.action.MY_PACKAGE_REPLACED" -> {
                if (!TaspPreferences.isAutoStartEnabled(context)) return
                // On Android 15+ a dataSync FGS may not start from BOOT_COMPLETED.
                // start() returns false instead of crashing; the periodic watchdog
                // then restarts sync once the app is in an allowed state.
                if (!ClipboardSyncService.start(context)) {
                    SyncWatchdogWorker.schedule(context)
                }
            }
        }
    }
}
