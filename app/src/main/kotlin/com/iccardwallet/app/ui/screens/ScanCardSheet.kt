package com.iccardwallet.app.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iccardwallet.app.model.IcCardBrand
import com.iccardwallet.app.nfc.DemoCardFactory
import com.iccardwallet.app.ui.NfcAvailability
import com.iccardwallet.app.ui.ScanUiState
import com.iccardwallet.app.ui.components.IcCardVisual
import com.iccardwallet.app.ui.components.OneUiInsetDivider
import com.iccardwallet.app.ui.components.OneUiPillButton
import com.iccardwallet.app.ui.components.OneUiSecondaryPillButton
import com.iccardwallet.app.ui.components.TransactionRow
import com.iccardwallet.app.ui.components.formatSignedYen
import com.iccardwallet.app.ui.components.formatYen
import com.iccardwallet.app.ui.theme.ICCardWalletTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanCardSheet(
    scanState: ScanUiState,
    nfcAvailability: NfcAvailability,
    onDismiss: () -> Unit,
    onOpenNfcSettings: () -> Unit,
    onDemoPresetSelected: (DemoCardFactory.DemoPreset) -> Unit,
    onKantoBrandChosen: (IcCardBrand) -> Unit,
    onDraftNicknameChange: (String) -> Unit,
    onDraftBrandChange: (IcCardBrand) -> Unit,
    onSaveCard: () -> Unit,
    onScanAnother: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        ScanCardSheetContent(
            scanState = scanState,
            nfcAvailability = nfcAvailability,
            onOpenNfcSettings = onOpenNfcSettings,
            onDemoPresetSelected = onDemoPresetSelected,
            onKantoBrandChosen = onKantoBrandChosen,
            onDraftNicknameChange = onDraftNicknameChange,
            onDraftBrandChange = onDraftBrandChange,
            onSaveCard = onSaveCard,
            onScanAnother = onScanAnother,
        )
    }
}

