package com.iccardwallet.app.nfc

import android.nfc.Tag
import android.nfc.tech.NfcF
import com.iccardwallet.app.model.ScannedIcCard
import java.io.IOException

/**
 * Reads Japanese transit IC cards over Android NFC FeliCa ([NfcF]).
 */
object NfcFelicaReader {

    sealed class NfcReadResult {
        data class Success(val card: ScannedIcCard) : NfcReadResult()
        data class NotTransitIcCard(val reason: String) : NfcReadResult()
        data class Error(val message: String) : NfcReadResult()
    }

    private const val TRANSCEIVE_TIMEOUT_MS = 2000
    private const val MAX_HISTORY_BLOCKS = 20
    private const val BATCH_SIZE = 10

    fun readTag(tag: Tag): NfcReadResult {
        val nfcF = NfcF.get(tag)
            ?: return NfcReadResult.NotTransitIcCard("This NFC tag does not support FeliCa (NfcF).")

        return try {
            nfcF.timeout = TRANSCEIVE_TIMEOUT_MS
            nfcF.connect()

            // Always poll System Code 0x0003 (Cybernet) first because multi-system cards
            // (Mobile Suica, Apple Pay, credit-linked cards) use a different IDm per system.
            val pollingCmd = FelicaCommands.buildPollingCommand(FelicaCommands.SYSTEM_CODE_CYBERNET)
            val pollingResp = try {
                nfcF.transceive(pollingCmd)
            } catch (_: IOException) {
                null
            }

            val polled = pollingResp?.let { FelicaCommands.parsePollingResponse(it) }
            val activeIdm = when {
                polled != null -> polled.idm
                isCybernetSystemCode(nfcF.systemCode) && tag.id.size == 8 -> tag.id
                else -> {
                    return NfcReadResult.NotTransitIcCard(
                        "Not a Japanese transit IC card (System Code 0x0003 did not respond)."
                    )
                }
            }

            // Optional attribute block (0x008B) used as fallback balance if history is empty.
            val attributeBlock = runCatching {
                val attrCmd = FelicaCommands.buildReadWithoutEncryptionCommand(
                    idm = activeIdm,
                    serviceCode = FelicaCommands.SERVICE_ATTRIBUTE,
                    startBlock = 0,
                    blockCount = 1,
                )
                FelicaCommands.parseReadWithoutEncryptionResponse(nfcF.transceive(attrCmd))?.firstOrNull()
            }.getOrNull()

            // Read 0x090F transaction history in batches of 10 blocks (0..9, then 10..19)
            // with single-block fallback so cards with fewer than 20 blocks still succeed.
            val historyBlocks = readHistoryBlocks(nfcF, activeIdm)

            if (historyBlocks.isEmpty() && attributeBlock == null) {
                return NfcReadResult.Error(
                    "Card detected, but reading transaction blocks failed. Hold the card steady and try again."
                )
            }

            val scanned = FelicaParser.parseCardData(
                idm = activeIdm,
                historyBlocks = historyBlocks,
                attributeBlock = attributeBlock,
                scannedAtEpochMillis = System.currentTimeMillis(),
                isDemo = false,
            )
            NfcReadResult.Success(scanned)
        } catch (e: SecurityException) {
            NfcReadResult.Error("NFC permission error: ${e.localizedMessage ?: "Permission denied"}")
        } catch (e: IOException) {
            NfcReadResult.Error("Lost connection to card. Keep the card steady against the back of your phone.")
        } catch (e: Exception) {
            NfcReadResult.Error("Failed to read card: ${e.localizedMessage ?: "Unknown error"}")
        } finally {
            runCatching { nfcF.close() }
        }
    }

    private fun readHistoryBlocks(nfcF: NfcF, idm: ByteArray): List<ByteArray> {
        val collected = mutableListOf<ByteArray>()
        var start = 0
        while (start < MAX_HISTORY_BLOCKS) {
            val count = minOf(BATCH_SIZE, MAX_HISTORY_BLOCKS - start)
            val batchCmd = FelicaCommands.buildReadWithoutEncryptionCommand(
                idm = idm,
                serviceCode = FelicaCommands.SERVICE_HISTORY,
                startBlock = start,
                blockCount = count,
            )
            val batchBlocks = runCatching {
                FelicaCommands.parseReadWithoutEncryptionResponse(nfcF.transceive(batchCmd))
            }.getOrNull()

            if (batchBlocks != null) {
                collected.addAll(batchBlocks)
                if (batchBlocks.size < count) break
                start += count
            } else {
                // Fall back to reading one block at a time from `start` until the card stops returning blocks.
                for (blockIndex in start until (start + count)) {
                    val singleCmd = FelicaCommands.buildReadWithoutEncryptionCommand(
                        idm = idm,
                        serviceCode = FelicaCommands.SERVICE_HISTORY,
                        startBlock = blockIndex,
                        blockCount = 1,
                    )
                    val singleBlock = runCatching {
                        FelicaCommands.parseReadWithoutEncryptionResponse(nfcF.transceive(singleCmd))?.firstOrNull()
                    }.getOrNull()
                    if (singleBlock != null) {
                        collected.add(singleBlock)
                    } else {
                        return collected
                    }
                }
                start += count
            }
        }
        return collected
    }

    private fun isCybernetSystemCode(systemCode: ByteArray?): Boolean {
        return systemCode != null &&
            systemCode.size == 2 &&
            (systemCode[0].toInt() and 0xFF) == 0x00 &&
            (systemCode[1].toInt() and 0xFF) == 0x03
    }
}
