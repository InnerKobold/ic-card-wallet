package com.iccardwallet.app.nfc

import com.iccardwallet.app.model.IcCardBrand
import com.iccardwallet.app.model.SavedIcCard
import com.iccardwallet.app.model.ScannedIcCard

/**
 * Generates realistic FeliCa raw 16-byte blocks for Japanese IC cards and feeds them
 * through [FelicaParser] so Demo Mode exercises the exact same binary parsing pipeline.
 */
object DemoCardFactory {

    enum class DemoPreset(
        val label: String,
        val defaultNickname: String,
        val brand: IcCardBrand,
    ) {
        SUICA("Suica", "Tokyo Suica", IcCardBrand.SUICA),
        PASMO("PASMO", "Commuter PASMO", IcCardBrand.PASMO),
        ICOCA("ICOCA", "Osaka ICOCA", IcCardBrand.ICOCA),
        WELCOME_SUICA("Welcome Suica", "Trip Welcome Suica", IcCardBrand.WELCOME_SUICA),
        KANTO_AMBIGUOUS("Kanto IC (Ask Suica/PASMO)", "Kanto IC", IcCardBrand.SUICA),
    }

    fun createDemoScan(
        preset: DemoPreset,
        scannedAtEpochMillis: Long = System.currentTimeMillis(),
    ): ScannedIcCard {
        val result = when (preset) {
            DemoPreset.SUICA -> buildSuicaScan(scannedAtEpochMillis)
            DemoPreset.PASMO -> buildPasmoScan(scannedAtEpochMillis)
            DemoPreset.ICOCA -> buildIcocaScan(scannedAtEpochMillis)
            DemoPreset.WELCOME_SUICA -> buildWelcomeSuicaScan(scannedAtEpochMillis)
            DemoPreset.KANTO_AMBIGUOUS -> buildKantoAmbiguousScan(scannedAtEpochMillis)
        }
        return result.copy(suggestedBrand = preset.brand)
    }

    /**
     * Simulates scanning an existing saved card again after one new transit ride or top-up,
     * generating a valid raw 16-byte block on top of its current balance & sequence number.
     */
    fun simulateUpdatedScan(
        existingCard: SavedIcCard,
        scannedAtEpochMillis: Long = System.currentTimeMillis(),
    ): ScannedIcCard {
        val latestSeq = existingCard.transactions.maxOfOrNull { it.sequenceNumber } ?: 100
        val nextSeq = latestSeq + 1
        val currentBalance = existingCard.balanceYen

        val (terminal, process, newBalance, hint) = if (currentBalance < 500) {
            Quad(0x08, 0x02, currentBalance + 2000, "Station Top-up Machine")
        } else {
            val fare = when (existingCard.brand) {
                IcCardBrand.ICOCA -> 240
                IcCardBrand.PASMO -> 180
                else -> 210
            }
            val updated = (currentBalance - fare).coerceAtLeast(0)
            val routeHint = when (existingCard.brand) {
                IcCardBrand.ICOCA -> "Umeda -> Namba"
                IcCardBrand.PASMO -> "Shibuya -> Shimokitazawa"
                else -> "Tokyo -> Shinjuku"
            }
            Quad(0x16, 0x01, updated, routeHint)
        }

        val newBlock = encodeHistoryBlock(
            terminalType = terminal,
            processType = process,
            year = 2026,
            month = 12,
            day = 7,
            entryByte6 = 0x25,
            entryByte7 = 0x05,
            exitByte8 = 0x25,
            exitByte9 = 0x11,
            balanceYen = newBalance,
            sequenceNumber = nextSeq,
            regionCode = existingCard.regionCode,
        )

        // Include the newly simulated block plus encoded blocks representing recent prior entries
        // so delta calculation against the prior balance works cleanly in FelicaParser.
        val priorBlocks = existingCard.transactions.take(19).map { tx ->
            val b6: Int
            val b7: Int
            if (tx.timeText != null && tx.timeText.contains(":")) {
                val parts = tx.timeText.split(":")
                val hr = parts.getOrNull(0)?.toIntOrNull() ?: 12
                val min = parts.getOrNull(1)?.toIntOrNull() ?: 0
                val packed = (hr shl 11) or (min shl 5)
                b6 = (packed ushr 8) and 0xFF
                b7 = packed and 0xFF
            } else {
                b6 = tx.entryLineCode
                b7 = tx.entryStationCode
            }
            val dateParts = tx.dateIso.split("-")
            val yr = dateParts.getOrNull(0)?.toIntOrNull() ?: 2026
            val mo = dateParts.getOrNull(1)?.toIntOrNull() ?: 12
            val dy = dateParts.getOrNull(2)?.toIntOrNull() ?: 6
            encodeHistoryBlock(
                terminalType = tx.terminalTypeCode,
                processType = tx.processTypeCode,
                year = yr,
                month = mo,
                day = dy,
                entryByte6 = b6,
                entryByte7 = b7,
                exitByte8 = tx.exitLineCode,
                exitByte9 = tx.exitStationCode,
                balanceYen = tx.balanceYen,
                sequenceNumber = tx.sequenceNumber,
                regionCode = tx.regionCode,
            )
        }

        val hints = mutableMapOf<Int, String>()
        existingCard.transactions.forEach { tx ->
            if (tx.locationHint != null) hints[tx.sequenceNumber] = tx.locationHint
        }
        hints[nextSeq] = hint

        return FelicaParser.parseCardData(
            idm = hexToBytes(existingCard.idmHex),
            historyBlocks = listOf(newBlock) + priorBlocks,
            scannedAtEpochMillis = scannedAtEpochMillis,
            isDemo = true,
            locationHintsBySequence = hints,
        ).copy(suggestedBrand = existingCard.brand)
    }

