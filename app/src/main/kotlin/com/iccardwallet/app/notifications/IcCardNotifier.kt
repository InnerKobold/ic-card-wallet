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
import com.iccardwallet.app.MainActivity
import com.iccardwallet.app.R
import com.iccardwallet.app.model.SavedIcCard

interface CardAlertNotifier {
    fun sendTestRescanReminder(cards: List<SavedIcCard>): Boolean
}

class NoOpCardAlertNotifier : CardAlertNotifier {
    override fun sendTestRescanReminder(cards: List<SavedIcCard>): Boolean = true
}

class AndroidIcCardNotifier(private val context: Context) : CardAlertNotifier {

    private val appContext = context.applicationContext

    init {
        ensureChannels()
    }

    override fun sendTestRescanReminder(cards: List<SavedIcCard>): Boolean {
        if (!hasNotificationPermission()) return false
        ensureChannels()

        val message = RescanReminderLogic.buildRescanReminderMessage(cards)
        val manager = NotificationManagerCompat.from(appContext)
        val builder = NotificationCompat.Builder(appContext, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_ic_card)
            .setContentTitle(message.title)
            .setContentText(message.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message.body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(createOpenScanPendingIntent())

        return safeNotify(manager, TEST_REMINDER_ID, builder)
    }

    private fun safeNotify(
        manager: NotificationManagerCompat,
        id: Int,
        builder: NotificationCompat.Builder,
    ): Boolean {
        return try {
            manager.notify(id, builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }

    private fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun createOpenScanPendingIntent(): PendingIntent {
        val intent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_SCAN, true)
        }
        return PendingIntent.getActivity(
            appContext,
            2002,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun ensureChannels() {
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val reminderChannel = NotificationChannel(
            CHANNEL_REMINDERS,
            "Rescan Reminders",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Periodic reminders to tap your Japanese IC card and sync recent trips."
        }

        manager.createNotificationChannel(reminderChannel)
    }

    companion object {
        const val CHANNEL_REMINDERS = "ic_reminders"
        const val EXTRA_CARD_IDM = "extra_card_idm"
        const val EXTRA_OPEN_SCAN = "extra_open_scan"
        private const val TEST_REMINDER_ID = 9002
    }
}
