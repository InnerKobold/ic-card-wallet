package com.iccardwallet.app.data

import com.iccardwallet.app.model.IcCardBrand
import com.iccardwallet.app.model.IcTransaction
import com.iccardwallet.app.model.SavedIcCard
import com.iccardwallet.app.model.ScannedIcCard
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class CardRepository(
    private val storage: CardStorage,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val onCardsChanged: () -> Unit = {},
) {
    private val lock = Any()
    private val _cards = MutableStateFlow(loadSorted())
    val cards: StateFlow<List<SavedIcCard>> = _cards.asStateFlow()

    private fun loadSorted(): List<SavedIcCard> =
        storage.loadCards().sortedByDescending { it.lastScannedAtEpochMillis }

    fun findByIdm(idmHex: String): SavedIcCard? =
        _cards.value.firstOrNull { it.idmHex.equals(idmHex, ignoreCase = true) }

    suspend fun saveOrUpdateScannedCard(
        scanned: ScannedIcCard,
        nickname: String,
        brand: IcCardBrand,
    ): SavedIcCard = withContext(ioDispatcher) {
        val cleanNickname = nickname.trim().ifEmpty { brand.displayName }
        synchronized(lock) {
            val current = _cards.value.toMutableList()
            val existingIndex = current.indexOfFirst {
                it.idmHex.equals(scanned.idmHex, ignoreCase = true)
            }
            val saved = if (existingIndex >= 0) {
                val existing = current[existingIndex]
                val mergedTransactions = mergeTransactions(
                    incoming = scanned.transactions,
                    existing = existing.transactions,
                )
                existing.copy(
                    nickname = cleanNickname,
                    brand = brand,
                    balanceYen = scanned.balanceYen,
                    regionCode = scanned.regionCode,
                    lastScannedAtEpochMillis = scanned.scannedAtEpochMillis,
                    transactions = mergedTransactions,
                    isDemo = existing.isDemo || scanned.isDemo,
                ).also { current[existingIndex] = it }
            } else {
                SavedIcCard(
                    idmHex = scanned.idmHex.uppercase(),
                    nickname = cleanNickname,
                    brand = brand,
                    balanceYen = scanned.balanceYen,
                    regionCode = scanned.regionCode,
                    lastScannedAtEpochMillis = scanned.scannedAtEpochMillis,
                    createdAtEpochMillis = scanned.scannedAtEpochMillis,
                    transactions = scanned.transactions.take(MAX_STORED_TRANSACTIONS),
                    isDemo = scanned.isDemo,
                ).also { current.add(it) }
            }

            val sorted = current.sortedByDescending { it.lastScannedAtEpochMillis }
            storage.saveCards(sorted)
            _cards.value = sorted
            onCardsChanged()
            saved
        }
    }

    suspend fun updateCardDetails(
        idmHex: String,
        nickname: String,
        brand: IcCardBrand,
    ) = withContext(ioDispatcher) {
        val cleanNickname = nickname.trim().ifEmpty { brand.displayName }
        synchronized(lock) {
            val updated = _cards.value.map { card ->
                if (card.idmHex.equals(idmHex, ignoreCase = true)) {
                    card.copy(nickname = cleanNickname, brand = brand)
                } else {
                    card
                }
            }
            storage.saveCards(updated)
            _cards.value = updated
            onCardsChanged()
        }
    }

    suspend fun deleteCard(idmHex: String) = withContext(ioDispatcher) {
        synchronized(lock) {
            val updated = _cards.value.filterNot { it.idmHex.equals(idmHex, ignoreCase = true) }
            storage.saveCards(updated)
            _cards.value = updated
            onCardsChanged()
        }
    }

    private fun mergeTransactions(
        incoming: List<IcTransaction>,
        existing: List<IcTransaction>,
    ): List<IcTransaction> {
        val seenKeys = HashSet<TransactionKey>()
        val merged = ArrayList<IcTransaction>(incoming.size + existing.size)
        for (tx in incoming) {
            val key = TransactionKey(tx.sequenceNumber, tx.dateIso, tx.balanceYen)
            if (seenKeys.add(key)) {
                merged.add(tx)
            }
        }
        for (tx in existing) {
            val key = TransactionKey(tx.sequenceNumber, tx.dateIso, tx.balanceYen)
            if (seenKeys.add(key)) {
                merged.add(tx)
            }
        }
        return merged.take(MAX_STORED_TRANSACTIONS)
    }

    private data class TransactionKey(
        val sequenceNumber: Int,
        val dateIso: String,
        val balanceYen: Int,
    )

    companion object {
        const val MAX_STORED_TRANSACTIONS = 100
    }
}
