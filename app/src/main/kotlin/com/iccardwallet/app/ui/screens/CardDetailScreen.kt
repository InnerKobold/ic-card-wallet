package com.iccardwallet.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.iccardwallet.app.model.IcCardBrand
import com.iccardwallet.app.model.SavedIcCard
import com.iccardwallet.app.nfc.DemoCardFactory
import com.iccardwallet.app.ui.NfcAvailability
import com.iccardwallet.app.ui.components.IcCardVisual
import com.iccardwallet.app.ui.components.OneUiCollapsingScaffold
import com.iccardwallet.app.ui.components.OneUiGroupCard
import com.iccardwallet.app.ui.components.OneUiInsetDivider
import com.iccardwallet.app.ui.components.OneUiPillButton
import com.iccardwallet.app.ui.components.OneUiSecondaryPillButton
import com.iccardwallet.app.ui.components.OneUiSectionHeader
import com.iccardwallet.app.ui.components.TransactionRow
import com.iccardwallet.app.ui.components.formatScanTimestamp
import com.iccardwallet.app.ui.theme.ICCardWalletTheme

@Composable
fun CardDetailScreen(
    card: SavedIcCard,
    nfcAvailability: NfcAvailability,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onRescanClick: () -> Unit,
    onSimulateRescanClick: () -> Unit,
    onSaveDetails: (nickname: String, brand: IcCardBrand) -> Unit,
    onDeleteCard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showEditDialog by remember(card.idmHex) { mutableStateOf(false) }
    var showDeleteDialog by remember(card.idmHex) { mutableStateOf(false) }

    OneUiCollapsingScaffold(
        title = card.nickname,
        subtitle = "${card.brand.displayName} • ${card.regionName()}",
        onNavigateBack = onBack,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
        actions = {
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
        },
    ) { scaffoldPadding ->
        CardDetailBody(
            card = card,
            nfcAvailability = nfcAvailability,
            onRescanClick = onRescanClick,
            onSimulateRescanClick = onSimulateRescanClick,
            bottomPadding = scaffoldPadding.calculateBottomPadding() + 16.dp,
            modifier = Modifier.fillMaxSize(),
        )
    }

    if (showEditDialog) {
        EditCardDialog(
            initialNickname = card.nickname,
            initialBrand = card.brand,
            onDismiss = { showEditDialog = false },
            onSave = { nickname, brand ->
                onSaveDetails(nickname, brand)
                showEditDialog = false
            },
        )
    }

    if (showDeleteDialog) {
        DeleteCardDialog(
            cardNickname = card.nickname,
            onDismiss = { showDeleteDialog = false },
            onConfirmDelete = {
                showDeleteDialog = false
                onDeleteCard()
            },
        )
    }
}

@Composable
fun CardDetailBody(
    card: SavedIcCard,
    nfcAvailability: NfcAvailability,
    onRescanClick: () -> Unit,
    onSimulateRescanClick: () -> Unit,
    bottomPadding: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(
            top = 6.dp,
            bottom = bottomPadding,
        ),
    ) {
        item(key = "hero_card") {
            Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                IcCardVisual(
                    brand = card.brand,
                    nickname = card.nickname,
                    balanceYen = card.balanceYen,
                    maskedIdm = card.maskedIdm(),
                    subtitleRight = card.regionName(),
                    isDemo = card.isDemo,
                )
            }
        }

        item(key = "actions") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OneUiPillButton(
                    text = "Re-scan card",
                    icon = Icons.Rounded.Nfc,
                    onClick = onRescanClick,
                    modifier = Modifier.weight(1f),
                )
                if (card.isDemo || nfcAvailability != NfcAvailability.AVAILABLE_ENABLED) {
                    OneUiSecondaryPillButton(
                        text = "Simulate trip",
                        icon = Icons.Rounded.Refresh,
                        onClick = onSimulateRescanClick,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        item(key = "metadata") {
            OneUiSectionHeader(title = "Card details")
            OneUiGroupCard {
                DetailRow(label = "Card type", value = "${card.brand.displayName} (${card.brand.japaneseName})")
                OneUiInsetDivider()
                DetailRow(label = "Region", value = card.regionName())
                OneUiInsetDivider()
                DetailRow(label = "FeliCa IDm", value = card.idmHex, isMono = true)
                OneUiInsetDivider()
                DetailRow(label = "Last scanned", value = formatScanTimestamp(card.lastScannedAtEpochMillis))
            }
        }

        item(key = "history_header") {
            OneUiSectionHeader(title = "Recent activity (${card.transactions.size})")
        }

        if (card.transactions.isEmpty()) {
            item(key = "empty_history") {
                OneUiGroupCard {
                    Text(
                        text = "No transaction records found on this card.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
        } else {
            item(key = "transactions_group") {
                OneUiGroupCard {
                    card.transactions.forEachIndexed { index, tx ->
                        TransactionRow(transaction = tx)
                        if (index < card.transactions.lastIndex) {
                            OneUiInsetDivider(startIndent = 70.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    isMono: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            fontFamily = if (isMono) FontFamily.Monospace else FontFamily.Default,
        )
    }
}

@Composable
fun EditCardDialog(
    initialNickname: String,
    initialBrand: IcCardBrand,
    onDismiss: () -> Unit,
    onSave: (String, IcCardBrand) -> Unit,
) {
    var nickname by remember { mutableStateOf(initialNickname) }
    var selectedBrand by remember { mutableStateOf(initialBrand) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text("Edit card") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    value = nickname,
                    onValueChange = { nickname = it },
                    label = { Text("Card nickname") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Card brand",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(IcCardBrand.entries) { brand ->
                            FilterChip(
                                selected = selectedBrand == brand,
                                onClick = { selectedBrand = brand },
                                shape = RoundedCornerShape(50),
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(Color(brand.primaryColorHex))
                                    )
                                },
                                label = { Text(brand.displayName) },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(nickname, selectedBrand) },
                shape = RoundedCornerShape(50),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
fun DeleteCardDialog(
    cardNickname: String,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text("Remove $cardNickname?") },
        text = {
            Text("This deletes the saved balance and history snapshot from your phone. You can always scan the physical card again later.")
        },
        confirmButton = {
            TextButton(onClick = onConfirmDelete) {
                Text(
                    text = "Remove",
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Preview(showBackground = true)
@Composable
private fun OneUiCardDetailPreview() {
    val scanned = DemoCardFactory.createDemoScan(DemoCardFactory.DemoPreset.SUICA)
    val card = SavedIcCard(
        idmHex = scanned.idmHex,
        nickname = "Tokyo Suica",
        brand = IcCardBrand.SUICA,
        balanceYen = scanned.balanceYen,
        regionCode = scanned.regionCode,
        lastScannedAtEpochMillis = scanned.scannedAtEpochMillis,
        createdAtEpochMillis = scanned.scannedAtEpochMillis,
        transactions = scanned.transactions,
        isDemo = true,
    )
    ICCardWalletTheme {
        CardDetailScreen(
            card = card,
            nfcAvailability = NfcAvailability.UNAVAILABLE,
            snackbarHostState = SnackbarHostState(),
            onBack = {},
            onRescanClick = {},
            onSimulateRescanClick = {},
            onSaveDetails = { _, _ -> },
            onDeleteCard = {},
        )
    }
}
