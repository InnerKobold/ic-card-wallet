package com.iccardwallet.app.data

import com.iccardwallet.app.model.IcCardBrand
import com.iccardwallet.app.model.IcTransaction
import com.iccardwallet.app.model.SavedIcCard
import com.iccardwallet.app.model.TransactionCategory
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Atomic JSON file persistence for saved Japanese IC cards.
 */
class JsonFileCardStorage(private val file: File) : CardStorage {

    override fun loadCards(): List<SavedIcCard> {
        if (!file.exists()) return emptyList()
        val raw = runCatching { file.readText() }.getOrNull() ?: return emptyList()
        if (raw.isBlank()) return emptyList()

        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    parseCard(obj)?.let(::add)
                }
            }
        }.getOrDefault(emptyList())
    }

    override fun saveCards(cards: List<SavedIcCard>) {
        file.parentFile?.mkdirs()
        val array = JSONArray()
        cards.forEach { card ->
            array.put(serializeCard(card))
        }
        val tmpFile = File(file.parentFile, "${file.name}.tmp")
        tmpFile.writeText(array.toString(2))
        if (!tmpFile.renameTo(file)) {
            file.writeText(array.toString(2))
            tmpFile.delete()
        }
    }

    private fun serializeCard(card: SavedIcCard): JSONObject {
        val txArray = JSONArray()
        card.transactions.forEach { tx ->
            txArray.put(serializeTransaction(tx))
        }
        return JSONObject().apply {
            put("idmHex", card.idmHex)
            put("nickname", card.nickname)
            put("brand", card.brand.name)
            put("balanceYen", card.balanceYen)
            put("regionCode", card.regionCode)
            put("lastScannedAtEpochMillis", card.lastScannedAtEpochMillis)
            put("createdAtEpochMillis", card.createdAtEpochMillis)
            put("isDemo", card.isDemo)
            put("transactions", txArray)
        }
    }

    private fun serializeTransaction(tx: IcTransaction): JSONObject = JSONObject().apply {
        put("sequenceNumber", tx.sequenceNumber)
        put("dateIso", tx.dateIso)
        if (tx.timeText != null) put("timeText", tx.timeText) else put("timeText", JSONObject.NULL)
        put("terminalTypeCode", tx.terminalTypeCode)
        put("processTypeCode", tx.processTypeCode)
        put("terminalLabel", tx.terminalLabel)
        put("actionLabel", tx.actionLabel)
        put("category", tx.category.name)
        put("regionCode", tx.regionCode)
        put("entryLineCode", tx.entryLineCode)
        put("entryStationCode", tx.entryStationCode)
        put("exitLineCode", tx.exitLineCode)
        put("exitStationCode", tx.exitStationCode)
        put("balanceYen", tx.balanceYen)
        if (tx.deltaYen != null) put("deltaYen", tx.deltaYen) else put("deltaYen", JSONObject.NULL)
        if (tx.locationHint != null) put("locationHint", tx.locationHint) else put("locationHint", JSONObject.NULL)
    }

    private fun parseCard(obj: JSONObject): SavedIcCard? {
        val idmHex = obj.optString("idmHex", "").trim()
        if (idmHex.isEmpty()) return null

        val brandName = obj.optString("brand", IcCardBrand.OTHER.name)
        val brand = IcCardBrand.entries.firstOrNull { it.name == brandName } ?: IcCardBrand.OTHER
        val txArray = obj.optJSONArray("transactions") ?: JSONArray()
        val transactions = buildList {
            for (i in 0 until txArray.length()) {
                val txObj = txArray.optJSONObject(i) ?: continue
                parseTransaction(txObj)?.let(::add)
            }
        }

        return SavedIcCard(
            idmHex = idmHex,
            nickname = obj.optString("nickname", brand.displayName),
            brand = brand,
            balanceYen = obj.optInt("balanceYen", 0),
            regionCode = obj.optInt("regionCode", 0),
            lastScannedAtEpochMillis = obj.optLong("lastScannedAtEpochMillis", 0L),
            createdAtEpochMillis = obj.optLong("createdAtEpochMillis", 0L),
            transactions = transactions,
            isDemo = obj.optBoolean("isDemo", false),
        )
    }

    private fun parseTransaction(obj: JSONObject): IcTransaction? {
        val categoryName = obj.optString("category", TransactionCategory.OTHER.name)
        val category = TransactionCategory.entries.firstOrNull { it.name == categoryName }
            ?: TransactionCategory.OTHER

        return IcTransaction(
            sequenceNumber = obj.optInt("sequenceNumber", 0),
            dateIso = obj.optString("dateIso", ""),
            timeText = obj.optStringOrNull("timeText"),
            terminalTypeCode = obj.optInt("terminalTypeCode", 0),
            processTypeCode = obj.optInt("processTypeCode", 0),
            terminalLabel = obj.optString("terminalLabel", ""),
            actionLabel = obj.optString("actionLabel", ""),
            category = category,
            regionCode = obj.optInt("regionCode", 0),
            entryLineCode = obj.optInt("entryLineCode", 0),
            entryStationCode = obj.optInt("entryStationCode", 0),
            exitLineCode = obj.optInt("exitLineCode", 0),
            exitStationCode = obj.optInt("exitStationCode", 0),
            balanceYen = obj.optInt("balanceYen", 0),
            deltaYen = if (obj.isNull("deltaYen")) null else obj.optInt("deltaYen"),
            locationHint = obj.optStringOrNull("locationHint"),
        )
    }

    private fun JSONObject.optStringOrNull(key: String): String? {
        if (isNull(key)) return null
        val value = optString(key, "")
        return value.takeIf { it.isNotEmpty() }
    }
}
