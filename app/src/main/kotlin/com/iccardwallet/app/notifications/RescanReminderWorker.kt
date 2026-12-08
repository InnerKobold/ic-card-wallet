package com.iccardwallet.app.notifications

import android.Manifest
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
import com.iccardwallet.app.MainActivity
import com.iccardwallet.app.R
import com.iccardwallet.app.data.JsonFileCardStorage
import java.io.File

class RescanReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        if (!hasPermission()) return Result.success()

        val cards = JsonFileCardStorage(File(applicationContext.filesDir, "saved_ic_cards.json")).loadCards()
        val message = RescanReminderLogic.buildRescanReminderMessage(cards)

        ensureReminderChannel()
        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AndroidIcCardNotifier.EXTRA_OPEN_SCAN, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            REMINDER_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(applicationContext, AndroidIcCardNotifier.CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_ic_card)
            .setContentTitle(message.title)
            .setContentText(message.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message.body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(applicationContext).notify(REMINDER_NOTIFICATION_ID, notification)
        }
        return Result.success()
    }

    private fun hasPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun ensureReminderChannel() {
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val channel = NotificationChannel(
            AndroidIcCardNotifier.CHANNEL_REMINDERS,
            "Rescan Reminders",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Periodic reminders to tap your Japanese IC card and sync recent trips."
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        private const val REMINDER_NOTIFICATION_ID = 9101
        private const val REMINDER_REQUEST_CODE = 9102
    }
}
