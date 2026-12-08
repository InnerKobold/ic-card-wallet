package com.iccardwallet.app.notifications

import com.iccardwallet.app.data.WidgetCardResolver
import com.iccardwallet.app.model.IcCardBrand
import com.iccardwallet.app.model.SavedIcCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RescanReminderLogicTest {

    @Test
    fun clampAndFormatReminderInterval_handlesPresetsAndCustomHours() {
        assertEquals(1, RescanReminderLogic.clampReminderHours(0))
        assertEquals(168, RescanReminderLogic.clampReminderHours(500))
        assertEquals("Every hour", RescanReminderLogic.formatReminderInterval(1))
        assertEquals("Every 6 hours", RescanReminderLogic.formatReminderInterval(6))
        assertEquals("Every 12 hours", RescanReminderLogic.formatReminderInterval(12))
        assertEquals("Daily", RescanReminderLogic.formatReminderInterval(24))
        assertEquals("Every 36 hours", RescanReminderLogic.formatReminderInterval(36))
        assertEquals("Every 2 days", RescanReminderLogic.formatReminderInterval(48))
        assertEquals("Weekly", RescanReminderLogic.formatReminderInterval(168))
    }

    @Test
    fun buildRescanReminderMessage_formatsZeroOneAndMultipleCards() {
        val now = 1_700_010_000_000L

        val emptyMsg = RescanReminderLogic.buildRescanReminderMessage(emptyList(), now)
        assertTrue(emptyMsg.title.contains("Scan your Japanese IC card"))

        val suica = SavedIcCard(
            idmHex = "0114011522178F2A",
            nickname = "Tokyo Suica",
            brand = IcCardBrand.SUICA,
            balanceYen = 2840,
            regionCode = 0,
            lastScannedAtEpochMillis = now - 7_200_000L, // 2h ago
            createdAtEpochMillis = now - 86_400_000L,
            transactions = emptyList(),
        )
        val oneMsg = RescanReminderLogic.buildRescanReminderMessage(listOf(suica), now)
        assertEquals("Scan Tokyo Suica to update balance", oneMsg.title)
        assertTrue(oneMsg.body.contains("2h ago"))
        assertTrue(oneMsg.body.contains("¥2,840"))

        val pasmo = suica.copy(
            idmHex = "011604208A334C19",
            nickname = "Commuter PASMO",
            brand = IcCardBrand.PASMO,
            lastScannedAtEpochMillis = now - 172_800_000L, // 2d ago
        )
        val multiMsg = RescanReminderLogic.buildRescanReminderMessage(listOf(suica, pasmo), now)
        assertEquals("Time to scan your IC cards", multiMsg.title)
        assertTrue(multiMsg.body.contains("2 saved cards"))
        assertTrue(multiMsg.body.contains("Commuter PASMO"))
        assertTrue(multiMsg.body.contains("2d ago"))
    }

    @Test
    fun widgetResolver_clampsOpacityAndResolvesCardSelection() {
        assertEquals(15, WidgetCardResolver.clampWidgetOpacity(5))
        assertEquals(100, WidgetCardResolver.clampWidgetOpacity(120))
        assertEquals(75, WidgetCardResolver.clampWidgetOpacity(75))

        assertNull(WidgetCardResolver.resolveWidgetCard(emptyList(), null))

        val older = SavedIcCard(
            idmHex = "AAAA111122223333",
            nickname = "Old Card",
            brand = IcCardBrand.ICOCA,
            balanceYen = 1200,
            regionCode = 2,
            lastScannedAtEpochMillis = 1000L,
            createdAtEpochMillis = 1000L,
            transactions = emptyList(),
        )
        val newer = older.copy(
            idmHex = "BBBB111122223333",
            nickname = "New Card",
            brand = IcCardBrand.SUICA,
            lastScannedAtEpochMillis = 5000L,
        )

        // Null config -> most recently scanned card
        assertEquals(newer.idmHex, WidgetCardResolver.resolveWidgetCard(listOf(older, newer), null)?.idmHex)
        // Explicit card -> matches that card even if older
        assertEquals(older.idmHex, WidgetCardResolver.resolveWidgetCard(listOf(older, newer), older.idmHex)?.idmHex)
        // Deleted/missing card -> falls back cleanly to most recent
        assertEquals(newer.idmHex, WidgetCardResolver.resolveWidgetCard(listOf(older, newer), "MISSING")?.idmHex)
    }
}
