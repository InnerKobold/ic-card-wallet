package com.iccardwallet.app.notifications

import com.iccardwallet.app.model.SavedIcCard
import java.text.NumberFormat
import java.util.Locale

data class RescanReminderMessage(
    val title: String,
    val body: String,
)

object RescanReminderLogic {
    const val MIN_INTERVAL_HOURS = 1
    const val MAX_INTERVAL_HOURS = 168

    val PRESET_INTERVAL_HOURS: List<Int> = listOf(6, 12, 24, 48, 72, 168)

    fun clampReminderHours(hours: Int): Int = hours.coerceIn(MIN_INTERVAL_HOURS, MAX_INTERVAL_HOURS)

    fun formatReminderInterval(hours: Int): String {
        val clamped = clampReminderHours(hours)
        return when {
            clamped == 1 -> "Every hour"
            clamped == 24 -> "Daily"
            clamped == 168 -> "Weekly"
            clamped % 24 == 0 -> "Every ${clamped / 24} days"
            else -> "Every $clamped hours"
        }
    }

    fun formatPresetShortLabel(hours: Int): String = when (hours) {
        24 -> "Daily"
        168 -> "Weekly"
        else if (hours % 24 == 0) -> "${hours / 24}d"
        else -> "${hours}h"
    }

    fun buildRescanReminderMessage(
        cards: List<SavedIcCard>,
        nowMillis: Long = System.currentTimeMillis(),
    ): RescanReminderMessage {
        if (cards.isEmpty()) {
            return RescanReminderMessage(
                title = "Scan your Japanese IC card",
                body = "Tap your Suica, PASMO, or ICOCA to save its balance and trip history.",
            )
        }

        if (cards.size == 1) {
            val card = cards.first()
            val rel = formatRelativeTimeForNotification(card.lastScannedAtEpochMillis, nowMillis)
            val balanceText = formatYenPlain(card.balanceYen)
            return RescanReminderMessage(
                title = "Scan ${card.nickname} to update balance",
                body = "Last scanned $rel ($balanceText). Tap to log recent trips.",
            )
        }

        val oldest = cards.minByOrNull { it.lastScannedAtEpochMillis } ?: cards.first()
        val rel = formatRelativeTimeForNotification(oldest.lastScannedAtEpochMillis, nowMillis)
        return RescanReminderMessage(
            title = "Time to scan your IC cards",
            body = "${cards.size} saved cards • ${oldest.nickname} last scanned $rel. Tap to update balances.",
        )
    }

    private fun formatYenPlain(amount: Int): String {
        val formatter = NumberFormat.getIntegerInstance(Locale.US)
        return "¥${formatter.format(amount)}"
    }

    private fun formatRelativeTimeForNotification(epochMillis: Long, nowMillis: Long): String {
        if (epochMillis <= 0L) return "a while ago"
        val diffSeconds = ((nowMillis - epochMillis) / 1000L).coerceAtLeast(0L)
        return when {
            diffSeconds < 60L -> "just now"
            diffSeconds < 3600L -> "${diffSeconds / 60L}m ago"
            diffSeconds < 86400L -> "${diffSeconds / 3600L}h ago"
            else -> "${diffSeconds / 86400L}d ago"
        }
    }
}
