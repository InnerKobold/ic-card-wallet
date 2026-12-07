package com.iccardwallet.app.data

import com.iccardwallet.app.model.IcCardBrand
import com.iccardwallet.app.nfc.DemoCardFactory
import com.iccardwallet.app.nfc.FelicaParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CardRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun saveCard_persistsToJsonAndReloadsCleanly() = runTest {
        val file = tempFolder.newFile("cards.json")
        val storage = JsonFileCardStorage(file)
        val repo = CardRepository(storage, ioDispatcher = Dispatchers.Unconfined)

        val scanned = DemoCardFactory.createDemoScan(
            DemoCardFactory.DemoPreset.ICOCA,
            scannedAtEpochMillis = 1_700_000_000_000L,
        )
        repo.saveOrUpdateScannedCard(scanned, nickname = "Osaka Trip", brand = IcCardBrand.ICOCA)

        val reloadedRepo = CardRepository(JsonFileCardStorage(file), ioDispatcher = Dispatchers.Unconfined)
        val loaded = reloadedRepo.cards.value
        assertEquals(1, loaded.size)
        assertEquals("Osaka Trip", loaded[0].nickname)
        assertEquals(IcCardBrand.ICOCA, loaded[0].brand)
        assertEquals(scanned.balanceYen, loaded[0].balanceYen)
        assertEquals(scanned.transactions.size, loaded[0].transactions.size)
    }

    @Test
    fun rescanningExistingCard_updatesBalanceAndMergesHistoryWithoutDuplicates() = runTest {
        val file = tempFolder.newFile("cards.json")
        val repo = CardRepository(JsonFileCardStorage(file), ioDispatcher = Dispatchers.Unconfined)

        val initialScan = DemoCardFactory.createDemoScan(
            DemoCardFactory.DemoPreset.SUICA,
            scannedAtEpochMillis = 1_700_000_000_000L,
        )
        val saved = repo.saveOrUpdateScannedCard(initialScan, nickname = "My Suica", brand = IcCardBrand.SUICA)

        val updatedScan = DemoCardFactory.simulateUpdatedScan(
            saved,
            scannedAtEpochMillis = 1_700_000_500_000L,
        )
        val afterRescan = repo.saveOrUpdateScannedCard(updatedScan, nickname = "My Suica", brand = IcCardBrand.SUICA)

        assertEquals(1, repo.cards.value.size)
        assertEquals(initialScan.createdAtSafeOrScan(), afterRescan.createdAtEpochMillis)
        assertEquals(initialScan.balanceYen - 210, afterRescan.balanceYen)
        assertEquals(initialScan.transactions.size + 1, afterRescan.transactions.size)

        // Verify unique sequence numbers across merged history
        val seqs = afterRescan.transactions.map { it.sequenceNumber }
        assertEquals(seqs.size, seqs.toSet().size)
    }

    @Test
    fun updateDetailsAndDelete_modifiesStorageCorrectly() = runTest {
        val file = tempFolder.newFile("cards.json")
        val repo = CardRepository(JsonFileCardStorage(file), ioDispatcher = Dispatchers.Unconfined)

        val pasmo = DemoCardFactory.createDemoScan(DemoCardFactory.DemoPreset.PASMO)
        val saved = repo.saveOrUpdateScannedCard(pasmo, nickname = "Old Name", brand = IcCardBrand.PASMO)

        repo.updateCardDetails(saved.idmHex, nickname = "Tokyo Metro", brand = IcCardBrand.SUICA)
        val updated = repo.findByIdm(saved.idmHex)
        assertNotNull(updated)
        assertEquals("Tokyo Metro", updated!!.nickname)
        assertEquals(IcCardBrand.SUICA, updated.brand)

        repo.deleteCard(saved.idmHex)
        assertNull(repo.findByIdm(saved.idmHex))
        assertTrue(repo.cards.value.isEmpty())
    }

    private fun com.iccardwallet.app.model.ScannedIcCard.createdAtSafeOrScan(): Long = scannedAtEpochMillis
}
