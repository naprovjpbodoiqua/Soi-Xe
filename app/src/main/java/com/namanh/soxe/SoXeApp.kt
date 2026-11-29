package com.namanh.soxe

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.namanh.soxe.worker.ReminderWorker
import org.osmdroid.config.Configuration
import java.io.File
import java.util.concurrent.TimeUnit

class SoXeApp : Application() {
    override fun onCreate() {
        super.onCreate()

        // Configure osmdroid tile cache on disk for instant map loading
        val osmConfig = Configuration.getInstance()
        osmConfig.userAgentValue = packageName
        val basePath = File(cacheDir, "osmdroid").apply { if (!exists()) mkdirs() }
        val tileCache = File(basePath, "tiles").apply { if (!exists()) mkdirs() }
        osmConfig.osmdroidBasePath = basePath
        osmConfig.osmdroidTileCache = tileCache

        val request = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "daily_car_reminder_check",
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
