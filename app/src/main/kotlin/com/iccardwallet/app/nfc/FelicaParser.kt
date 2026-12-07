package com.iccardwallet.app.nfc

import com.iccardwallet.app.model.IcCardBrand
import com.iccardwallet.app.model.IcTransaction
import com.iccardwallet.app.model.ScannedIcCard
import com.iccardwallet.app.model.TransactionCategory
import java.util.Locale

/**
 * Parses raw 16-byte FeliCa blocks from Japanese transit IC cards (Suica, PASMO, ICOCA, etc.).
 * Pure Kotlin with no Android dependencies for deterministic JVM testing.
 */
object FelicaParser {

    data class RawHistoryEntry(
        val terminalTypeCode: Int,
        val processTypeCode: Int,
        val dateIso: String,
        val timeText: String?,
        val entryLineCode: Int,
        val entryStationCode: Int,
        val exitLineCode: Int,
        val exitStationCode: Int,
        val balanceYen: Int,
        val sequenceNumber: Int,
        val regionCode: Int,
    )

    private val RETAIL_TERMINALS = setOf(0xC7, 0xC8)
    private val RETAIL_PROCESSES = setOf(0x46, 0x49, 0x4A, 0x4B, 0xC6, 0xCB)

    /**
     * Parses a single 16-byte block from Service 0x090F (transaction history).
     * Returns null if the block is malformed or unused/empty.
     */
    fun parseHistoryBlock(block: ByteArray): RawHistoryEntry? {
        if (block.size != FelicaCommands.BLOCK_SIZE) return null

        val terminalType = block[0].toInt() and 0xFF
        val processType = block[1].toInt() and 0xFF
        val rawDate = ((block[4].toInt() and 0xFF) shl 8) or (block[5].toInt() and 0xFF)

        if (rawDate == 0 && terminalType == 0 && processType == 0) {
            return null
        }

        val year = 2000 + ((rawDate ushr 9) and 0x7F)
        val month = (rawDate ushr 5) and 0x0F
        val day = rawDate and 0x1F
        val dateIso = if (month in 1..12 && day in 1..31) {
            String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
        } else {
            "Unknown date"
        }

        val b6 = block[6].toInt() and 0xFF
        val b7 = block[7].toInt() and 0xFF
        val b8 = block[8].toInt() and 0xFF
        val b9 = block[9].toInt() and 0xFF

        val isRetailOrVending = terminalType in RETAIL_TERMINALS || processType in RETAIL_PROCESSES
        val timeText = if (isRetailOrVending) {
            val rawTime = (b6 shl 8) or b7
            val hour = (rawTime ushr 11) and 0x1F
            val minute = (rawTime ushr 5) and 0x3F
            if (hour in 0..23 && minute in 0..59) {
                String.format(Locale.US, "%02d:%02d", hour, minute)
            } else {
                null
            }
        } else {
            null
        }

        // Balance at bytes 10..11 is little-endian unsigned 16-bit integer (in Yen)
        val balanceYen = (block[10].toInt() and 0xFF) or ((block[11].toInt() and 0xFF) shl 8)

        // Sequence number at bytes 12..14 is big-endian 24-bit integer
        val sequenceNumber = ((block[12].toInt() and 0xFF) shl 16) or
            ((block[13].toInt() and 0xFF) shl 8) or
            (block[14].toInt() and 0xFF)

        // Region code at byte 15 (low 2 bits: 0=Kanto, 1=Chubu, 2=Kansai, 3=Kyushu/Other)
        val regionCode = block[15].toInt() and 0x03

        return RawHistoryEntry(
            terminalTypeCode = terminalType,
            processTypeCode = processType,
            dateIso = dateIso,
            timeText = timeText,
            entryLineCode = if (isRetailOrVending) 0 else b6,
            entryStationCode = if (isRetailOrVending) 0 else b7,
            exitLineCode = if (isRetailOrVending) 0 else b8,
            exitStationCode = if (isRetailOrVending) 0 else b9,
            balanceYen = balanceYen,
            sequenceNumber = sequenceNumber,
            regionCode = regionCode,
        )
    }

    /**
     * Parses a card's IDm, raw 0x090F history blocks, and optional 0x008B attribute block
     * into a high-level [ScannedIcCard].
     */
    fun parseCardData(
        idm: ByteArray,
        historyBlocks: List<ByteArray>,
        attributeBlock: ByteArray? = null,
        scannedAtEpochMillis: Long = System.currentTimeMillis(),
        isDemo: Boolean = false,
        locationHintsBySequence: Map<Int, String> = emptyMap(),
    ): ScannedIcCard {
        val rawEntries = historyBlocks.mapNotNull { parseHistoryBlock(it) }

        val transactions = rawEntries.mapIndexed { index, entry ->
            val previousBalance = rawEntries.getOrNull(index + 1)?.balanceYen
            val deltaYen = when {
                previousBalance != null -> entry.balanceYen - previousBalance
                entry.processTypeCode == 0x07 -> entry.balanceYen // Card Issue
                else -> null
            }

            val (category, actionLabel) = classifyAction(entry.terminalTypeCode, entry.processTypeCode)
            val terminalLabel = describeTerminal(entry.terminalTypeCode)
            val locationHint = locationHintsBySequence[entry.sequenceNumber] ?: buildCodeHint(entry, category)

            IcTransaction(
                sequenceNumber = entry.sequenceNumber,
                dateIso = entry.dateIso,
                timeText = entry.timeText,
                terminalTypeCode = entry.terminalTypeCode,
                processTypeCode = entry.processTypeCode,
                terminalLabel = terminalLabel,
                actionLabel = actionLabel,
                category = category,
                regionCode = entry.regionCode,
                entryLineCode = entry.entryLineCode,
                entryStationCode = entry.entryStationCode,
                exitLineCode = entry.exitLineCode,
                exitStationCode = entry.exitStationCode,
                balanceYen = entry.balanceYen,
                deltaYen = deltaYen,
                locationHint = locationHint,
            )
        }

        val fallbackAttributeBalance = attributeBlock
            ?.takeIf { it.size >= 13 }
            ?.let { (it[11].toInt() and 0xFF) or ((it[12].toInt() and 0xFF) shl 8) }

        val balanceYen = transactions.firstOrNull()?.balanceYen ?: fallbackAttributeBalance ?: 0

        val dominantRegion = transactions
            .groupingBy { it.regionCode }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key ?: 0

        val suggestedBrand = suggestBrandForRegion(dominantRegion)

        return ScannedIcCard(
            idmHex = idm.toHexString(),
            systemCodeHex = "0003",
            balanceYen = balanceYen,
            regionCode = dominantRegion,
            suggestedBrand = suggestedBrand,
            transactions = transactions,
            scannedAtEpochMillis = scannedAtEpochMillis,
            isDemo = isDemo,
        )
    }

