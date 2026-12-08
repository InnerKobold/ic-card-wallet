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
    fun notifyPlan(plan: NotificationPlan): Int
    fun sendTestTransactionAlert(): Boolean
    fun sendTestRescanReminder(cards: List<SavedIcCard>): Boolean
}

class NoOpCardAlertNotifier : CardAlertNotifier {
    override fun notifyPlan(plan: NotificationPlan): Int = 0
    override fun sendTestTransactionAlert(): Boolean = true
    override fun sendTestRescanReminder(cards: List<SavedIcCard>): Boolean = true
}

class AndroidIcCardNotifier(private val context: Context) : CardAlertNotifier {

    private val appContext = context.applicationContext

    init {
        ensureChannels()
    }

    override fun notifyPlan(plan: NotificationPlan): Int {
        if (plan.isEmpty || !hasNotificationPermission()) return 0
        ensureChannels()

        val manager = NotificationManagerCompat.from(appContext)
        val contentIntent = createCardPendingIntent(plan.cardIdmHex)
        var postedCount = 0

        plan.messages.forEach { message ->
            val channelId = when (message.channel) {
                AlertChannel.TRANSACTIONS -> CHANNEL_TRANSACTIONS
                AlertChannel.LOW_BALANCE -> CHANNEL_LOW_BALANCE
            }
            val builder = NotificationCompat.Builder(appContext, channelId)
                .setSmallIcon(R.drawable.ic_stat_ic_card)
                .setContentTitle(message.title)
                .setContentText(message.body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message.body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setAutoCancel(true)
                .setContentIntent(contentIntent)

            if (message.channel == AlertChannel.TRANSACTIONS && plan.summaryMessage != null) {
                builder.setGroup(plan.groupKey)
            }

            val notificationId = "${plan.cardIdmHex}_${message.idSuffix}".hashCode()
            if (safeNotify(manager, notificationId, builder)) {
                postedCount++
            }
        }

        plan.summaryMessage?.let { summary ->
            val inboxStyle = NotificationCompat.InboxStyle()
                .setBigContentTitle(summary.title)
                .setSummaryText(summary.body)
            summary.inboxLines.forEach { inboxStyle.addLine(it) }

            val summaryBuilder = NotificationCompat.Builder(appContext, CHANNEL_TRANSACTIONS)
                .setSmallIcon(R.drawable.ic_stat_ic_card)
                .setContentTitle(summary.title)
                .setContentText(summary.body)
                .setStyle(inboxStyle)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setGroup(plan.groupKey)
                .setGroupSummary(true)
                .setAutoCancel(true)
                .setContentIntent(contentIntent)

            val summaryId = "${plan.cardIdmHex}_summary".hashCode()
            safeNotify(manager, summaryId, summaryBuilder)
        }

        return postedCount
    }

    override fun sendTestTransactionAlert(): Boolean {
        if (!hasNotificationPermission()) return false
        ensureChannels()

        val manager = NotificationManagerCompat.from(appContext)
        val builder = NotificationCompat.Builder(appContext, CHANNEL_TRANSACTIONS)
            .setSmallIcon(R.drawable.ic_stat_ic_card)
            .setContentTitle("Tokyo Suica • -¥210")
            .setContentText("Train Fare · Tokyo -> Shinjuku • Balance ¥2,630")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Train Fare · Tokyo -> Shinjuku • Balance ¥2,630")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(createCardPendingIntent(null))

        return safeNotify(manager, TEST_NOTIFICATION_ID, builder)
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

    private fun createCardPendingIntent(cardIdmHex: String?): PendingIntent {
        val intent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (!cardIdmHex.isNullOrBlank()) {
                putExtra(EXTRA_CARD_IDM, cardIdmHex)
            }
        }
        val requestCode = cardIdmHex?.hashCode() ?: 1001
        return PendingIntent.getActivity(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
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

        val txChannel = NotificationChannel(
            CHANNEL_TRANSACTIONS,
            "Card Activity",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Bank-style alerts for rides, purchases, and top-ups detected when you scan an IC card."
        }

        val lowBalanceChannel = NotificationChannel(
            CHANNEL_LOW_BALANCE,
            "Low Balance Alerts",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Warns when a scanned IC card drops below your chosen balance threshold."
        }

        val reminderChannel = NotificationChannel(
            CHANNEL_REMINDERS,
            "Rescan Reminders",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Periodic reminders to tap your Japanese IC card and sync recent trips."
        }

        manager.createNotificationChannel(txChannel)
        manager.createNotificationChannel(lowBalanceChannel)
        manager.createNotificationChannel(reminderChannel)
    }

    companion object {
        const val CHANNEL_TRANSACTIONS = "ic_transactions"
        const val CHANNEL_LOW_BALANCE = "ic_low_balance"
        const val CHANNEL_REMINDERS = "ic_reminders"
        const val EXTRA_CARD_IDM = "extra_card_idm"
        const val EXTRA_OPEN_SCAN = "extra_open_scan"
        private const val TEST_NOTIFICATION_ID = 9001
        private const val TEST_REMINDER_ID = 9002
    }
}