@Composable
fun ScanCardSheetContent(
    scanState: ScanUiState,
    nfcAvailability: NfcAvailability,
    onOpenNfcSettings: () -> Unit,
    onDemoPresetSelected: (DemoCardFactory.DemoPreset) -> Unit,
    onKantoBrandChosen: (IcCardBrand) -> Unit,
    onDraftNicknameChange: (String) -> Unit,
    onDraftBrandChange: (IcCardBrand) -> Unit,
    onSaveCard: () -> Unit,
    onScanAnother: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        when (scanState) {
            is ScanUiState.Listening -> {
                ListeningContent(
                    nfcAvailability = nfcAvailability,
                    onOpenNfcSettings = onOpenNfcSettings,
                    onDemoPresetSelected = onDemoPresetSelected,
                )
            }
            is ScanUiState.Reading -> {
                ReadingContent()
            }
            is ScanUiState.ChooseKantoBrand -> {
                ChooseKantoBrandContent(
                    state = scanState,
                    onKantoBrandChosen = onKantoBrandChosen,
                    onScanAnother = onScanAnother,
                )
            }
            is ScanUiState.Scanned -> {
                ScannedContent(
                    state = scanState,
                    onDraftNicknameChange = onDraftNicknameChange,
                    onDraftBrandChange = onDraftBrandChange,
                    onSaveCard = onSaveCard,
                    onScanAnother = onScanAnother,
                )
            }
            is ScanUiState.Error -> {
                ErrorContent(
                    message = scanState.message,
                    onTryAgain = onScanAnother,
                    onDemoPresetSelected = onDemoPresetSelected,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ListeningContent(
    nfcAvailability: NfcAvailability,
    onOpenNfcSettings: () -> Unit,
    onDemoPresetSelected: (DemoCardFactory.DemoPreset) -> Unit,
) {
    val transition = rememberInfiniteTransition(label = "nfcPulse")
    val pulseScale by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseScale",
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(92.dp)
                .scale(pulseScale)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
        ) {
            Icon(
                imageVector = Icons.Rounded.Contactless,
                contentDescription = "NFC ready",
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(46.dp),
            )
        }

        Text(
            text = when (nfcAvailability) {
                NfcAvailability.AVAILABLE_ENABLED -> "Ready to scan IC card"
                NfcAvailability.AVAILABLE_DISABLED -> "NFC is turned off"
                NfcAvailability.UNAVAILABLE -> "Demo scan mode"
            },
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )

        Text(
            text = when (nfcAvailability) {
                NfcAvailability.AVAILABLE_ENABLED ->
                    "Hold your Suica, PASMO, or ICOCA flat against the back of your phone for 1–2 seconds."
                NfcAvailability.AVAILABLE_DISABLED ->
                    "Enable NFC in Settings to read a physical IC card, or pick a Demo Card below to test."
                NfcAvailability.UNAVAILABLE ->
                    "NFC hardware was not detected on this device or emulator. Pick a Demo Card below to test scanning."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        if (nfcAvailability == NfcAvailability.AVAILABLE_DISABLED) {
            OneUiSecondaryPillButton(
                text = "Open NFC settings",
                icon = Icons.Rounded.Settings,
                onClick = onOpenNfcSettings,
            )
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Simulator / Demo scan",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Generates real FeliCa 16-byte blocks for testing:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    DemoCardFactory.DemoPreset.entries.forEach { preset ->
                        AssistChip(
                            onClick = { onDemoPresetSelected(preset) },
                            shape = RoundedCornerShape(50),
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color(preset.brand.primaryColorHex))
                                )
                            },
                            label = { Text(preset.label) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadingContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        CircularProgressIndicator()
        Text(
            text = "Reading IC card…",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = "Keep the card steady against the back of your phone.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChooseKantoBrandContent(
    state: ScanUiState.ChooseKantoBrand,
    onKantoBrandChosen: (IcCardBrand) -> Unit,
    onScanAnother: () -> Unit,
) {
    val scanned = state.scannedCard
    val cleanIdm = scanned.idmHex.uppercase()
    val masked = if (cleanIdm.length >= 12) "${cleanIdm.take(4)} •••• ${cleanIdm.takeLast(4)}" else cleanIdm

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Kanto IC Card Detected",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = formatYen(scanned.balanceYen),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = masked,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Text(
            text = "Is this a Suica or PASMO card?",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )

        Text(
            text = "Suica and PASMO use the same Kanto region codes on the NFC chip. Choose which card you scanned:",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BrandChoiceTile(
                brand = IcCardBrand.SUICA,
                subtitle = "JR East",
                onClick = { onKantoBrandChosen(IcCardBrand.SUICA) },
                modifier = Modifier.weight(1f),
            )
            BrandChoiceTile(
                brand = IcCardBrand.PASMO,
                subtitle = "Metro / Private",
                onClick = { onKantoBrandChosen(IcCardBrand.PASMO) },
                modifier = Modifier.weight(1f),
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            AssistChip(
                onClick = { onKantoBrandChosen(IcCardBrand.WELCOME_SUICA) },
                shape = RoundedCornerShape(50),
                leadingIcon = {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(IcCardBrand.WELCOME_SUICA.primaryColorHex))
                    )
                },
                label = { Text("Welcome Suica") },
            )
            AssistChip(
                onClick = { onKantoBrandChosen(IcCardBrand.OTHER) },
                shape = RoundedCornerShape(50),
                leadingIcon = {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(IcCardBrand.OTHER.primaryColorHex))
                    )
                },
                label = { Text("Other IC card") },
            )
        }

        OneUiSecondaryPillButton(
            text = "Scan another",
            onClick = onScanAnother,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun BrandChoiceTile(
    brand: IcCardBrand,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primary = Color(brand.primaryColorHex)
    val secondary = Color(brand.secondaryColorHex)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        modifier = modifier.height(104.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(primary, secondary)))
                .padding(16.dp),
        ) {
            Column(
                modifier = Modifier.align(Alignment.BottomStart),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = brand.displayName,
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${brand.japaneseName} • $subtitle",
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 12.sp,
                )
            }
            Icon(
                imageVector = Icons.Rounded.Contactless,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(22.dp),
            )
        }
    }
}

