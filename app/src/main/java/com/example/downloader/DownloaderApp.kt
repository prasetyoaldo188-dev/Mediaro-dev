package com.example.downloader

import android.app.Application
import android.util.Log
import androidx.work.Configuration
import androidx.work.WorkManager

class DownloaderApp : Application(), Configuration.Provider {

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(Log.INFO)
            .build()

    override fun onCreate() {
        super.onCreate()
        try {
            // Pastikan WorkManager terinisialisasi lebih awal
            WorkManager.initialize(this, workManagerConfiguration)
        } catch (e: IllegalStateException) {
            // WorkManager sudah diinisialisasi oleh auto-init — aman
            Log.d("DownloaderApp", "WorkManager already initialized")
        } catch (t: Throwable) {
            Log.e("DownloaderApp", "WorkManager init failed", t)
        }
    }
}
