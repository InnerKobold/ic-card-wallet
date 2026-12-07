package com.iccardwallet.app.ui.components

import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val displayDateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)
private val dateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy • HH:mm", Locale.US)

fun formatYen(amount: Int): String {
    val formatter = NumberFormat.getIntegerInstance(Locale.US)
    return "¥${formatter.format(amount)}"
}

fun formatSignedYen(delta: Int): String {
    val formatter = NumberFormat.getIntegerInstance(Locale.US)
    return when {
        delta > 0 -> "+¥${formatter.format(delta)}"
        delta < 0 -> "-¥${formatter.format(-delta)}"
        else -> "¥0"
    }
}

fun formatIsoDate(dateIso: String): String {
    return runCatching {
        LocalDate.parse(dateIso).format(displayDateFormatter)
    }.getOrDefault(dateIso)
}

fun formatScanTimestamp(epochMillis: Long): String {
    if (epochMillis <= 0L) return "Never"
    return runCatching {
        Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .format(dateTimeFormatter)
    }.getOrDefault("Recently")
}

fun formatRelativeScan(epochMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
    if (epochMillis <= 0L) return "Not scanned"
    val diffSeconds = ((nowMillis - epochMillis) / 1000L).coerceAtLeast(0L)
    return when {
        diffSeconds < 60L -> "Just now"
        diffSeconds < 3600L -> "${diffSeconds / 60L}m ago"
        diffSeconds < 86400L -> "${diffSeconds / 3600L}h ago"
        diffSeconds < 604800L -> "${diffSeconds / 86400L}d ago"
        else -> formatScanTimestamp(epochMillis)
    }
}
