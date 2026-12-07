package com.iccardwallet.app.nfc

import com.iccardwallet.app.model.IcCardBrand
import com.iccardwallet.app.model.SavedIcCard
import com.iccardwallet.app.model.TransactionCategory
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FelicaParserTest {

    private val sampleIdm = byteArrayOf(
        0x01, 0x14, 0x01, 0x15, 0x22, 0x17, 0x8F.toByte(), 0x2A
    )

    @Test
    fun buildPollingCommand_usesCybernetSystemCode() {
        val cmd = FelicaCommands.buildPollingCommand(FelicaCommands.SYSTEM_CODE_CYBERNET)
        assertArrayEquals(
            byteArrayOf(0x06, 0x00, 0x00, 0x03, 0x01, 0x00),
            cmd,
        )
    }

    @Test
    fun parsePollingResponse_extractsPolledIdmAndPmm() {
        val polledIdm = byteArrayOf(0x01, 0x10, 0x02, 0x03, 0x04, 0x05, 0x06, 0x07)
        val pmm = byteArrayOf(0x10, 0x11, 0x12, 0x13, 0x14, 0x15, 0x16, 0x17)
        val response = byteArrayOf(0x14, 0x01) + polledIdm + pmm + byteArrayOf(0x00, 0x03)

        val parsed = FelicaCommands.parsePollingResponse(response)
        assertNotNull(parsed)
        assertArrayEquals(polledIdm, parsed!!.idm)
        assertArrayEquals(pmm, parsed.pmm)
        assertArrayEquals(byteArrayOf(0x00, 0x03), parsed.requestData)
    }

    @Test
    fun buildReadWithoutEncryptionCommand_encodesServiceCodeLittleEndian() {
        val cmd = FelicaCommands.buildReadWithoutEncryptionCommand(
            idm = sampleIdm,
            serviceCode = FelicaCommands.SERVICE_HISTORY, // 0x090F -> 0x0F, 0x09
            startBlock = 0,
            blockCount = 2,
        )
        val expected = byteArrayOf(
            0x12, // length = 18 bytes
            0x06, // Read Without Encryption
        ) + sampleIdm + byteArrayOf(
            0x01, // 1 service
            0x0F, 0x09, // 0x090F little-endian
            0x02, // 2 blocks
            0x80.toByte(), 0x00, // block 0
            0x80.toByte(), 0x01, // block 1
        )
        assertArrayEquals(expected, cmd)
    }

    @Test
    fun parseReadWithoutEncryptionResponse_returnsNullOnStatusError() {
        val errorResponse = byteArrayOf(0x0C, 0x07) + sampleIdm + byteArrayOf(0x01, 0xA8.toByte())
        assertNull(FelicaCommands.parseReadWithoutEncryptionResponse(errorResponse))
    }

    @Test
    fun parseHistoryBlock_decodesLittleEndianBalanceAndBigEndianDate() {
        // Balance = 1000 yen -> 0x03E8 -> little-endian [0xE8, 0x03]
        // Date = 2026-12-07 -> ((26 shl 9) | (12 shl 5) | 7) = 0x3587
        val block = DemoCardFactory.encodeHistoryBlock(
            terminalType = 0x16,
            processType = 0x01,
            year = 2026,
            month = 12,
            day = 7,
            entryByte6 = 0x25,
            entryByte7 = 0x01,
            exitByte8 = 0x25,
            exitByte9 = 0x0C,
            balanceYen = 1000,
            sequenceNumber = 412,
            regionCode = 0,
        )

        assertEquals(0x35.toByte(), block[4])
        assertEquals(0x87.toByte(), block[5])
        assertEquals(0xE8.toByte(), block[10])
        assertEquals(0x03.toByte(), block[11])

        val entry = FelicaParser.parseHistoryBlock(block)
        assertNotNull(entry)
        assertEquals("2026-12-07", entry!!.dateIso)
        assertEquals(1000, entry.balanceYen)
        assertEquals(412, entry.sequenceNumber)
        assertEquals(0, entry.regionCode)
        assertEquals(0x25, entry.entryLineCode)
        assertEquals(0x01, entry.entryStationCode)
        assertEquals(0x25, entry.exitLineCode)
        assertEquals(0x0C, entry.exitStationCode)
        assertNull(entry.timeText)
    }

    @Test
    fun parseHistoryBlock_decodesRetailTimestampAndFiltersEmptyBlocks() {
        val retailBlock = DemoCardFactory.encodeRetailBlock(
            terminalType = 0xC7,
            processType = 0x46,
            year = 2026,
            month = 12,
            day = 6,
            hour = 14,
            minute = 22,
            balanceYen = 3050,
            sequenceNumber = 411,
            regionCode = 2,
        )
        val parsedRetail = FelicaParser.parseHistoryBlock(retailBlock)
        assertNotNull(parsedRetail)
        assertEquals("14:22", parsedRetail!!.timeText)
        assertEquals(3050, parsedRetail.balanceYen)
        assertEquals(2, parsedRetail.regionCode)

        val emptyBlock = ByteArray(16)
        assertNull(FelicaParser.parseHistoryBlock(emptyBlock))
    }

    @Test
    fun parseCardData_computesDeltasAndFallsBackToAttributeBalance() {
        val blockNewest = DemoCardFactory.encodeHistoryBlock(
            terminalType = 0x16,
            processType = 0x01,
            year = 2026,
            month = 12,
            day = 7,
            entryByte6 = 0x25,
            entryByte7 = 0x01,
            exitByte8 = 0x25,
            exitByte9 = 0x0C,
            balanceYen = 2840,
            sequenceNumber = 102,
            regionCode = 0,
        )
        val blockPrevious = DemoCardFactory.encodeHistoryBlock(
            terminalType = 0x08,
            processType = 0x02,
            year = 2026,
            month = 12,
            day = 6,
            entryByte6 = 0x25,
            entryByte7 = 0x01,
            exitByte8 = 0x00,
            exitByte9 = 0x00,
            balanceYen = 3050,
            sequenceNumber = 101,
            regionCode = 0,
        )

        val card = FelicaParser.parseCardData(
            idm = sampleIdm,
            historyBlocks = listOf(blockNewest, blockPrevious, ByteArray(16)),
        )

        assertEquals("0114011522178F2A", card.idmHex)
        assertEquals(2840, card.balanceYen)
        assertEquals(IcCardBrand.SUICA, card.suggestedBrand)
        assertEquals(2, card.transactions.size)
        assertEquals(-210, card.transactions[0].deltaYen)
        assertEquals(TransactionCategory.TRAIN, card.transactions[0].category)
        assertNull(card.transactions[1].deltaYen)
        assertEquals(TransactionCategory.TOP_UP, card.transactions[1].category)

        // Fallback to attribute block when history blocks are all empty
        val attrBlock = ByteArray(16).apply {
            this[11] = 0x58 // 600 yen = 0x0258 LE
            this[12] = 0x02
        }
        val emptyHistoryCard = FelicaParser.parseCardData(
            idm = sampleIdm,
            historyBlocks = listOf(ByteArray(16)),
            attributeBlock = attrBlock,
        )
        assertEquals(600, emptyHistoryCard.balanceYen)
    }

    @Test
    fun demoCardFactory_parsesAllPresetsAndSimulatedRescan() {
        DemoCardFactory.DemoPreset.entries.forEach { preset ->
            val scan = DemoCardFactory.createDemoScan(preset)
            assertEquals(preset.brand, scan.suggestedBrand)
            assertTrue(scan.transactions.isNotEmpty())
            assertTrue(scan.balanceYen > 0)
            assertTrue(scan.isDemo)
        }

        val suica = DemoCardFactory.createDemoScan(DemoCardFactory.DemoPreset.SUICA)
        val saved = SavedIcCard(
            idmHex = suica.idmHex,
            nickname = "Tokyo Suica",
            brand = IcCardBrand.SUICA,
            balanceYen = suica.balanceYen,
            regionCode = suica.regionCode,
            lastScannedAtEpochMillis = suica.scannedAtEpochMillis,
            createdAtEpochMillis = suica.scannedAtEpochMillis,
            transactions = suica.transactions,
            isDemo = true,
        )
        val rescan = DemoCardFactory.simulateUpdatedScan(saved)
        assertEquals(suica.balanceYen - 210, rescan.balanceYen)
        assertEquals(-210, rescan.transactions.first().deltaYen)
    }
}
