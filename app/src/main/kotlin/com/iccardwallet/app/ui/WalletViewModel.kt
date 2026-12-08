package com.iccardwallet.app.ui

import android.nfc.Tag
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.iccardwallet.app.data.CardRepository
import com.iccardwallet.app.data.InMemoryNotificationSettingsStore
import com.iccardwallet.app.data.NotificationSettings
import com.iccardwallet.app.data.NotificationSettingsStore
import com.iccardwallet.app.model.IcCardBrand
import com.iccardwallet.app.model.IcTransaction
import com.iccardwallet.app.model.SavedIcCard
import com.iccardwallet.app.model.ScannedIcCard
import com.iccardwallet.app.nfc.DemoCardFactory
import com.iccardwallet.app.nfc.NfcFelicaReader
import com.iccardwallet.app.notifications.CardAlertNotifier
import com.iccardwallet.app.notifications.NoOpCardAlertNotifier
import com.iccardwallet.app.notifications.NoOpReminderScheduler
import com.iccardwallet.app.notifications.ReminderScheduler
import com.iccardwallet.app.notifications.RescanReminderLogic
import com.iccardwallet.app.notifications.TransactionDiff
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class NfcAvailability {
    AVAILABLE_ENABLED,
    AVAILABLE_DISABLED,
    UNAVAILABLE,
}

sealed interface ScanUiState {
    data object Listening : ScanUiState
    data object Reading : ScanUiState
    data class Scanned(
        val scannedCard: ScannedIcCard,
        val existingCard: SavedIcCard?,
        val draftNickname: String,
        val draftBrand: IcCardBrand,
        val newTransactions: List<IcTransaction> = emptyList(),
        val alreadySavedAndNotified: Boolean = false,
        val notificationCountSent: Int = 0,
    ) : ScanUiState
    data class Error(val message: String) : ScanUiState
}

data class WalletUiState(
    val savedCards: List<SavedIcCard> = emptyList(),
    val selectedCardIdm: String? = null,
    val nfcAvailability: NfcAvailability = NfcAvailability.UNAVAILABLE,
    val isScanSheetOpen: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val scanState: ScanUiState = ScanUiState.Listening,
    val notificationSettings: NotificationSettings = NotificationSettings(),
    val hasNotificationPermission: Boolean = true,
    val snackbarMessage: String? = null,
) {
    val selectedCard: SavedIcCard?
        get() = selectedCardIdm?.let { idm ->
            savedCards.firstOrNull { it.idmHex.equals(idm, ignoreCase = true) }
        }
}

