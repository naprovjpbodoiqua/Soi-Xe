package com.namanh.soxe.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.namanh.soxe.MainActivity
import com.namanh.soxe.data.AppDatabase
import com.namanh.soxe.data.ReminderType
import com.namanh.soxe.data.SettingsStore
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val dao = AppDatabase.getInstance(applicationContext).appDao()
        val settings = SettingsStore(applicationContext).settingsFlow.first()
        val reminders = dao.getAllReminders()

        val now = System.currentTimeMillis()
        val dueList = reminders.filter { r ->
            val kmDue = (r.type != ReminderType.DATE) &&
                r.nextOdometer != null &&
                (r.nextOdometer - settings.currentOdometer) <= 300L

            val daysRemaining = r.nextDateMillis?.let {
                TimeUnit.MILLISECONDS.toDays(it - now)
            }
            val dateDue = (r.type != ReminderType.ODOMETER) &&
                daysRemaining != null &&
                daysRemaining <= 14L

            kmDue || dateDue
        }

        if (dueList.isNotEmpty()) {
            sendNotification(
                title = "Nhắc lịch xe ${settings.carName}",
                body = dueList.joinToString(" • ") { it.title }
            )
        }

        return Result.success()
    }

    private fun sendNotification(title: String, body: String) {
        val channelId = "soxe_reminders"
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Nhắc lịch bảo dưỡng & đăng kiểm",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            manager.createNotificationChannel(channel)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pending = PendingIntent.getActivity(
            applicationContext,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(applicationContext).notify(1001, notification)
    }
}