@Composable
private fun ScannedContent(
    state: ScanUiState.Scanned,
    onDraftNicknameChange: (String) -> Unit,
    onDraftBrandChange: (IcCardBrand) -> Unit,
    onSaveCard: () -> Unit,
    onScanAnother: () -> Unit,
) {
    val scanned = state.scannedCard
    val cleanIdm = scanned.idmHex.uppercase()
    val masked = if (cleanIdm.length >= 12) "${cleanIdm.take(4)} •••• ${cleanIdm.takeLast(4)}" else cleanIdm

    IcCardVisual(
        brand = state.draftBrand,
        nickname = state.draftNickname,
        balanceYen = scanned.balanceYen,
        maskedIdm = masked,
        subtitleRight = "${scanned.transactions.size} entries",
        isDemo = scanned.isDemo,
    )

    if (state.existingCard != null) {
        val diff = scanned.balanceYen - state.existingCard.balanceYen
        val newTxCount = state.newTransactions.size
        val summaryLine = buildString {
            if (newTxCount > 0) {
                append(if (newTxCount == 1) "1 new transaction" else "$newTxCount new transactions")
                append(" (${formatSignedYen(diff)})")
            } else if (diff != 0) {
                append("Balance ${formatSignedYen(diff)} since last scan")
            } else {
                append("Matches \"${state.existingCard.nickname}\" • No new activity")
            }
            if (state.alreadySaved) {
                append(" • Saved")
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircleOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = summaryLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }

    OutlinedTextField(
        value = state.draftNickname,
        onValueChange = onDraftNicknameChange,
        label = { Text("Card nickname") },
        placeholder = { Text(state.draftBrand.displayName) },
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Card brand (Suica / PASMO share Kanto codes)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(IcCardBrand.entries) { brand ->
                FilterChip(
                    selected = state.draftBrand == brand,
                    onClick = { onDraftBrandChange(brand) },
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

    if (scanned.transactions.isNotEmpty()) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                Text(
                    text = "Latest activity",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 18.dp, top = 14.dp, bottom = 2.dp),
                )
                val previewItems = scanned.transactions.take(3)
                previewItems.forEachIndexed { idx, tx ->
                    TransactionRow(transaction = tx)
                    if (idx < previewItems.lastIndex) {
                        OneUiInsetDivider(startIndent = 70.dp)
                    }
                }
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OneUiSecondaryPillButton(
            text = "Scan another",
            onClick = onScanAnother,
            modifier = Modifier.weight(1f),
        )
        OneUiPillButton(
            text = when {
                state.alreadySaved -> "Done"
                state.existingCard != null -> "Update card"
                else -> "Save to wallet"
            },
            icon = if (state.alreadySaved) Icons.Rounded.Check else Icons.Rounded.BookmarkAdd,
            onClick = onSaveCard,
            modifier = Modifier.weight(1.3f),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ErrorContent(
    message: String,
    onTryAgain: () -> Unit,
    onDemoPresetSelected: (DemoCardFactory.DemoPreset) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
            shape = CircleShape,
            modifier = Modifier.size(68.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(34.dp),
                )
            }
        }

        Text(
            text = "Could not read card",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )

        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        OneUiPillButton(
            text = "Try again",
            onClick = onTryAgain,
            modifier = Modifier.fillMaxWidth(),
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Text(
            text = "Or test with a Demo Card:",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DemoCardFactory.DemoPreset.entries.forEach { preset ->
                AssistChip(
                    onClick = { onDemoPresetSelected(preset) },
                    shape = RoundedCornerShape(50),
                    label = { Text(preset.label) },
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun OneUiScanSheetChooseKantoPreview() {
    val scanned = DemoCardFactory.createDemoScan(DemoCardFactory.DemoPreset.KANTO_AMBIGUOUS)
    ICCardWalletTheme {
        ScanCardSheetContent(
            scanState = ScanUiState.ChooseKantoBrand(scanned),
            nfcAvailability = NfcAvailability.AVAILABLE_ENABLED,
            onOpenNfcSettings = {},
            onDemoPresetSelected = {},
            onKantoBrandChosen = {},
            onDraftNicknameChange = {},
            onDraftBrandChange = {},
            onSaveCard = {},
            onScanAnother = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun OneUiScanSheetScannedPreview() {
    val scanned = DemoCardFactory.createDemoScan(DemoCardFactory.DemoPreset.ICOCA)
    ICCardWalletTheme {
        ScanCardSheetContent(
            scanState = ScanUiState.Scanned(
                scannedCard = scanned,
                existingCard = null,
                draftNickname = "Osaka ICOCA",
                draftBrand = IcCardBrand.ICOCA,
            ),
            nfcAvailability = NfcAvailability.AVAILABLE_ENABLED,
            onOpenNfcSettings = {},
            onDemoPresetSelected = {},
            onKantoBrandChosen = {},
            onDraftNicknameChange = {},
            onDraftBrandChange = {},
            onSaveCard = {},
            onScanAnother = {},
        )
    }
}