    fun suggestBrandForRegion(regionCode: Int): IcCardBrand = when (regionCode) {
        0 -> IcCardBrand.SUICA
        1 -> IcCardBrand.TOICA
        2 -> IcCardBrand.ICOCA
        3 -> IcCardBrand.SUGOCA
        else -> IcCardBrand.OTHER
    }

    fun describeTerminal(terminalCode: Int): String = when (terminalCode) {
        0x03 -> "Fare Adjustment"
        0x05 -> "On-board Bus/Tram"
        0x07, 0x08 -> "Ticket Vending Machine"
        0x09 -> "Deposit Machine"
        0x12, 0x13 -> "Ticket Office"
        0x14 -> "Ticket Office (Auto)"
        0x16 -> "Ticket Gate"
        0x17 -> "Simple Ticket Gate"
        0x18 -> "Ticket Office"
        0x1A -> "Gate Terminal"
        0x1B -> "Mobile Terminal"
        0x1C -> "Transfer Gate"
        0x1D -> "Transfer Machine"
        0x1F -> "Simple Deposit"
        0x46 -> "View Altte ATM"
        0x48 -> "Mobile Charge"
        0xC7 -> "Retail POS"
        0xC8 -> "Vending Machine"
        else -> "Terminal 0x${terminalCode.toString(16).uppercase().padStart(2, '0')}"
    }

    fun classifyAction(terminalCode: Int, processCode: Int): Pair<TransactionCategory, String> {
        return when (processCode) {
            0x01 -> TransactionCategory.TRAIN to "Train Fare"
            0x02 -> TransactionCategory.TOP_UP to "Charge / Top-up"
            0x03 -> TransactionCategory.TRAIN to "Ticket Purchase"
            0x04 -> TransactionCategory.ADJUSTMENT to "Fare Adjustment"
            0x05 -> TransactionCategory.ADJUSTMENT to "Exit Adjustment"
            0x06 -> TransactionCategory.TRAIN to "Window Exit"
            0x07 -> TransactionCategory.ISSUE to "Card Issue"
            0x08 -> TransactionCategory.ADJUSTMENT to "Deduction"
            0x0D, 0x0F -> TransactionCategory.BUS to "Bus / Tram"
            0x11 -> TransactionCategory.TRAIN to "Reissue"
            0x13 -> TransactionCategory.TRAIN to "Shinkansen Gate"
            0x14, 0x15 -> TransactionCategory.TOP_UP to "Auto-Charge"
            0x1F -> TransactionCategory.TOP_UP to "Deposit"
            0x23 -> TransactionCategory.TRAIN to "Bus/Rail Transfer"
            0x46 -> {
                if (terminalCode == 0xC8) {
                    TransactionCategory.VENDING to "Vending Machine"
                } else {
                    TransactionCategory.SHOPPING to "IC Payment"
                }
            }
            0x48 -> TransactionCategory.SHOPPING to "IC Points Payment"
            0x49 -> TransactionCategory.TOP_UP to "Cash Charge (POS)"
            0x4A -> TransactionCategory.SHOPPING to "Retail Refund"
            0x4B -> TransactionCategory.SHOPPING to "Store Purchase"
            0xC6 -> TransactionCategory.TOP_UP to "Cash Charge"
            0xCB -> TransactionCategory.SHOPPING to "IC Purchase"
            else -> when (terminalCode) {
                0x05 -> TransactionCategory.BUS to "Bus / Tram"
                0xC7 -> TransactionCategory.SHOPPING to "IC Payment"
                0xC8 -> TransactionCategory.VENDING to "Vending Machine"
                else -> TransactionCategory.OTHER to "IC Transaction"
            }
        }
    }

    private fun buildCodeHint(entry: RawHistoryEntry, category: TransactionCategory): String? {
        if (category != TransactionCategory.TRAIN && category != TransactionCategory.ADJUSTMENT) {
            return null
        }
        val hasEntry = entry.entryLineCode != 0 || entry.entryStationCode != 0
        val hasExit = entry.exitLineCode != 0 || entry.exitStationCode != 0
        if (!hasEntry && !hasExit) return null

        val entryHex = String.format(Locale.US, "%02X-%02X", entry.entryLineCode, entry.entryStationCode)
        val exitHex = String.format(Locale.US, "%02X-%02X", entry.exitLineCode, entry.exitStationCode)
        return if (hasEntry && hasExit) {
            "Station $entryHex -> $exitHex"
        } else if (hasEntry) {
            "Station $entryHex"
        } else {
            "Station $exitHex"
        }
    }
}

fun ByteArray.toHexString(): String =
    joinToString(separator = "") { byte -> "%02X".format(Locale.US, byte.toInt() and 0xFF) }
