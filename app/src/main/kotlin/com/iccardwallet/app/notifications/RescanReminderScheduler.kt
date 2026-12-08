package com.iccardwallet.app.notifications

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.iccardwallet.app.data.NotificationSettings
import java.util.concurrent.TimeUnit

interface ReminderScheduler {
    fun syncSchedule(settings: NotificationSettings)
}

class NoOpReminderScheduler : ReminderScheduler {
    override fun syncSchedule(settings: NotificationSettings) = Unit
}

class WorkManagerReminderScheduler(context: Context) : ReminderScheduler {
    private val workManager = WorkManager.getInstance(context.applicationContext)

    override fun syncSchedule(settings: NotificationSettings) {
        if (settings.rescanReminderEnabled) {
            val hours = RescanReminderLogic.clampReminderHours(settings.rescanReminderIntervalHours).toLong()
            val request = PeriodicWorkRequestBuilder<RescanReminderWorker>(hours, TimeUnit.HOURS)
                .build()
            workManager.enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request,
            )
        } else {
            workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
        }
    }

    companion object {
        const val UNIQUE_WORK_NAME = "ic_card_rescan_reminder"
    }
}
