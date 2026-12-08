package com.iccardwallet.app.data

import android.content.Context
import com.iccardwallet.app.notifications.RescanReminderLogic

data class NotificationSettings(
    val transactionAlertsEnabled: Boolean = true,
    val autoSaveOnKnownCardScan: Boolean = true,
    val lowBalanceAlertsEnabled: Boolean = true,
    val lowBalanceThresholdYen: Int = 500,
    val rescanReminderEnabled: Boolean = false,
    val rescanReminderIntervalHours: Int = 24,
)

interface NotificationSettingsStore {
    fun load(): NotificationSettings
    fun save(settings: NotificationSettings)
}

class InMemoryNotificationSettingsStore(
    initial: NotificationSettings = NotificationSettings(),
) : NotificationSettingsStore {
    private var current = initial
    override fun load(): NotificationSettings = current
    override fun save(settings: NotificationSettings) {
        current = settings
    }
}

class SharedPrefsNotificationSettingsStore(context: Context) : NotificationSettingsStore {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun load(): NotificationSettings {
        val rawHours = prefs.getInt(KEY_RESCAN_REMINDER_HOURS, 24)
        return NotificationSettings(
            transactionAlertsEnabled = prefs.getBoolean(KEY_TX_ALERTS, true),
            autoSaveOnKnownCardScan = prefs.getBoolean(KEY_AUTO_SAVE, true),
            lowBalanceAlertsEnabled = prefs.getBoolean(KEY_LOW_BALANCE_ALERTS, true),
            lowBalanceThresholdYen = prefs.getInt(KEY_LOW_BALANCE_THRESHOLD, 500),
            rescanReminderEnabled = prefs.getBoolean(KEY_RESCAN_REMINDER_ENABLED, false),
            rescanReminderIntervalHours = RescanReminderLogic.clampReminderHours(rawHours),
        )
    }

    override fun save(settings: NotificationSettings) {
        prefs.edit()
            .putBoolean(KEY_TX_ALERTS, settings.transactionAlertsEnabled)
            .putBoolean(KEY_AUTO_SAVE, settings.autoSaveOnKnownCardScan)
            .putBoolean(KEY_LOW_BALANCE_ALERTS, settings.lowBalanceAlertsEnabled)
            .putInt(KEY_LOW_BALANCE_THRESHOLD, settings.lowBalanceThresholdYen)
            .putBoolean(KEY_RESCAN_REMINDER_ENABLED, settings.rescanReminderEnabled)
            .putInt(
                KEY_RESCAN_REMINDER_HOURS,
                RescanReminderLogic.clampReminderHours(settings.rescanReminderIntervalHours),
            )
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "ic_card_wallet_prefs"
        const val KEY_TX_ALERTS = "tx_alerts_enabled"
        const val KEY_AUTO_SAVE = "auto_save_known_card"
        const val KEY_LOW_BALANCE_ALERTS = "low_balance_alerts_enabled"
        const val KEY_LOW_BALANCE_THRESHOLD = "low_balance_threshold_yen"
        const val KEY_RESCAN_REMINDER_ENABLED = "rescan_reminder_enabled"
        const val KEY_RESCAN_REMINDER_HOURS = "rescan_reminder_hours"
    }
}
