package com.iccardwallet.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.iccardwallet.app.model.IcCardBrand
import com.iccardwallet.app.model.SavedIcCard
import com.iccardwallet.app.nfc.DemoCardFactory
import com.iccardwallet.app.ui.NfcAvailability
import com.iccardwallet.app.ui.components.IcCardVisual
import com.iccardwallet.app.ui.components.OneUiActionRow
import com.iccardwallet.app.ui.components.OneUiCollapsingScaffold
import com.iccardwallet.app.ui.components.OneUiGroupCard
import com.iccardwallet.app.ui.components.OneUiInsetDivider
import com.iccardwallet.app.ui.components.OneUiPillButton
import com.iccardwallet.app.ui.components.OneUiSecondaryPillButton
import com.iccardwallet.app.ui.components.OneUiSectionHeader
import com.iccardwallet.app.ui.components.formatRelativeScan
import com.iccardwallet.app.ui.components.formatYen
import com.iccardwallet.app.ui.theme.ICCardWalletTheme

@Composable
fun WalletHomeScreen(
    savedCards: List<SavedIcCard>,
    nfcAvailability: NfcAvailability,
    hasNotificationPermission: Boolean,
    transactionAlertsEnabled: Boolean,
    snackbarHostState: SnackbarHostState,
    onScanClick: () -> Unit,
    onDemoClick: () -> Unit,
    onNfcStatusClick: () -> Unit,
    onOpenSettingsClick: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onCardClick: (SavedIcCard) -> Unit,
    modifier: Modifier = Modifier,
) {
    OneUiCollapsingScaffold(
        title = "IC Card Wallet",
        subtitle = "Suica • PASMO • ICOCA",
        modifier = modifier,
        snackbarHostState = snackbarHostState,
        actions = {
            NfcToolbarPill(
                availability = nfcAvailability,
                onClick = onNfcStatusClick,
            )
            Box {
                IconButton(onClick = onOpenSettingsClick) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Alerts & scanning settings",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                if (!hasNotificationPermission && transactionAlertsEnabled) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 10.dp, end = 10.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.error),
                    )
                }
            }
        },
        floatingBar = {
            OneUiPillButton(
                text = "Scan IC card",
                icon = Icons.Rounded.Nfc,
                onClick = onScanClick,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) { scaffoldPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 6.dp,
                bottom = scaffoldPadding.calculateBottomPadding() + 12.dp,
            ),
        ) {
            if (!hasNotificationPermission && transactionAlertsEnabled) {
                item(key = "notif_permission_banner") {
                    OneUiGroupCard(modifier = Modifier.padding(bottom = 8.dp)) {
                        OneUiActionRow(
                            title = "Turn on transaction alerts",
                            subtitle = "Allow notifications so scans show bank-style charge alerts",
                            trailingText = "Allow",
                            leadingIcon = Icons.Rounded.NotificationsActive,
                            onClick = onRequestNotificationPermission,
                        )
                    }
                }
            }

            if (savedCards.isEmpty()) {
                item(key = "empty_state") {
                    OneUiEmptyWalletBlock(
                        nfcAvailability = nfcAvailability,
                        onScanClick = onScanClick,
                        onDemoClick = onDemoClick,
                    )
                }

                item(key = "alerts_shortcut_empty") {
                    OneUiSectionHeader(title = "Preferences")
                    OneUiGroupCard {
                        OneUiActionRow(
                            title = "Alerts & scanning",
                            subtitle = if (transactionAlertsEnabled) {
                                "Bank-style alerts enabled on card scan"
                            } else {
                                "Transaction alerts paused"
                            },
                            leadingIcon = Icons.Rounded.NotificationsNone,
                            showChevron = true,
                            onClick = onOpenSettingsClick,
                        )
                    }
                }
            } else {
                val totalYen = savedCards.sumOf { it.balanceYen }
                item(key = "summary_block") {
                    OneUiSectionHeader(title = "Overview")
                    OneUiGroupCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = "Total balance",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = formatYen(totalYen),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(50),
                            ) {
                                Text(
                                    text = if (savedCards.size == 1) "1 card" else "${savedCards.size} cards",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                )
                            }
                        }

                        OneUiInsetDivider(startIndent = 72.dp)

                        OneUiActionRow(
                            title = "Alerts & scanning",
                            subtitle = if (transactionAlertsEnabled) {
                                "Notify on every detected fare or top-up"
                            } else {
                                "Transaction alerts off"
                            },
                            leadingIcon = Icons.Rounded.NotificationsActive,
                            showChevron = true,
                            onClick = onOpenSettingsClick,
                        )
                    }
                }

                item(key = "cards_header") {
                    OneUiSectionHeader(title = "Saved cards")
                }

                items(
                    items = savedCards,
                    key = { it.idmHex },
                ) { card ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        IcCardVisual(
                            brand = card.brand,
                            nickname = card.nickname,
                            balanceYen = card.balanceYen,
                            maskedIdm = card.maskedIdm(),
                            subtitleRight = formatRelativeScan(card.lastScannedAtEpochMillis),
                            isDemo = card.isDemo,
                            onClick = { onCardClick(card) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NfcToolbarPill(
    availability: NfcAvailability,
    onClick: () -> Unit,
) {
    val (label, container, content) = when (availability) {
        NfcAvailability.AVAILABLE_ENABLED -> Triple(
            "NFC Ready",
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
        )
        NfcAvailability.AVAILABLE_DISABLED -> Triple(
            "Enable NFC",
            MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
            MaterialTheme.colorScheme.error,
        )
        NfcAvailability.UNAVAILABLE -> Triple(
            "Demo Ready",
            MaterialTheme.colorScheme.surfaceContainer,
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    Surface(
        onClick = onClick,
        color = container,
        contentColor = content,
        shape = RoundedCornerShape(50),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Contactless,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun OneUiEmptyWalletBlock(
    nfcAvailability: NfcAvailability,
    onScanClick: () -> Unit,
    onDemoClick: () -> Unit,
) {
    OneUiGroupCard(modifier = Modifier.padding(top = 8.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Train,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(36.dp),
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "No IC cards saved",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = when (nfcAvailability) {
                    NfcAvailability.AVAILABLE_ENABLED ->
                        "Hold your Suica, PASMO, or ICOCA against the back of your phone to view its balance, save it, and track future trips."
                    NfcAvailability.AVAILABLE_DISABLED ->
                        "Turn on NFC in Settings to scan a physical card, or try a Demo Scan below."
                    NfcAvailability.UNAVAILABLE ->
                        "No NFC hardware detected on this device. Try a Demo Scan to preview cards and transaction alerts."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(22.dp))

            OneUiPillButton(
                text = "Scan IC card",
                icon = Icons.Rounded.Nfc,
                onClick = onScanClick,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(10.dp))

            OneUiSecondaryPillButton(
                text = "Try demo Suica",
                icon = Icons.Rounded.PlayCircleOutline,
                onClick = onDemoClick,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun OneUiHomeEmptyPreview() {
    ICCardWalletTheme {
        WalletHomeScreen(
            savedCards = emptyList(),
            nfcAvailability = NfcAvailability.AVAILABLE_ENABLED,
            hasNotificationPermission = false,
            transactionAlertsEnabled = true,
            snackbarHostState = SnackbarHostState(),
            onScanClick = {},
            onDemoClick = {},
            onNfcStatusClick = {},
            onOpenSettingsClick = {},
            onRequestNotificationPermission = {},
            onCardClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun OneUiHomePopulatedDarkPreview() {
    val suica = DemoCardFactory.createDemoScan(DemoCardFactory.DemoPreset.SUICA)
    val pasmo = DemoCardFactory.createDemoScan(DemoCardFactory.DemoPreset.PASMO)
    val cards = listOf(
        SavedIcCard(
            idmHex = suica.idmHex,
            nickname = "Tokyo Suica",
            brand = IcCardBrand.SUICA,
            balanceYen = suica.balanceYen,
            regionCode = suica.regionCode,
            lastScannedAtEpochMillis = suica.scannedAtEpochMillis,
            createdAtEpochMillis = suica.scannedAtEpochMillis,
            transactions = suica.transactions,
            isDemo = false,
        ),
        SavedIcCard(
            idmHex = pasmo.idmHex,
            nickname = "Commuter PASMO",
            brand = IcCardBrand.PASMO,
            balanceYen = pasmo.balanceYen,
            regionCode = pasmo.regionCode,
            lastScannedAtEpochMillis = pasmo.scannedAtEpochMillis - 3_600_000,
            createdAtEpochMillis = pasmo.scannedAtEpochMillis - 86_400_000,
            transactions = pasmo.transactions,
            isDemo = true,
        ),
    )
    ICCardWalletTheme(darkTheme = true) {
        WalletHomeScreen(
            savedCards = cards,
            nfcAvailability = NfcAvailability.AVAILABLE_ENABLED,
            hasNotificationPermission = true,
            transactionAlertsEnabled = true,
            snackbarHostState = SnackbarHostState(),
            onScanClick = {},
            onDemoClick = {},
            onNfcStatusClick = {},
            onOpenSettingsClick = {},
            onRequestNotificationPermission = {},
            onCardClick = {},
        )
    }
}
