package com.iccardwallet.app.notifications

import com.iccardwallet.app.data.NotificationSettings
import com.iccardwallet.app.model.IcTransaction
import com.iccardwallet.app.model.SavedIcCard
import com.iccardwallet.app.model.ScannedIcCard
import java.text.NumberFormat
import java.util.Locale

enum class AlertChannel {
    TRANSACTIONS,
    LOW_BALANCE,
}

data class NotificationMessage(
    val idSuffix: String,
    val channel: AlertChannel,
    val title: String,
    val body: String,
    val inboxLines: List<String> = emptyList(),
)

data class NotificationPlan(
    val cardIdmHex: String,
    val cardNickname: String,
    val groupKey: String,
    val messages: List<NotificationMessage>,
    val summaryMessage: NotificationMessage?,
) {
    val isEmpty: Boolean
        get() = messages.isEmpty() && summaryMessage == null
}

object TransactionDiff {

    private data class TxKey(
        val sequenceNumber: Int,
        val dateIso: String,
        val balanceYen: Int,
    )

    /**
     * Returns newly detected transactions relative to [existing].
     * Returns an empty list on first-time registration ([existing] == null) so
     * adding a card does not spam notifications for all 20 prior entries.
     */
    fun findNewTransactions(
        existing: SavedIcCard?,
        incoming: ScannedIcCard,
    ): List<IcTransaction> {
        if (existing == null) return emptyList()
        val known = existing.transactions.mapTo(HashSet()) {
            TxKey(it.sequenceNumber, it.dateIso, it.balanceYen)
        }
        return incoming.transactions.filter { tx ->
            TxKey(tx.sequenceNumber, tx.dateIso, tx.balanceYen) !in known
        }
    }

    fun buildNotificationPlan(
        cardIdmHex: String,
        cardNickname: String,
        previousBalanceYen: Int?,
        newBalanceYen: Int,
        newTransactions: List<IcTransaction>,
        settings: NotificationSettings,
    ): NotificationPlan {
        val messages = mutableListOf<NotificationMessage>()
        var summaryMessage: NotificationMessage? = null
        val groupKey = "ic_card_activity_${cardIdmHex.uppercase()}"

        if (settings.transactionAlertsEnabled) {
            when {
                newTransactions.size == 1 -> {
                    val tx = newTransactions.first()
                    messages += buildSingleTransactionMessage(cardNickname, tx)
                }
                newTransactions.size in 2..3 -> {
                    newTransactions.forEach { tx ->
                        messages += buildSingleTransactionMessage(cardNickname, tx)
                    }
                    summaryMessage = buildSummaryMessage(cardNickname, newBalanceYen, newTransactions)
                }
                newTransactions.size > 3 -> {
                    newTransactions.take(2).forEach { tx ->
                        messages += buildSingleTransactionMessage(cardNickname, tx)
                    }
                    summaryMessage = buildSummaryMessage(cardNickname, newBalanceYen, newTransactions)
                }
                previousBalanceYen != null && previousBalanceYen != newBalanceYen -> {
                    val diff = newBalanceYen - previousBalanceYen
                    messages += NotificationMessage(
                        idSuffix = "bal_${newBalanceYen}",
                        channel = AlertChannel.TRANSACTIONS,
                        title = "$cardNickname • ${formatSignedYenPlain(diff)}",
                        body = "Balance updated to ${formatYenPlain(newBalanceYen)}",
                    )
                }
            }
        }

        if (settings.lowBalanceAlertsEnabled && newBalanceYen < settings.lowBalanceThresholdYen) {
            messages += NotificationMessage(
                idSuffix = "low_${newBalanceYen}",
                channel = AlertChannel.LOW_BALANCE,
                title = "Low balance: $cardNickname",
                body = "Balance is ${formatYenPlain(newBalanceYen)} (below your ${formatYenPlain(settings.lowBalanceThresholdYen)} alert limit).",
            )
        }

        return NotificationPlan(
            cardIdmHex = cardIdmHex.uppercase(),
            cardNickname = cardNickname,
            groupKey = groupKey,
            messages = messages,
            summaryMessage = summaryMessage,
        )
    }

    private fun buildSingleTransactionMessage(
        cardNickname: String,
        tx: IcTransaction,
    ): NotificationMessage {
        val amountPart = tx.deltaYen?.let { formatSignedYenPlain(it) } ?: formatYenPlain(tx.balanceYen)
        val title = "$cardNickname • $amountPart"

        val detailParts = buildList {
            add(tx.actionLabel)
            if (!tx.locationHint.isNullOrBlank()) {
                add(tx.locationHint)
            } else if (tx.terminalLabel.isNotBlank()) {
                add(tx.terminalLabel)
            }
            if (!tx.timeText.isNullOrBlank()) {
                add(tx.timeText)
            }
        }
        val body = "${detailParts.joinToString(" · ")} • Balance ${formatYenPlain(tx.balanceYen)}"

        return NotificationMessage(
            idSuffix = "tx_${tx.sequenceNumber}_${tx.balanceYen}",
            channel = AlertChannel.TRANSACTIONS,
            title = title,
            body = body,
        )
    }

    private fun buildSummaryMessage(
        cardNickname: String,
        newBalanceYen: Int,
        newTransactions: List<IcTransaction>,
    ): NotificationMessage {
        val totalDelta = newTransactions.mapNotNull { it.deltaYen }.sum()
        val hasAnyDelta = newTransactions.any { it.deltaYen != null }
        val deltaText = if (hasAnyDelta) " (${formatSignedYenPlain(totalDelta)})" else ""
        val lines = newTransactions.take(5).map { tx ->
            val amt = tx.deltaYen?.let { formatSignedYenPlain(it) } ?: formatYenPlain(tx.balanceYen)
            val detail = tx.locationHint ?: tx.actionLabel
            "$amt · $detail"
        }
        return NotificationMessage(
            idSuffix = "summary_${newTransactions.first().sequenceNumber}",
            channel = AlertChannel.TRANSACTIONS,
            title = "$cardNickname • ${newTransactions.size} new transactions$deltaText",
            body = "Balance ${formatYenPlain(newBalanceYen)}",
            inboxLines = lines,
        )
    }

    fun formatYenPlain(amount: Int): String {
        val formatter = NumberFormat.getIntegerInstance(Locale.US)
        return "¥${formatter.format(amount)}"
    }

    fun formatSignedYenPlain(delta: Int): String {
        val formatter = NumberFormat.getIntegerInstance(Locale.US)
        return when {
            delta > 0 -> "+¥${formatter.format(delta)}"
            delta < 0 -> "-¥${formatter.format(-delta)}"
            else -> "¥0"
        }
    }
}