class WalletViewModel(
    private val repository: CardRepository,
    private val settingsStore: NotificationSettingsStore = InMemoryNotificationSettingsStore(),
    private val notifier: CardAlertNotifier = NoOpCardAlertNotifier(),
    private val reminderScheduler: ReminderScheduler = NoOpReminderScheduler(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        WalletUiState(
            savedCards = repository.cards.value,
            selectedCardIdm = repository.cards.value.singleOrNull()?.idmHex,
            notificationSettings = settingsStore.load(),
        )
    )
    val uiState: StateFlow<WalletUiState> = _uiState.asStateFlow()

    init {
        reminderScheduler.syncSchedule(_uiState.value.notificationSettings)
        viewModelScope.launch {
            repository.cards.collect { cards ->
                _uiState.update { state ->
                    val currentSelectedExists = state.selectedCardIdm?.let { idm ->
                        cards.any { it.idmHex.equals(idm, ignoreCase = true) }
                    } ?: false
                    val nextSelected = when {
                        currentSelectedExists -> state.selectedCardIdm
                        cards.size == 1 -> cards.first().idmHex
                        else -> null
                    }
                    state.copy(
                        savedCards = cards,
                        selectedCardIdm = nextSelected,
                    )
                }
            }
        }
    }

    fun updateNfcAvailability(availability: NfcAvailability) {
        _uiState.update { it.copy(nfcAvailability = availability) }
    }

    fun setHasNotificationPermission(granted: Boolean) {
        _uiState.update { it.copy(hasNotificationPermission = granted) }
    }

    fun openScanSheet() {
        _uiState.update {
            it.copy(
                isScanSheetOpen = true,
                scanState = ScanUiState.Listening,
            )
        }
    }

    fun closeScanSheet() {
        _uiState.update {
            it.copy(
                isScanSheetOpen = false,
                scanState = ScanUiState.Listening,
            )
        }
    }

    fun resetScanToListening() {
        _uiState.update { it.copy(scanState = ScanUiState.Listening) }
    }

    fun openSettings() {
        _uiState.update { it.copy(isSettingsOpen = true) }
    }

    fun closeSettings() {
        _uiState.update { it.copy(isSettingsOpen = false) }
    }

    fun selectCard(idmHex: String?) {
        _uiState.update { it.copy(selectedCardIdm = idmHex) }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun onTagDiscovered(tag: Tag) {
        _uiState.update {
            it.copy(
                isScanSheetOpen = true,
                scanState = ScanUiState.Reading,
            )
        }
        viewModelScope.launch {
            val result = withContext(ioDispatcher) {
                NfcFelicaReader.readTag(tag)
            }
            when (result) {
                is NfcFelicaReader.NfcReadResult.Success -> presentScannedCard(result.card)
                is NfcFelicaReader.NfcReadResult.NotTransitIcCard -> {
                    _uiState.update { it.copy(scanState = ScanUiState.Error(result.reason)) }
                }
                is NfcFelicaReader.NfcReadResult.Error -> {
                    _uiState.update { it.copy(scanState = ScanUiState.Error(result.message)) }
                }
            }
        }
    }

    fun onDemoPresetSelected(preset: DemoCardFactory.DemoPreset) {
        val scanned = DemoCardFactory.createDemoScan(preset)
        _uiState.update { it.copy(isScanSheetOpen = true) }
        presentScannedCard(scanned, defaultNicknameOverride = preset.defaultNickname)
    }

    fun onDemoRescanCard(idmHex: String) {
        val existing = repository.findByIdm(idmHex) ?: return
        val scanned = DemoCardFactory.simulateUpdatedScan(existing)
        _uiState.update { it.copy(isScanSheetOpen = true) }
        presentScannedCard(scanned)
    }

    private fun presentScannedCard(
        scanned: ScannedIcCard,
        defaultNicknameOverride: String? = null,
    ) {
        val existing = repository.findByIdm(scanned.idmHex)
        val draftBrand = existing?.brand ?: scanned.suggestedBrand
        val draftNickname = existing?.nickname
            ?: defaultNicknameOverride
            ?: draftBrand.displayName
        val newTransactions = TransactionDiff.findNewTransactions(existing, scanned)
        val settings = _uiState.value.notificationSettings

        if (existing != null && settings.autoSaveOnKnownCardScan) {
            viewModelScope.launch {
                val updated = repository.saveOrUpdateScannedCard(
                    scanned = scanned,
                    nickname = existing.nickname,
                    brand = existing.brand,
                )
                val plan = TransactionDiff.buildNotificationPlan(
                    cardIdmHex = updated.idmHex,
                    cardNickname = updated.nickname,
                    previousBalanceYen = existing.balanceYen,
                    newBalanceYen = scanned.balanceYen,
                    newTransactions = newTransactions,
                    settings = settings,
                )
                val sentCount = notifier.notifyPlan(plan)
                _uiState.update {
                    it.copy(
                        isScanSheetOpen = true,
                        scanState = ScanUiState.Scanned(
                            scannedCard = scanned,
                            existingCard = existing,
                            draftNickname = updated.nickname,
                            draftBrand = updated.brand,
                            newTransactions = newTransactions,
                            alreadySavedAndNotified = true,
                            notificationCountSent = sentCount,
                        ),
                    )
                }
            }
        } else {
            _uiState.update {
                it.copy(
                    isScanSheetOpen = true,
                    scanState = ScanUiState.Scanned(
                        scannedCard = scanned,
                        existingCard = existing,
                        draftNickname = draftNickname,
                        draftBrand = draftBrand,
                        newTransactions = newTransactions,
                        alreadySavedAndNotified = false,
                        notificationCountSent = 0,
                    ),
                )
            }
        }
    }

    fun onDraftNicknameChange(nickname: String) {
        _uiState.update { state ->
            val current = state.scanState as? ScanUiState.Scanned ?: return@update state
            state.copy(scanState = current.copy(draftNickname = nickname))
        }
    }

    fun onDraftBrandChange(brand: IcCardBrand) {
        _uiState.update { state ->
            val current = state.scanState as? ScanUiState.Scanned ?: return@update state
            val shouldUpdateNickname = current.existingCard == null &&
                (current.draftNickname.isBlank() || IcCardBrand.entries.any { it.displayName == current.draftNickname })
            state.copy(
                scanState = current.copy(
                    draftBrand = brand,
                    draftNickname = if (shouldUpdateNickname) brand.displayName else current.draftNickname,
                )
            )
        }
    }

    fun saveCurrentScannedCard() {
        val current = _uiState.value.scanState as? ScanUiState.Scanned ?: return
        viewModelScope.launch {
            if (current.alreadySavedAndNotified) {
                val cleanNick = current.draftNickname.trim().ifEmpty { current.draftBrand.displayName }
                val existing = current.existingCard
                if (existing != null && (cleanNick != existing.nickname || current.draftBrand != existing.brand)) {
                    repository.updateCardDetails(
                        idmHex = current.scannedCard.idmHex,
                        nickname = cleanNick,
                        brand = current.draftBrand,
                    )
                }
                _uiState.update {
                    it.copy(
                        isScanSheetOpen = false,
                        scanState = ScanUiState.Listening,
                        selectedCardIdm = current.scannedCard.idmHex.uppercase(),
                        snackbarMessage = "Updated $cleanNick",
                    )
                }
                return@launch
            }

            val wasExisting = current.existingCard != null
            val saved = repository.saveOrUpdateScannedCard(
                scanned = current.scannedCard,
                nickname = current.draftNickname,
                brand = current.draftBrand,
            )
            val plan = TransactionDiff.buildNotificationPlan(
                cardIdmHex = saved.idmHex,
                cardNickname = saved.nickname,
                previousBalanceYen = current.existingCard?.balanceYen,
                newBalanceYen = current.scannedCard.balanceYen,
                newTransactions = current.newTransactions,
                settings = _uiState.value.notificationSettings,
            )
            notifier.notifyPlan(plan)

            _uiState.update {
                it.copy(
                    isScanSheetOpen = false,
                    scanState = ScanUiState.Listening,
                    selectedCardIdm = saved.idmHex,
                    snackbarMessage = if (wasExisting) {
                        "Updated ${saved.nickname}"
                    } else {
                        "Saved ${saved.nickname} to wallet"
                    },
                )
            }
        }
    }

    fun updateCardDetails(idmHex: String, nickname: String, brand: IcCardBrand) {
        viewModelScope.launch {
            repository.updateCardDetails(idmHex, nickname, brand)
            _uiState.update { it.copy(snackbarMessage = "Card details updated") }
        }
    }

    fun deleteCard(idmHex: String) {
        viewModelScope.launch {
            repository.deleteCard(idmHex)
            _uiState.update {
                it.copy(
                    selectedCardIdm = if (it.selectedCardIdm.equals(idmHex, ignoreCase = true)) null else it.selectedCardIdm,
                    snackbarMessage = "Card removed from wallet",
                )
            }
        }
    }

    fun setTransactionAlertsEnabled(enabled: Boolean) {
        updateSettings { it.copy(transactionAlertsEnabled = enabled) }
    }

    fun setAutoSaveOnKnownCardScan(enabled: Boolean) {
        updateSettings { it.copy(autoSaveOnKnownCardScan = enabled) }
    }

    fun setLowBalanceAlertsEnabled(enabled: Boolean) {
        updateSettings { it.copy(lowBalanceAlertsEnabled = enabled) }
    }

    fun setLowBalanceThreshold(thresholdYen: Int) {
        updateSettings { it.copy(lowBalanceThresholdYen = thresholdYen) }
    }

    fun setRescanReminderEnabled(enabled: Boolean) {
        val next = updateSettings { it.copy(rescanReminderEnabled = enabled) }
        reminderScheduler.syncSchedule(next)
    }

    fun setRescanReminderIntervalHours(hours: Int) {
        val clamped = RescanReminderLogic.clampReminderHours(hours)
        val next = updateSettings { it.copy(rescanReminderIntervalHours = clamped) }
        reminderScheduler.syncSchedule(next)
    }

    fun sendTestAlert() {
        val sent = notifier.sendTestTransactionAlert()
        _uiState.update {
            it.copy(
                snackbarMessage = if (sent) {
                    "Test transaction notification sent"
                } else {
                    "Enable notification permission to receive alerts"
                }
            )
        }
    }

    fun sendTestRescanReminder() {
        val sent = notifier.sendTestRescanReminder(_uiState.value.savedCards)
        _uiState.update {
            it.copy(
                snackbarMessage = if (sent) {
                    "Test rescan reminder sent"
                } else {
                    "Enable notification permission to receive reminders"
                }
            )
        }
    }

    private fun updateSettings(transform: (NotificationSettings) -> NotificationSettings): NotificationSettings {
        val next = transform(_uiState.value.notificationSettings)
        settingsStore.save(next)
        _uiState.update { it.copy(notificationSettings = next) }
        return next
    }

    class Factory(
        private val repository: CardRepository,
        private val settingsStore: NotificationSettingsStore,
        private val notifier: CardAlertNotifier,
        private val reminderScheduler: ReminderScheduler,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(WalletViewModel::class.java)) {
                return WalletViewModel(
                    repository = repository,
                    settingsStore = settingsStore,
                    notifier = notifier,
                    reminderScheduler = reminderScheduler,
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
