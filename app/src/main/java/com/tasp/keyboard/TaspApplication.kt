package com.tasp.keyboard

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.tasp.keyboard.data.SchemaMigrator
import com.tasp.keyboard.layout.Languages
import com.tasp.keyboard.suggest.LanguageDictionaryCache
import com.tasp.keyboard.suggest.PredictionService
import com.tasp.keyboard.theme.TaspPreferences
import java.util.concurrent.Executors

class TaspApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        SchemaMigrator.run(this)
        createNotificationChannel()
        val app = applicationContext
        // High-priority warm: prefs + dict + geometry path so first IME open is cheap
        background.execute {
            runCatching {
                TaspPreferences.isHapticsEnabled(app)
                TaspPreferences.isNumberRowEnabled(app)
                TaspPreferences.languageId(app)
                val langId = TaspPreferences.languageId(app)
                Languages.byId(langId, app)
                LanguageDictionaryCache.warmPair(app, langId)
                PredictionService.warmUp(app)
                com.tasp.keyboard.ai.MicroLm.warmUp(app)
                // Prime clipboard singleton off UI
                com.tasp.keyboard.clipboard.ClipboardHistoryStore.load(app)
                // Precompute geometry for current screen width (letters + number row)
                val dm = app.resources.displayMetrics
                val w = dm.widthPixels.coerceAtLeast(1)
                val h = (w * 0.46f).toInt().coerceAtLeast(1)
                val lang = Languages.byId(langId, app)
                com.tasp.keyboard.ime.KeyGeometry.compute(
                    com.tasp.keyboard.layout.KeyboardMode.LETTERS,
                    w,
                    h,
                    lang,
                    TaspPreferences.isNumberRowEnabled(app)
                )
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CLIPBOARD_SYNC_CHANNEL_ID,
                "Clipboard sync",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps cross-device clipboard sync running"
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CLIPBOARD_SYNC_CHANNEL_ID = "tasp_clipboard_sync"
        private val background = Executors.newSingleThreadExecutor { r ->
            Thread(r, "tasp-app-warm").apply { isDaemon = true; priority = Thread.NORM_PRIORITY }
        }
    }
}
