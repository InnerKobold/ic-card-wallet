package com.iccardwallet.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iccardwallet.app.data.CardRepository
import com.iccardwallet.app.data.JsonFileCardStorage
import com.iccardwallet.app.data.SharedPrefsNotificationSettingsStore
import com.iccardwallet.app.model.IcCardBrand
import com.iccardwallet.app.nfc.DemoCardFactory
import com.iccardwallet.app.notifications.AndroidIcCardNotifier
import com.iccardwallet.app.notifications.WorkManagerReminderScheduler
import com.iccardwallet.app.ui.NfcAvailability
import com.iccardwallet.app.ui.WalletUiState
import com.iccardwallet.app.ui.WalletViewModel
import com.iccardwallet.app.ui.components.OtaUpdateDialog
import com.iccardwallet.app.ui.screens.CardDetailScreen
import com.iccardwallet.app.ui.screens.FoldableWalletScreen
import com.iccardwallet.app.ui.screens.NotificationSettingsScreen
import com.iccardwallet.app.ui.screens.ScanCardSheet
import com.iccardwallet.app.ui.screens.WalletHomeScreen
import com.iccardwallet.app.ui.theme.ICCardWalletTheme
import com.iccardwallet.app.update.GitHubOtaUpdateClient
import com.iccardwallet.app.widget.IcCardWidgetProvider
import java.io.File

class MainActivity : ComponentActivity() {

    private val repository: CardRepository by lazy {
        CardRepository(
            storage = JsonFileCardStorage(File(filesDir, "saved_ic_cards.json")),
            onCardsChanged = { IcCardWidgetProvider.updateAllWidgets(applicationContext) },
        )
    }

    private val settingsStore: SharedPrefsNotificationSettingsStore by lazy {
        SharedPrefsNotificationSettingsStore(applicationContext)
    }

    private val cardNotifier: AndroidIcCardNotifier by lazy {
        AndroidIcCardNotifier(applicationContext)
    }

    private val reminderScheduler: WorkManagerReminderScheduler by lazy {
        WorkManagerReminderScheduler(applicationContext)
    }

    private val otaUpdateClient: GitHubOtaUpdateClient by lazy {
        GitHubOtaUpdateClient(applicationContext.cacheDir)
    }

    private val viewModel: WalletViewModel by viewModels {
        WalletViewModel.Factory(
            repository = repository,
            settingsStore = settingsStore,
            notifier = cardNotifier,
            reminderScheduler = reminderScheduler,
            otaUpdateClient = otaUpdateClient,
        )
    }

    private var nfcAdapter: NfcAdapter? = null
    private var pendingInstallApk: File? = null