    private data class Quad(val terminal: Int, val process: Int, val balance: Int, val hint: String)

    private fun buildSuicaScan(timestamp: Long): ScannedIcCard {
        val idm = byteArrayOf(0x01, 0x14, 0x01, 0x15, 0x22, 0x17, 0x8F.toByte(), 0x2A)
        val blocks = listOf(
            encodeHistoryBlock(0x16, 0x01, 2026, 12, 7, 0x25, 0x01, 0x25, 0x0C, 2840, 412, 0),
            encodeRetailBlock(0xC7, 0x46, 2026, 12, 7, 14, 22, 3050, 411, 0),
            encodeHistoryBlock(0x16, 0x01, 2026, 12, 6, 0x25, 0x0C, 0x25, 0x11, 3490, 410, 0),
            encodeRetailBlock(0xC8, 0x46, 2026, 12, 6, 9, 45, 3690, 409, 0),
            encodeHistoryBlock(0x08, 0x02, 2026, 12, 5, 0x25, 0x01, 0x00, 0x00, 3850, 408, 0),
            encodeHistoryBlock(0x16, 0x01, 2026, 12, 4, 0x25, 0x11, 0x25, 0x01, 850, 407, 0),
        )
        val hints = mapOf(
            412 to "Tokyo -> Shinjuku (JR Yamanote)",
            411 to "NewDays Kiosk",
            410 to "Shinjuku -> Shibuya",
            409 to "Station Vending Machine",
            408 to "Tokyo Station Ticket Machine",
            407 to "Shibuya -> Tokyo",
        )
        return FelicaParser.parseCardData(
            idm = idm,
            historyBlocks = blocks,
            scannedAtEpochMillis = timestamp,
            isDemo = true,
            locationHintsBySequence = hints,
        )
    }

    private fun buildPasmoScan(timestamp: Long): ScannedIcCard {
        val idm = byteArrayOf(0x01, 0x16, 0x04, 0x20, 0x8A.toByte(), 0x33, 0x4C, 0x19)
        val blocks = listOf(
            encodeHistoryBlock(0x16, 0x01, 2026, 12, 7, 0xE0, 0x12, 0xE0, 0x18, 420, 188, 0),
            encodeHistoryBlock(0x05, 0x0D, 2026, 12, 6, 0x00, 0x00, 0x00, 0x00, 600, 187, 0),
            encodeRetailBlock(0xC7, 0x46, 2026, 12, 5, 18, 10, 820, 186, 0),
            encodeHistoryBlock(0x16, 0x01, 2026, 12, 5, 0xE0, 0x18, 0xE0, 0x12, 1340, 185, 0),
            encodeHistoryBlock(0x08, 0x02, 2026, 12, 4, 0xE0, 0x12, 0x00, 0x00, 1520, 184, 0),
        )
        val hints = mapOf(
            188 to "Omotesando -> Shibuya (Tokyo Metro)",
            187 to "Toei Bus",
            186 to "FamilyMart",
            185 to "Shibuya -> Omotesando",
            184 to "Omotesando Station Charge",
        )
        return FelicaParser.parseCardData(
            idm = idm,
            historyBlocks = blocks,
            scannedAtEpochMillis = timestamp,
            isDemo = true,
            locationHintsBySequence = hints,
        )
    }

    private fun buildIcocaScan(timestamp: Long): ScannedIcCard {
        val idm = byteArrayOf(0x01, 0x20, 0x03, 0x11, 0x55, 0x9E.toByte(), 0x71, 0xD2.toByte())
        val blocks = listOf(
            encodeHistoryBlock(0x16, 0x01, 2026, 12, 7, 0x4B, 0x01, 0x4B, 0x0E, 1560, 74, 2),
            encodeRetailBlock(0xC7, 0x46, 2026, 12, 6, 12, 5, 1940, 73, 2),
            encodeHistoryBlock(0x16, 0x01, 2026, 12, 6, 0x4B, 0x0E, 0x4B, 0x20, 2720, 72, 2),
            encodeHistoryBlock(0x08, 0x02, 2026, 12, 5, 0x4B, 0x20, 0x00, 0x00, 3130, 71, 2),
        )
        val hints = mapOf(
            74 to "Osaka -> Kyoto (JR Kyoto Line)",
            73 to "7-Eleven",
            72 to "Kyoto -> Sannomiya",
            71 to "Sannomiya Station Charge",
        )
        return FelicaParser.parseCardData(
            idm = idm,
            historyBlocks = blocks,
            scannedAtEpochMillis = timestamp,
            isDemo = true,
            locationHintsBySequence = hints,
        )
    }

