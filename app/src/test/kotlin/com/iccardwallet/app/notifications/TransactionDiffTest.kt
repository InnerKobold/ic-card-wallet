package com.iccardwallet.app.notifications

import com.iccardwallet.app.data.NotificationSettings
import com.iccardwallet.app.model.IcCardBrand
import com.iccardwallet.app.model.IcTransaction
import com.iccardwallet.app.model.SavedIcCard
import com.iccardwallet.app.model.TransactionCategory
import com.iccardwallet.app.nfc.DemoCardFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionDiffTest {

    @Test
    fun findNewTransactions_returnsEmptyOnFirstRegistration() {
        val scan = DemoCardFactory.createDemoScan(DemoCardFactory.DemoPreset.SUICA)
        val newTx = TransactionDiff.findNewTransactions(existing = null, incoming = scan)
        assertTrue(newTx.isEmpty())
    }

    @Test
    fun findNewTransactions_detectsOnlyUnseenEntriesOnRescan() {
        val initialScan = DemoCardFactory.createDemoScan(DemoCardFactory.DemoPreset.SUICA)
        val saved = SavedIcCard(
            idmHex = initialScan.idmHex,
            nickname = "Tokyo Suica",
            brand = IcCardBrand.SUICA,
            balanceYen = initialScan.balanceYen,
            regionCode = initialScan.regionCode,
            lastScannedAtEpochMillis = initialScan.scannedAtEpochMillis,
            createdAtEpochMillis = initialScan.scannedAtEpochMillis,
            transactions = initialScan.transactions,
            isDemo = true,
        )

        val unchanged = TransactionDiff.findNewTransactions(saved, initialScan)
        assertTrue(unchanged.isEmpty())

        val afterTrip = DemoCardFactory.simulateUpdatedScan(saved)
        val newTx = TransactionDiff.findNewTransactions(saved, afterTrip)
        assertEquals(1, newTx.size)
        assertEquals(-210, newTx.first().deltaYen)
    }

    @Test
    fun buildNotificationPlan_formatsSingleFareAndTopUpBankAlerts() {
        val fareTx = sampleTx(seq = 10, action = "Train Fare", hint = "Tokyo -> Shinjuku", balance = 2630, delta = -210)
        val farePlan = TransactionDiff.buildNotificationPlan(
            cardIdmHex = "0114011522178F2A",
            cardNickname = "Tokyo Suica",
            previousBalanceYen = 2840,
            newBalanceYen = 2630,
            newTransactions = listOf(fareTx),
            settings = NotificationSettings(lowBalanceThresholdYen = 500),
        )

        assertEquals(1, farePlan.messages.size)
        assertNull(farePlan.summaryMessage)
        assertEquals("Tokyo Suica • -¥210", farePlan.messages[0].title)
        assertTrue(farePlan.messages[0].body.contains("Train Fare · Tokyo -> Shinjuku"))
        assertTrue(farePlan.messages[0].body.contains("Balance ¥2,630"))

        val topUpTx = sampleTx(seq = 11, action = "Charge / Top-up", hint = "Station Machine", balance = 4630, delta = 2000)
        val topUpPlan = TransactionDiff.buildNotificationPlan(
            cardIdmHex = "0114011522178F2A",
            cardNickname = "Tokyo Suica",
            previousBalanceYen = 2630,
            newBalanceYen = 4630,
            newTransactions = listOf(topUpTx),
            settings = NotificationSettings(),
        )
        assertEquals("Tokyo Suica • +¥2,000", topUpPlan.messages[0].title)
    }

    @Test
    fun buildNotificationPlan_groupsMultipleTransactionsAndCapsAboveThree() {
        val txs2 = listOf(
            sampleTx(seq = 22, action = "IC Payment", hint = "NewDays", balance = 2190, delta = -440),
            sampleTx(seq = 21, action = "Train Fare", hint = "Shinjuku", balance = 2630, delta = -210),
        )
        val plan2 = TransactionDiff.buildNotificationPlan(
            cardIdmHex = "0114011522178F2A",
            cardNickname = "Tokyo Suica",
            previousBalanceYen = 2840,
            newBalanceYen = 2190,
            newTransactions = txs2,
            settings = NotificationSettings(),
        )
        assertEquals(2, plan2.messages.size)
        val summary2 = plan2.summaryMessage
        assertNotNull(summary2)
        assertEquals("Tokyo Suica • 2 new transactions (-¥650)", summary2!!.title)
        assertEquals("Balance ¥2,190", summary2.body)

        val txs5 = listOf(
            sampleTx(seq = 35, action = "Train Fare", hint = "Line A", balance = 1000, delta = -200),
            sampleTx(seq = 34, action = "Train Fare", hint = "Line B", balance = 1200, delta = -200),
            sampleTx(seq = 33, action = "IC Payment", hint = "Store", balance = 1400, delta = -300),
            sampleTx(seq = 32, action = "Vending Machine", hint = "Drink", balance = 1700, delta = -150),
            sampleTx(seq = 31, action = "Bus / Tram", hint = "Bus", balance = 1850, delta = -220),
        )
        val plan5 = TransactionDiff.buildNotificationPlan(
            cardIdmHex = "0114011522178F2A",
            cardNickname = "Tokyo Suica",
            previousBalanceYen = 2070,
            newBalanceYen = 1000,
            newTransactions = txs5,
            settings = NotificationSettings(),
        )
        assertEquals(2, plan5.messages.size)
        val summary5 = plan5.summaryMessage
        assertNotNull(summary5)
        assertEquals(5, summary5!!.inboxLines.size)
        assertTrue(summary5.title.contains("5 new transactions (-¥1,070)"))
    }

    @Test
    fun buildNotificationPlan_handlesLowBalanceAndDisabledSettings() {
        val tx = sampleTx(seq = 40, action = "Train Fare", hint = "Shibuya", balance = 320, delta = -210)
        val planWithLow = TransactionDiff.buildNotificationPlan(
            cardIdmHex = "011604208A334C19",
            cardNickname = "Commuter PASMO",
            previousBalanceYen = 530,
            newBalanceYen = 320,
            newTransactions = listOf(tx),
            settings = NotificationSettings(
                transactionAlertsEnabled = true,
                lowBalanceAlertsEnabled = true,
                lowBalanceThresholdYen = 500,
            ),
        )
        assertEquals(2, planWithLow.messages.size)
        assertEquals(AlertChannel.TRANSACTIONS, planWithLow.messages[0].channel)
        assertEquals(AlertChannel.LOW_BALANCE, planWithLow.messages[1].channel)
        assertEquals("Low balance: Commuter PASMO", planWithLow.messages[1].title)

        val disabledPlan = TransactionDiff.buildNotificationPlan(
            cardIdmHex = "011604208A334C19",
            cardNickname = "Commuter PASMO",
            previousBalanceYen = 530,
            newBalanceYen = 320,
            newTransactions = listOf(tx),
            settings = NotificationSettings(
                transactionAlertsEnabled = false,
                lowBalanceAlertsEnabled = false,
            ),
        )
        assertTrue(disabledPlan.isEmpty)
    }

    private fun sampleTx(
        seq: Int,
        action: String,
        hint: String,
        balance: Int,
        delta: Int,
    ): IcTransaction = IcTransaction(
        sequenceNumber = seq,
        dateIso = "2026-12-07",
        timeText = null,
        terminalTypeCode = 0x16,
        processTypeCode = 0x01,
        terminalLabel = "Ticket Gate",
        actionLabel = action,
        category = TransactionCategory.TRAIN,
        regionCode = 0,
        entryLineCode = 0x25,
        entryStationCode = 0x01,
        exitLineCode = 0x25,
        exitStationCode = 0x0C,
        balanceYen = balance,
        deltaYen = delta,
        locationHint = hint,
    )
}
