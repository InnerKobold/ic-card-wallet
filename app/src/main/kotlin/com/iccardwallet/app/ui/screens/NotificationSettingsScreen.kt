package com.iccardwallet.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.iccardwallet.app.data.NotificationSettings
import com.iccardwallet.app.ui.components.OneUiActionRow
import com.iccardwallet.app.ui.components.OneUiCollapsingScaffold
import com.iccardwallet.app.ui.components.OneUiGroupCard
import com.iccardwallet.app.ui.components.OneUiInsetDivider
import com.iccardwallet.app.ui.components.OneUiSectionHeader
import com.iccardwallet.app.ui.components.OneUiSwitchRow
import com.iccardwallet.app.ui.components.formatYen
import com.iccardwallet.app.ui.theme.ICCardWalletTheme

private val THRESHOLD_OPTIONS = listOf(300, 500, 1000, 2000)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationSettingsScreen(
    settings: NotificationSettings,
    hasNotificationPermission: Boolean,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onTransactionAlertsChange: (Boolean) -> Unit,
    onAutoSaveChange: (Boolean) -> Unit,
    onLowBalanceAlertsChange: (Boolean) -> Unit,
    onLowBalanceThresholdChange: (Int) -> Unit,
    onRequestPermissionClick: () -> Unit,
    onSendTestAlertClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OneUiCollapsingScaffold(
        title = "Alerts & scanning",
        subtitle = "Notifications on card scan",
        onNavigateBack = onBack,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    ) { scaffoldPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 6.dp,
                bottom = scaffoldPadding.calculateBottomPadding() + 16.dp,
            ),
        ) {
            item(key = "tx_alerts_section") {
                OneUiSectionHeader(title = "Transaction alerts")
                OneUiGroupCard {
                    OneUiSwitchRow(
                        title = "Card activity alerts",
                        subtitle = "Show a bank-style notification with each fare, purchase, or top-up detected on scan",
                        checked = settings.transactionAlertsEnabled,
                        onCheckedChange = onTransactionAlertsChange,
                    )
                    OneUiInsetDivider()
                    OneUiSwitchRow(
                        title = "Auto-update saved cards",
                        subtitle = "Automatically save new trips and send alerts when tapping a known card",
                        checked = settings.autoSaveOnKnownCardScan,
                        onCheckedChange = onAutoSaveChange,
                    )
                }
            }

            item(key = "low_balance_section") {
                OneUiSectionHeader(title = "Low balance warning")
                OneUiGroupCard {
                    OneUiSwitchRow(
                        title = "Low balance alert",
                        subtitle = "Notify when a scanned card falls below ${formatYen(settings.lowBalanceThresholdYen)}",
                        checked = settings.lowBalanceAlertsEnabled,
                        onCheckedChange = onLowBalanceAlertsChange,
                    )
                    OneUiInsetDivider()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Alert threshold",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            THRESHOLD_OPTIONS.forEach { amount ->
                                FilterChip(
                                    selected = settings.lowBalanceThresholdYen == amount,
                                    enabled = settings.lowBalanceAlertsEnabled,
                                    onClick = { onLowBalanceThresholdChange(amount) },
                                    shape = RoundedCornerShape(50),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    ),
                                    label = { Text(formatYen(amount)) },
                                )
                            }
                        }
                    }
                }
            }

            item(key = "permissions_testing") {
                OneUiSectionHeader(title = "Permissions & testing")
                OneUiGroupCard {
                    OneUiActionRow(
                        title = "Notification permission",
                        subtitle = if (hasNotificationPermission) {
                            "Allowed — tap to open Android notification settings"
                        } else {
                            "Not granted — tap to allow transaction alerts"
                        },
                        trailingText = if (hasNotificationPermission) "Allowed" else "Allow",
                        leadingIcon = Icons.Rounded.NotificationsActive,
                        showChevron = true,
                        onClick = onRequestPermissionClick,
                    )
                    OneUiInsetDivider(startIndent = 72.dp)
                    OneUiActionRow(
                        title = "Send test transaction alert",
                        subtitle = "Preview a sample -¥210 transit notification",
                        leadingIcon = Icons.AutoMirrored.Rounded.Send,
                        showChevron = true,
                        onClick = onSendTestAlertClick,
                    )
                }
            }

            item(key = "how_it_works") {
                OneUiSectionHeader(title = "How physical IC cards work")
                OneUiGroupCard {
                    OneUiActionRow(
                        title = "Scanned updates only",
                        subtitle = "Physical Suica, PASMO, and ICOCA chips store transactions offline on the card itself. Whenever you tap your card to your phone, this app compares the card against your saved snapshot and alerts you for every new charge.",
                        leadingIcon = Icons.Rounded.Info,
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun NotificationSettingsLightPreview() {
    ICCardWalletTheme(darkTheme = false) {
        NotificationSettingsScreen(
            settings = NotificationSettings(),
            hasNotificationPermission = true,
            snackbarHostState = SnackbarHostState(),
            onBack = {},
            onTransactionAlertsChange = {},
            onAutoSaveChange = {},
            onLowBalanceAlertsChange = {},
            onLowBalanceThresholdChange = {},
            onRequestPermissionClick = {},
            onSendTestAlertClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun NotificationSettingsDarkPreview() {
    ICCardWalletTheme(darkTheme = true) {
        NotificationSettingsScreen(
            settings = NotificationSettings(lowBalanceThresholdYen = 1000),
            hasNotificationPermission = false,
            snackbarHostState = SnackbarHostState(),
            onBack = {},
            onTransactionAlertsChange = {},
            onAutoSaveChange = {},
            onLowBalanceAlertsChange = {},
            onLowBalanceThresholdChange = {},
            onRequestPermissionClick = {},
            onSendTestAlertClick = {},
        )
    }
}