    private fun buildWelcomeSuicaScan(timestamp: Long): ScannedIcCard {
        val idm = byteArrayOf(0x01, 0x14, 0x09, 0x88.toByte(), 0x12, 0x44, 0xAA.toByte(), 0x07)
        val blocks = listOf(
            encodeHistoryBlock(0x16, 0x01, 2026, 12, 7, 0x25, 0x04, 0x25, 0x01, 1490, 9, 0),
            encodeRetailBlock(0xC8, 0x46, 2026, 12, 6, 16, 30, 2010, 8, 0),
            encodeHistoryBlock(0x16, 0x01, 2026, 12, 6, 0x26, 0x01, 0x25, 0x04, 2170, 7, 0),
            encodeHistoryBlock(0x12, 0x07, 2026, 12, 6, 0x00, 0x00, 0x00, 0x00, 3000, 6, 0),
        )
        val hints = mapOf(
            9 to "Hamamatsucho -> Tokyo",
            8 to "Acure Vending Machine",
            7 to "Haneda Airport -> Hamamatsucho",
            6 to "Haneda Airport Card Issue",
        )
        return FelicaParser.parseCardData(
            idm = idm,
            historyBlocks = blocks,
            scannedAtEpochMillis = timestamp,
            isDemo = true,
            locationHintsBySequence = hints,
        )
    }

    private fun buildKantoAmbiguousScan(timestamp: Long): ScannedIcCard {
        val idm = byteArrayOf(0x01, 0x15, 0x07, 0x42, 0x9B.toByte(), 0x11, 0x5E, 0x8C.toByte())
        val blocks = listOf(
            encodeHistoryBlock(0x16, 0x01, 2026, 12, 15, 0x25, 0x01, 0x25, 0x10, 1980, 62, 0),
            encodeRetailBlock(0xC7, 0x46, 2026, 12, 14, 17, 15, 2200, 61, 0),
            encodeHistoryBlock(0x08, 0x02, 2026, 12, 14, 0x25, 0x01, 0x00, 0x00, 2650, 60, 0),
        )
        val hints = mapOf(
            62 to "Tokyo -> Ikebukuro",
            61 to "Station Kiosk",
            60 to "Tokyo Station Charge",
        )
        return FelicaParser.parseCardData(
            idm = idm,
            historyBlocks = blocks,
            scannedAtEpochMillis = timestamp,
            isDemo = true,
            locationHintsBySequence = hints,
        )
    }

    fun encodeRetailBlock(
        terminalType: Int,
        processType: Int,
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        balanceYen: Int,
        sequenceNumber: Int,
        regionCode: Int,
    ): ByteArray {
        val packedTime = ((hour and 0x1F) shl 11) or ((minute and 0x3F) shl 5)
        return encodeHistoryBlock(
            terminalType = terminalType,
            processType = processType,
            year = year,
            month = month,
            day = day,
            entryByte6 = (packedTime ushr 8) and 0xFF,
            entryByte7 = packedTime and 0xFF,
            exitByte8 = 0x00,
            exitByte9 = 0x00,
            balanceYen = balanceYen,
            sequenceNumber = sequenceNumber,
            regionCode = regionCode,
        )
    }

    fun encodeHistoryBlock(
        terminalType: Int,
        processType: Int,
        year: Int,
        month: Int,
        day: Int,
        entryByte6: Int,
        entryByte7: Int,
        exitByte8: Int,
        exitByte9: Int,
        balanceYen: Int,
        sequenceNumber: Int,
        regionCode: Int,
    ): ByteArray {
        val block = ByteArray(16)
        block[0] = (terminalType and 0xFF).toByte()
        block[1] = (processType and 0xFF).toByte()
        val packedDate = (((year - 2000) and 0x7F) shl 9) or
            ((month and 0x0F) shl 5) or
            (day and 0x1F)
        block[4] = ((packedDate ushr 8) and 0xFF).toByte()
        block[5] = (packedDate and 0xFF).toByte()
        block[6] = (entryByte6 and 0xFF).toByte()
        block[7] = (entryByte7 and 0xFF).toByte()
        block[8] = (exitByte8 and 0xFF).toByte()
        block[9] = (exitByte9 and 0xFF).toByte()
        // Little-endian balance
        block[10] = (balanceYen and 0xFF).toByte()
        block[11] = ((balanceYen ushr 8) and 0xFF).toByte()
        // Big-endian 24-bit sequence number
        block[12] = ((sequenceNumber ushr 16) and 0xFF).toByte()
        block[13] = ((sequenceNumber ushr 8) and 0xFF).toByte()
        block[14] = (sequenceNumber and 0xFF).toByte()
        block[15] = (regionCode and 0x03).toByte()
        return block
    }

    private fun hexToBytes(hex: String): ByteArray {
        val clean = hex.trim()
        return ByteArray(clean.length / 2) { idx ->
            clean.substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
        }
    }
}
