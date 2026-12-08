package com.iccardwallet.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.iccardwallet.app.model.IcCardBrand
import com.iccardwallet.app.model.SavedIcCard
import com.iccardwallet.app.nfc.DemoCardFactory
import com.iccardwallet.app.ui.NfcAvailability
import com.iccardwallet.app.ui.components.IcCardVisual
import com.iccardwallet.app.ui.components.OneUiActionRow
import com.iccardwallet.app.ui.components.OneUiGroupCard
import com.iccardwallet.app.ui.components.OneUiPillButton
import com.iccardwallet.app.ui.components.OneUiSecondaryPillButton
import com.iccardwallet.app.ui.components.OneUiSectionHeader
import com.iccardwallet.app.ui.components.formatRelativeScan
import com.iccardwallet.app.ui.components.formatYen
import com.iccardwallet.app.ui.theme.ICCardWalletTheme

/**
 * Samsung One UI two-pane layout optimized for unfolded foldables and tablets:
 * left pane lists saved IC cards; right pane shows the selected card's balance and transactions.
 */
@Composable
fun FoldableWalletScreen(
    savedCards: List<SavedIcCard>,
    selectedCard: SavedIcCard?,
    nfcAvailability: NfcAvailability,
    hasNotificationPermission: Boolean,
    transactionAlertsEnabled: Boolean,
    snackbarHostState: SnackbarHostState,
    onSelectCard: (SavedIcCard) -> Unit,
    onScanClick: () -> Unit,
    onDemoClick: () -> Unit,
    onNfcStatusClick: () -> Unit,
    onOpenSettingsClick: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onSimulateRescanClick: (SavedIcCard) -> Unit,
    onSaveDetails: (SavedIcCard, String, IcCardBrand) -> Unit,
    onDeleteCard: (SavedIcCard) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeCard = selectedCard ?: savedCards.firstOrNull()
    var showEditDialog by remember(activeCard?.idmHex) { mutableStateOf(false) }
    var showDeleteDialog by remember(activeCard?.idmHex) { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            // Left Master Pane: Cards & Scan Controls
            Column(
                modifier = Modifier
                    .weight(0.42f)
                    .widthIn(min = 290.dp, max = 440.dp)
                    .fillMaxHeight(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "IC Card Wallet",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Suica • PASMO • ICOCA",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    FoldableNfcPill(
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
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (!hasNotificationPermission && transactionAlertsEnabled) {
                        item(key = "perm_banner") {
                            OneUiGroupCard {
                                OneUiActionRow(
                                    title = "Turn on transaction alerts",
                                    subtitle = "Allow notifications for scan activity",
                                    trailingText = "Allow",
                                    leadingIcon = Icons.Rounded.NotificationsActive,
                                    onClick = onRequestNotificationPermission,
                                )
                            }
                        }
                    }

                    if (savedCards.isNotEmpty()) {
                        val totalYen = savedCards.sumOf { it.balanceYen }
                        item(key = "overview") {
                            OneUiGroupCard {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text(
                                            text = "Total balance",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = formatYen(totalYen),
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(50),
                                    ) {
                                        Text(
                                            text = if (savedCards.size == 1) "1 card" else "${savedCards.size} cards",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "cards_label") {
                            OneUiSectionHeader(title = "Saved cards")
                        }

                        items(
                            items = savedCards,
                            key = { it.idmHex },
                        ) { card ->
                            val isSelected = activeCard?.idmHex.equals(card.idmHex, ignoreCase = true)
                            val borderMod = if (isSelected) {
                                Modifier.border(
                                    width = 3.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(24.dp),
                                )
                            } else {
                                Modifier
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp)
                                    .then(borderMod),
                            ) {
                                IcCardVisual(
                                    brand = card.brand,
                                    nickname = card.nickname,
                                    balanceYen = card.balanceYen,
                                    maskedIdm = card.maskedIdm(),
                                    subtitleRight = formatRelativeScan(card.lastScannedAtEpochMillis),
                                    isDemo = card.isDemo,
                                    onClick = { onSelectCard(card) },
                                )
                            }
                        }
                    } else {
                        item(key = "left_empty") {
                            OneUiGroupCard {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "No cards saved yet",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = "Scan a card or try a Demo Scan to see its balance and history on the right.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    OneUiPillButton(
                        text = "Scan IC card",
                        icon = Icons.Rounded.Nfc,
                        onClick = onScanClick,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            VerticalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            // Right Detail Pane: Selected Card Balance, Metadata & Transactions
            Column(
                modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight(),
            ) {
                if (activeCard != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeCard.nickname,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${activeCard.brand.displayName} • ${activeCard.regionName()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { showEditDialog = true }) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit card details",
                                tint = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete card",
                                tint = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }

                    CardDetailBody(
                        card = activeCard,
                        nfcAvailability = nfcAvailability,
                        onRescanClick = onScanClick,
                        onSimulateRescanClick = { onSimulateRescanClick(activeCard) },
                        bottomPadding = 24.dp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        OneUiGroupCard(modifier = Modifier.widthIn(max = 420.dp)) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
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
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Ready for your IC card",
                                    style = MaterialTheme.typography.titleLarge,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Hold a Suica, PASMO, or ICOCA against your phone or launch a Demo Scan to view balance and trip history here.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(modifier = Modifier.height(20.dp))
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
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp),
        )
    }

    if (showEditDialog && activeCard != null) {
        EditCardDialog(
            initialNickname = activeCard.nickname,
            initialBrand = activeCard.brand,
            onDismiss = { showEditDialog = false },
            onSave = { nickname, brand ->
                onSaveDetails(activeCard, nickname, brand)
                showEditDialog = false
            },
        )
    }

    if (showDeleteDialog && activeCard != null) {
        DeleteCardDialog(
            cardNickname = activeCard.nickname,
            onDismiss = { showDeleteDialog = false },
            onConfirmDelete = {
                showDeleteDialog = false
                onDeleteCard(activeCard)
            },
        )
    }
}

@Composable
private fun FoldableNfcPill(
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
            "Demo",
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
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Contactless,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Preview(widthDp = 840, heightDp = 720, showBackground = true)
@Composable
private fun FoldableWalletPreview() {
    val suica = DemoCardFactory.createDemoScan(DemoCardFactory.DemoPreset.SUICA)
    val pasmo = DemoCardFactory.createDemoScan(DemoCardFactory.DemoPreset.PASMO)
    val card1 = SavedIcCard(
        idmHex = suica.idmHex,
        nickname = "Tokyo Suica",
        brand = IcCardBrand.SUICA,
        balanceYen = suica.balanceYen,
        regionCode = suica.regionCode,
        lastScannedAtEpochMillis = suica.scannedAtEpochMillis,
        createdAtEpochMillis = suica.scannedAtEpochMillis,
        transactions = suica.transactions,
        isDemo = true,
    )
    val card2 = SavedIcCard(
        idmHex = pasmo.idmHex,
        nickname = "Commuter PASMO",
        brand = IcCardBrand.PASMO,
        balanceYen = pasmo.balanceYen,
        regionCode = pasmo.regionCode,
        lastScannedAtEpochMillis = pasmo.scannedAtEpochMillis - 3_600_000,
        createdAtEpochMillis = pasmo.scannedAtEpochMillis - 86_400_000,
        transactions = pasmo.transactions,
        isDemo = true,
    )
    ICCardWalletTheme {
        FoldableWalletScreen(
            savedCards = listOf(card1, card2),
            selectedCard = card1,
            nfcAvailability = NfcAvailability.AVAILABLE_ENABLED,
            hasNotificationPermission = true,
            transactionAlertsEnabled = true,
            snackbarHostState = SnackbarHostState(),
            onSelectCard = {},
            onScanClick = {},
            onDemoClick = {},
            onNfcStatusClick = {},
            onOpenSettingsClick = {},
            onRequestNotificationPermission = {},
            onSimulateRescanClick = {},
            onSaveDetails = { _, _, _ -> },
            onDeleteCard = {},
        )
    }
}
