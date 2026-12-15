package com.iccardwallet.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.iccardwallet.app.data.NotificationSettings
import com.iccardwallet.app.notifications.RescanReminderLogic
import com.iccardwallet.app.ui.components.OneUiActionRow
import com.iccardwallet.app.ui.components.OneUiCollapsingScaffold
import com.iccardwallet.app.ui.components.OneUiGroupCard
import com.iccardwallet.app.ui.components.OneUiInsetDivider
import com.iccardwallet.app.ui.components.OneUiSectionHeader
import com.iccardwallet.app.ui.components.OneUiSwitchRow
import com.iccardwallet.app.ui.components.OtaUpdateUiState
import com.iccardwallet.app.ui.theme.ICCardWalletTheme
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationSettingsScreen(
    settings: NotificationSettings,
    hasNotificationPermission: Boolean,
    otaUpdateState: OtaUpdateUiState,
    currentVersionName: String,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onAutoSaveChange: (Boolean) -> Unit,
    onRescanReminderChange: (Boolean) -> Unit,
    onRescanIntervalHoursChange: (Int) -> Unit,
    onRequestPermissionClick: () -> Unit,
    onSendTestReminderClick: () -> Unit,
    onCheckForUpdatesClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OneUiCollapsingScaffold(
        title = "Settings",
        subtitle = "Scanning, reminders & updates",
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
            item(key = "scanning_section") {
                OneUiSectionHeader(title = "Scanning")
                OneUiGroupCard {
                    OneUiSwitchRow(
                        title = "Auto-update saved cards",
                        subtitle = "Automatically save new trips and balance when tapping a card you already saved",
                        checked = settings.autoSaveOnKnownCardScan,
                        onCheckedChange = onAutoSaveChange,
                    )
                }
            }

            item(key = "rescan_reminders_section") {
                OneUiSectionHeader(title = "Rescan reminders")
                OneUiGroupCard {
                    OneUiSwitchRow(
                        title = "Remind me to rescan",
                        subtitle = if (settings.rescanReminderEnabled) {
                            "${RescanReminderLogic.formatReminderInterval(settings.rescanReminderIntervalHours)} • keeps your 20-entry card buffer synced"
                        } else {
                            "Off — tap to get periodic reminders to scan your card"
                        },
                        checked = settings.rescanReminderEnabled,
                        onCheckedChange = onRescanReminderChange,
                    )
                    OneUiInsetDivider()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Reminder frequency",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = RescanReminderLogic.formatReminderInterval(settings.rescanReminderIntervalHours),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (settings.rescanReminderEnabled) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            RescanReminderLogic.PRESET_INTERVAL_HOURS.forEach { hours ->
                                FilterChip(
                                    selected = settings.rescanReminderIntervalHours == hours,
                                    enabled = settings.rescanReminderEnabled,
                                    onClick = { onRescanIntervalHoursChange(hours) },
                                    shape = RoundedCornerShape(50),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    ),
                                    label = { Text(RescanReminderLogic.formatPresetShortLabel(hours)) },
                                )
                            }
                        }

                        Slider(
                            value = settings.rescanReminderIntervalHours.toFloat(),
                            onValueChange = { value ->
                                onRescanIntervalHoursChange(value.roundToInt())
                            },
                            valueRange = RescanReminderLogic.MIN_INTERVAL_HOURS.toFloat()..RescanReminderLogic.MAX_INTERVAL_HOURS.toFloat(),
                            enabled = settings.rescanReminderEnabled,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "1 hour",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "7 days (168h)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    OneUiInsetDivider()
                    OneUiActionRow(
                        title = "Notification permission",
                        subtitle = if (hasNotificationPermission) {
                            "Allowed — tap to open Android notification settings"
                        } else {
                            "Not granted — tap to allow rescan reminders"
                        },
                        trailingText = if (hasNotificationPermission) "Allowed" else "Allow",
                        leadingIcon = Icons.Rounded.NotificationsActive,
                        showChevron = true,
                        onClick = onRequestPermissionClick,
                    )
                    OneUiInsetDivider(startIndent = 72.dp)
                    OneUiActionRow(
                        title = "Send test rescan reminder",
                        subtitle = "Preview your periodic card scan reminder",
                        leadingIcon = Icons.Rounded.Schedule,
                        showChevron = true,
                        onClick = onSendTestReminderClick,
                    )
                }
            }

            item(key = "app_updates_section") {
                OneUiSectionHeader(title = "App updates")
                OneUiGroupCard {
                    val trailing = when (otaUpdateState) {
                        OtaUpdateUiState.Checking -> "Checking…"
                        is OtaUpdateUiState.UpdateAvailable -> "v${otaUpdateState.release.versionName}"
                        is OtaUpdateUiState.Downloading -> "Downloading"
                        is OtaUpdateUiState.ReadyToInstall -> "Install"
                        else -> "v$currentVersionName"
                    }
                    val subtitle = when {
                        otaUpdateState is OtaUpdateUiState.Checking ->
                            "Checking GitHub Releases…"
                        settings.ignoredUpdateTag != null ->
                            "Syncs with GitHub Releases • Ignored ${settings.ignoredUpdateTag} (tap to check anyway)"
                        else ->
                            "Checks GitHub Releases for new APK updates"
                    }
                    OneUiActionRow(
                        title = "Check for updates",
                        subtitle = subtitle,
                        trailingText = trailing,
                        leadingIcon = Icons.Rounded.SystemUpdate,
                        showChevron = true,
                        onClick = onCheckForUpdatesClick,
                    )
                }
            }

            item(key = "how_it_works") {
                OneUiSectionHeader(title = "How physical IC cards work")
                OneUiGroupCard {
                    OneUiActionRow(
                        title = "Scanned updates only",
                        subtitle = "Physical Suica, PASMO, and ICOCA chips store balance and recent trips offline on the card itself. Tap your card to your phone whenever you want to update your saved balance and history.",
                        leadingIcon = Icons.Rounded.Info,
                    )
                }
            }

            item(key = "about_privacy") {
                OneUiSectionHeader(title = "About & privacy")
                OneUiGroupCard {
                    OneUiActionRow(
                        title = "Local card storage",
                        subtitle = "Version $currentVersionName • Saved cards stay strictly on your device with no ads or tracking. Network access is only used to check GitHub Releases for app updates.",
                    )
                    OneUiInsetDivider()
                    OneUiActionRow(
                        title = "Independent IC card reader",
                        subtitle = "Not affiliated with or endorsed by JR East (Suica), PASMO Co. (PASMO), JR West (ICOCA), or any other transit operator.",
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
            settings = NotificationSettings(rescanReminderEnabled = true, rescanReminderIntervalHours = 24),
            hasNotificationPermission = true,
            otaUpdateState = OtaUpdateUiState.Idle,
            currentVersionName = "1.3.0",
            snackbarHostState = SnackbarHostState(),
            onBack = {},
            onAutoSaveChange = {},
            onRescanReminderChange = {},
            onRescanIntervalHoursChange = {},
            onRequestPermissionClick = {},
            onSendTestReminderClick = {},
            onCheckForUpdatesClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun NotificationSettingsDarkPreview() {
    ICCardWalletTheme(darkTheme = true) {
        NotificationSettingsScreen(
            settings = NotificationSettings(
                rescanReminderEnabled = true,
                rescanReminderIntervalHours = 12,
                ignoredUpdateTag = "v1.3.1",
            ),
            hasNotificationPermission = false,
            otaUpdateState = OtaUpdateUiState.Idle,
            currentVersionName = "1.3.0",
            snackbarHostState = SnackbarHostState(),
            onBack = {},
            onAutoSaveChange = {},
            onRescanReminderChange = {},
            onRescanIntervalHoursChange = {},
            onRequestPermissionClick = {},
            onSendTestReminderClick = {},
            onCheckForUpdatesClick = {},
        )
    }
}
