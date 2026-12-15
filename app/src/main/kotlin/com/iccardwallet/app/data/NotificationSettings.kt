package com.iccardwallet.app.data

import android.content.Context
import com.iccardwallet.app.notifications.RescanReminderLogic

data class NotificationSettings(
    val autoSaveOnKnownCardScan: Boolean = true,
    val rescanReminderEnabled: Boolean = false,
    val rescanReminderIntervalHours: Int = 24,
    val ignoredUpdateTag: String? = null,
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
            autoSaveOnKnownCardScan = prefs.getBoolean(KEY_AUTO_SAVE, true),
            rescanReminderEnabled = prefs.getBoolean(KEY_RESCAN_REMINDER_ENABLED, false),
            rescanReminderIntervalHours = RescanReminderLogic.clampReminderHours(rawHours),
            ignoredUpdateTag = prefs.getString(KEY_IGNORED_UPDATE_TAG, null)?.takeIf { it.isNotBlank() },
        )
    }

    override fun save(settings: NotificationSettings) {
        prefs.edit()
            .putBoolean(KEY_AUTO_SAVE, settings.autoSaveOnKnownCardScan)
            .putBoolean(KEY_RESCAN_REMINDER_ENABLED, settings.rescanReminderEnabled)
            .putInt(
                KEY_RESCAN_REMINDER_HOURS,
                RescanReminderLogic.clampReminderHours(settings.rescanReminderIntervalHours),
            )
            .putString(KEY_IGNORED_UPDATE_TAG, settings.ignoredUpdateTag)
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "ic_card_wallet_prefs"
        const val KEY_AUTO_SAVE = "auto_save_known_card"
        const val KEY_RESCAN_REMINDER_ENABLED = "rescan_reminder_enabled"
        const val KEY_RESCAN_REMINDER_HOURS = "rescan_reminder_hours"
        const val KEY_IGNORED_UPDATE_TAG = "ignored_update_tag"
    }
}