    private val requestNotificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            viewModel.setHasNotificationPermission(granted)
            if (!granted) {
                openAppNotificationSettings()
            }
        }

    private val readerCallback = NfcAdapter.ReaderCallback { tag ->
        runOnUiThread {
            viewModel.onTagDiscovered(tag)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        nfcAdapter = NfcAdapter.getDefaultAdapter(this)
        refreshDeviceStatus()
        handleIntent(intent)

        enableEdgeToEdge()
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            ICCardWalletTheme {
                WalletApp(
                    uiState = uiState,
                    onOpenScanSheet = viewModel::openScanSheet,
                    onCloseScanSheet = viewModel::closeScanSheet,
                    onResetScan = viewModel::resetScanToListening,
                    onOpenSettings = viewModel::openSettings,
                    onCloseSettings = viewModel::closeSettings,
                    onSelectCard = { viewModel.selectCard(it) },
                    onOpenNfcSettings = ::openNfcSettings,
                    onRequestOrOpenNotificationPermission = ::requestOrOpenNotificationSettings,
                    onDemoPresetSelected = viewModel::onDemoPresetSelected,
                    onDemoRescanCard = viewModel::onDemoRescanCard,
                    onKantoBrandChosen = viewModel::onKantoBrandChosen,
                    onDraftNicknameChange = viewModel::onDraftNicknameChange,
                    onDraftBrandChange = viewModel::onDraftBrandChange,
                    onSaveScannedCard = viewModel::saveCurrentScannedCard,
                    onUpdateCardDetails = viewModel::updateCardDetails,
                    onDeleteCard = viewModel::deleteCard,
                    onAutoSaveChange = viewModel::setAutoSaveOnKnownCardScan,
                    onRescanReminderChange = viewModel::setRescanReminderEnabled,
                    onRescanIntervalHoursChange = viewModel::setRescanReminderIntervalHours,
                    onSendTestReminder = viewModel::sendTestRescanReminder,
                    onCheckForUpdates = { viewModel.checkForUpdates(manual = true) },
                    onDownloadUpdate = viewModel::startUpdateDownload,
                    onIgnoreUpdate = viewModel::ignoreAvailableUpdate,
                    onDismissUpdate = viewModel::dismissUpdateDialog,
                    onCancelUpdateDownload = viewModel::cancelUpdateDownload,
                    onInstallApk = ::installApk,
                    onOpenUrl = ::openUrl,
                    onConsumeSnackbar = viewModel::consumeSnackbar,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshDeviceStatus()
        val adapter = nfcAdapter
        if (adapter != null && adapter.isEnabled) {
            runCatching {
                adapter.enableReaderMode(
                    this,
                    readerCallback,
                    NfcAdapter.FLAG_READER_NFC_F or NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK,
                    null,
                )
            }
        }
        val queuedApk = pendingInstallApk
        if (queuedApk != null && packageManager.canRequestPackageInstalls()) {
            pendingInstallApk = null
            installApk(queuedApk)
        }
    }

    override fun onPause() {
        super.onPause()
        nfcAdapter?.let { adapter ->
            runCatching { adapter.disableReaderMode(this) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun refreshDeviceStatus() {
        val adapter = nfcAdapter
        val nfcStatus = when {
            adapter == null -> NfcAvailability.UNAVAILABLE
            adapter.isEnabled -> NfcAvailability.AVAILABLE_ENABLED
            else -> NfcAvailability.AVAILABLE_DISABLED
        }
        viewModel.updateNfcAvailability(nfcStatus)
        viewModel.setHasNotificationPermission(hasNotificationPermission())
    }

    private fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun requestOrOpenNotificationSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission()) {
            requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            openAppNotificationSettings()
        }
    }

    private fun openAppNotificationSettings() {
        val settingsIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        }
        if (settingsIntent.resolveActivity(packageManager) != null) {
            startActivity(settingsIntent)
        }
    }

    private fun installApk(apkFile: File) {
        if (!packageManager.canRequestPackageInstalls()) {
            pendingInstallApk = apkFile
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:$packageName"),
            )
            runCatching { startActivity(permIntent) }
            return
        }

        val apkUri = FileProvider.getUriForFile(this, "${packageName}.fileprovider", apkFile)
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { startActivity(installIntent) }
    }

    private fun openUrl(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        runCatching { startActivity(intent) }
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return

        if (intent.getBooleanExtra(AndroidIcCardNotifier.EXTRA_OPEN_SCAN, false)) {
            viewModel.closeSettings()
            viewModel.openScanSheet()
        }

        val notificationCardIdm = intent.getStringExtra(AndroidIcCardNotifier.EXTRA_CARD_IDM)
        if (!notificationCardIdm.isNullOrBlank()) {
            viewModel.closeSettings()
            viewModel.selectCard(notificationCardIdm)
        }

        if (intent.action != NfcAdapter.ACTION_TECH_DISCOVERED) {
            return
        }
        val tag: Tag? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(NfcAdapter.EXTRA_TAG, Tag::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(NfcAdapter.EXTRA_TAG)
        }
        if (tag != null) {
            viewModel.onTagDiscovered(tag)
        }
    }

    private fun openNfcSettings() {
        val intent = Intent(Settings.ACTION_NFC_SETTINGS)
        if (intent.resolveActivity(packageManager) != null) {
            startActivity(intent)
        } else {
            startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
        }
    }
}

@Composable
fun WalletApp(
    uiState: WalletUiState,
    onOpenScanSheet: () -> Unit,
    onCloseScanSheet: () -> Unit,
    onResetScan: () -> Unit,
    onOpenSettings: () -> Unit,
    onCloseSettings: () -> Unit,
    onSelectCard: (String?) -> Unit,
    onOpenNfcSettings: () -> Unit,
    onRequestOrOpenNotificationPermission: () -> Unit,
    onDemoPresetSelected: (DemoCardFactory.DemoPreset) -> Unit,
    onDemoRescanCard: (String) -> Unit,
    onKantoBrandChosen: (IcCardBrand) -> Unit,
    onDraftNicknameChange: (String) -> Unit,
    onDraftBrandChange: (IcCardBrand) -> Unit,
    onSaveScannedCard: () -> Unit,
    onUpdateCardDetails: (String, String, IcCardBrand) -> Unit,
    onDeleteCard: (String) -> Unit,
    onAutoSaveChange: (Boolean) -> Unit,
    onRescanReminderChange: (Boolean) -> Unit,
    onRescanIntervalHoursChange: (Int) -> Unit,
    onSendTestReminder: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onIgnoreUpdate: () -> Unit,
    onDismissUpdate: () -> Unit,
    onCancelUpdateDownload: () -> Unit,
    onInstallApk: (File) -> Unit,
    onOpenUrl: (String) -> Unit,
    onConsumeSnackbar: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            onConsumeSnackbar()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isTwoPane = maxWidth >= 600.dp
        val selectedCard = uiState.selectedCard

        when {
            uiState.isSettingsOpen -> {
                BackHandler {
                    onCloseSettings()
                }
                NotificationSettingsScreen(
                    settings = uiState.notificationSettings,
                    hasNotificationPermission = uiState.hasNotificationPermission,
                    otaUpdateState = uiState.otaUpdateState,
                    currentVersionName = uiState.currentVersionName,
                    snackbarHostState = snackbarHostState,
                    onBack = onCloseSettings,
                    onAutoSaveChange = onAutoSaveChange,
                    onRescanReminderChange = onRescanReminderChange,
                    onRescanIntervalHoursChange = onRescanIntervalHoursChange,
                    onRequestPermissionClick = onRequestOrOpenNotificationPermission,
                    onSendTestReminderClick = onSendTestReminder,
                    onCheckForUpdatesClick = onCheckForUpdates,
                )
            }

            isTwoPane -> {
                FoldableWalletScreen(
                    savedCards = uiState.savedCards,
                    selectedCard = selectedCard,
                    nfcAvailability = uiState.nfcAvailability,
                    hasNotificationPermission = uiState.hasNotificationPermission,
                    rescanReminderEnabled = uiState.notificationSettings.rescanReminderEnabled,
                    snackbarHostState = snackbarHostState,
                    onSelectCard = { card -> onSelectCard(card.idmHex) },
                    onScanClick = onOpenScanSheet,
                    onDemoClick = { onDemoPresetSelected(DemoCardFactory.DemoPreset.SUICA) },
                    onNfcStatusClick = {
                        if (uiState.nfcAvailability == NfcAvailability.AVAILABLE_DISABLED) {
                            onOpenNfcSettings()
                        } else {
                            onOpenScanSheet()
                        }
                    },
                    onOpenSettingsClick = onOpenSettings,
                    onRequestNotificationPermission = onRequestOrOpenNotificationPermission,
                    onSimulateRescanClick = { card -> onDemoRescanCard(card.idmHex) },
                    onSaveDetails = { card, nickname, brand ->
                        onUpdateCardDetails(card.idmHex, nickname, brand)
                    },
                    onDeleteCard = { card -> onDeleteCard(card.idmHex) },
                )
            }

            selectedCard != null -> {
                BackHandler(enabled = uiState.savedCards.size > 1) {
                    onSelectCard(null)
                }
                CardDetailScreen(
                    card = selectedCard,
                    nfcAvailability = uiState.nfcAvailability,
                    snackbarHostState = snackbarHostState,
                    onBack = { onSelectCard(null) },
                    onRescanClick = onOpenScanSheet,
                    onSimulateRescanClick = { onDemoRescanCard(selectedCard.idmHex) },
                    onSaveDetails = { nickname, brand ->
                        onUpdateCardDetails(selectedCard.idmHex, nickname, brand)
                    },
                    onDeleteCard = { onDeleteCard(selectedCard.idmHex) },
                )
            }

            else -> {
                WalletHomeScreen(
                    savedCards = uiState.savedCards,
                    nfcAvailability = uiState.nfcAvailability,
                    hasNotificationPermission = uiState.hasNotificationPermission,
                    rescanReminderEnabled = uiState.notificationSettings.rescanReminderEnabled,
                    snackbarHostState = snackbarHostState,
                    onScanClick = onOpenScanSheet,
                    onDemoClick = { onDemoPresetSelected(DemoCardFactory.DemoPreset.SUICA) },
                    onNfcStatusClick = {
                        if (uiState.nfcAvailability == NfcAvailability.AVAILABLE_DISABLED) {
                            onOpenNfcSettings()
                        } else {
                            onOpenScanSheet()
                        }
                    },
                    onOpenSettingsClick = onOpenSettings,
                    onRequestNotificationPermission = onRequestOrOpenNotificationPermission,
                    onCardClick = { card -> onSelectCard(card.idmHex) },
                )
            }
        }
    }

    if (uiState.isScanSheetOpen) {
        ScanCardSheet(
            scanState = uiState.scanState,
            nfcAvailability = uiState.nfcAvailability,
            onDismiss = onCloseScanSheet,
            onOpenNfcSettings = onOpenNfcSettings,
            onDemoPresetSelected = onDemoPresetSelected,
            onKantoBrandChosen = onKantoBrandChosen,
            onDraftNicknameChange = onDraftNicknameChange,
            onDraftBrandChange = onDraftBrandChange,
            onSaveCard = onSaveScannedCard,
            onScanAnother = onResetScan,
        )
    }

    OtaUpdateDialog(
        state = uiState.otaUpdateState,
        currentVersionName = uiState.currentVersionName,
        onDownloadClick = onDownloadUpdate,
        onIgnoreClick = onIgnoreUpdate,
        onDismissClick = onDismissUpdate,
        onCancelDownloadClick = onCancelUpdateDownload,
        onInstallApkClick = onInstallApk,
        onOpenReleasePageClick = onOpenUrl,
    )
}
