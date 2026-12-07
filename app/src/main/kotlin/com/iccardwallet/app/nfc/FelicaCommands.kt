package com.iccardwallet.app.nfc

/**
 * Pure-Kotlin FeliCa command builders and response parsers for Japanese transit IC cards
 * (Cybernet / System Code 0x0003).
 */
object FelicaCommands {
    const val SYSTEM_CODE_CYBERNET: Int = 0x0003
    const val SERVICE_HISTORY: Int = 0x090F
    const val SERVICE_ATTRIBUTE: Int = 0x008B

    const val CMD_POLLING: Byte = 0x00
    const val RESP_POLLING: Byte = 0x01
    const val CMD_READ_WITHOUT_ENCRYPTION: Byte = 0x06
    const val RESP_READ_WITHOUT_ENCRYPTION: Byte = 0x07

    const val BLOCK_SIZE: Int = 16

    data class PollingResult(
        val idm: ByteArray,
        val pmm: ByteArray,
        val requestData: ByteArray?,
    ) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is PollingResult) return false
            return idm.contentEquals(other.idm) &&
                pmm.contentEquals(other.pmm) &&
                ((requestData == null && other.requestData == null) ||
                    (requestData != null && other.requestData != null && requestData.contentEquals(other.requestData)))
        }

        override fun hashCode(): Int {
            var result = idm.contentHashCode()
            result = 31 * result + pmm.contentHashCode()
            result = 31 * result + (requestData?.contentHashCode() ?: 0)
            return result
        }
    }

    /**
     * Builds a FeliCa Polling (0x00) command frame.
     * Format: [len=0x06, 0x00, sysCodeHi, sysCodeLo, requestCode, timeSlot]
     */
    fun buildPollingCommand(
        systemCode: Int = SYSTEM_CODE_CYBERNET,
        requestCode: Int = 0x01,
        timeSlot: Int = 0x00,
    ): ByteArray {
        return byteArrayOf(
            0x06,
            CMD_POLLING,
            ((systemCode ushr 8) and 0xFF).toByte(),
            (systemCode and 0xFF).toByte(),
            (requestCode and 0xFF).toByte(),
            (timeSlot and 0xFF).toByte(),
        )
    }

    /**
     * Parses a FeliCa Polling Response (0x01).
     * Format: [len, 0x01, IDm(8), PMm(8), optional RequestData(2)]
     */
    fun parsePollingResponse(response: ByteArray): PollingResult? {
        if (response.size < 18) return null
        if (response[1] != RESP_POLLING) return null

        val idm = response.copyOfRange(2, 10)
        val pmm = response.copyOfRange(10, 18)
        val requestData = if (response.size >= 20) response.copyOfRange(18, 20) else null
        return PollingResult(idm = idm, pmm = pmm, requestData = requestData)
    }

    /**
     * Builds a FeliCa Read Without Encryption (0x06) command frame for a single service.
     * Note: Service code MUST be encoded in little-endian byte order!
     */
    fun buildReadWithoutEncryptionCommand(
        idm: ByteArray,
        serviceCode: Int,
        startBlock: Int,
        blockCount: Int,
    ): ByteArray {
        require(idm.size == 8) { "FeliCa IDm must be 8 bytes, got ${idm.size}" }
        require(blockCount in 1..15) { "blockCount must be between 1 and 15, got $blockCount" }
        require(startBlock >= 0) { "startBlock must be non-negative" }

        val length = 1 + 1 + 8 + 1 + 2 + 1 + (blockCount * 2)
        val packet = ByteArray(length)
        var idx = 0
        packet[idx++] = length.toByte()
        packet[idx++] = CMD_READ_WITHOUT_ENCRYPTION
        idm.copyInto(packet, destinationOffset = idx)
        idx += 8
        // Number of services = 1
        packet[idx++] = 0x01
        // Service code in little-endian
        packet[idx++] = (serviceCode and 0xFF).toByte()
        packet[idx++] = ((serviceCode ushr 8) and 0xFF).toByte()
        // Number of blocks
        packet[idx++] = blockCount.toByte()
        // 2-byte block list elements: [0x80 (2-byte descriptor, service index 0), blockNumber]
        for (i in 0 until blockCount) {
            packet[idx++] = 0x80.toByte()
            packet[idx++] = ((startBlock + i) and 0xFF).toByte()
        }
        return packet
    }

    /**
     * Parses a FeliCa Read Without Encryption Response (0x07).
     * Returns the list of 16-byte blocks, or null if invalid or status flags indicate an error.
     */
    fun parseReadWithoutEncryptionResponse(response: ByteArray): List<ByteArray>? {
        // Minimum error response is 12 bytes: [len, 0x07, IDm(8), status1, status2]
        if (response.size < 12) return null
        if (response[1] != RESP_READ_WITHOUT_ENCRYPTION) return null

        val statusFlag1 = response[10].toInt() and 0xFF
        val statusFlag2 = response[11].toInt() and 0xFF
        if (statusFlag1 != 0x00 || statusFlag2 != 0x00) return null

        if (response.size < 13) return null
        val blockCount = response[12].toInt() and 0xFF
        val expectedSize = 13 + blockCount * BLOCK_SIZE
        if (response.size < expectedSize) return null

        return List(blockCount) { blockIdx ->
            val offset = 13 + blockIdx * BLOCK_SIZE
            response.copyOfRange(offset, offset + BLOCK_SIZE)
        }
    }
}
