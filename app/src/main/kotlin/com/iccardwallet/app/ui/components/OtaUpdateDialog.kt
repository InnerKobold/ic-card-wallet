package com.iccardwallet.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.iccardwallet.app.update.GitHubReleaseInfo
import com.iccardwallet.app.update.OtaUpdateLogic
import java.io.File

sealed interface OtaUpdateUiState {
    data object Idle : OtaUpdateUiState
    data object Checking : OtaUpdateUiState
    data class UpdateAvailable(val release: GitHubReleaseInfo) : OtaUpdateUiState
    data class Downloading(
        val release: GitHubReleaseInfo,
        val progressPercent: Int?,
    ) : OtaUpdateUiState
    data class ReadyToInstall(
        val release: GitHubReleaseInfo,
        val apkFile: File,
    ) : OtaUpdateUiState
    data class Error(
        val message: String,
        val release: GitHubReleaseInfo? = null,
    ) : OtaUpdateUiState
}

@Composable
fun OtaUpdateDialog(
    state: OtaUpdateUiState,
    currentVersionName: String,
    onDownloadClick: () -> Unit,
    onIgnoreClick: () -> Unit,
    onDismissClick: () -> Unit,
    onCancelDownloadClick: () -> Unit,
    onInstallApkClick: (File) -> Unit,
    onOpenReleasePageClick: (String) -> Unit,
) {
    when (state) {
        OtaUpdateUiState.Idle, OtaUpdateUiState.Checking -> Unit

        is OtaUpdateUiState.UpdateAvailable -> {
            val release = state.release
            val sizeLabel = OtaUpdateLogic.formatFileSize(release.apkSizeBytes)
            AlertDialog(
                onDismissRequest = onDismissClick,
                shape = RoundedCornerShape(26.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp),
                    )
                },
                title = { Text("Update available") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(50),
                        ) {
                            val badgeText = buildString {
                                append("v$currentVersionName -> v${release.versionName}")
                                if (sizeLabel != null) append(" • $sizeLabel")
                            }
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }

                        if (release.releaseNotes.isNotBlank()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 220.dp)
                                    .verticalScroll(rememberScrollState()),
                            ) {
                                Text(
                                    text = release.releaseNotes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            Text(
                                text = "${release.title} is ready to download from GitHub Releases.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (release.apkDownloadUrl != null) {
                                onDownloadClick()
                            } else {
                                onOpenReleasePageClick(release.htmlUrl)
                            }
                        },
                        shape = RoundedCornerShape(50),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (release.apkDownloadUrl != null) "Download" else "Open release")
                    }
                },
                dismissButton = {
                    Row {
                        TextButton(onClick = onIgnoreClick) {
                            Text("Ignore")
                        }
                        TextButton(onClick = onDismissClick) {
                            Text("Later")
                        }
                    }
                },
            )
        }

        is OtaUpdateUiState.Downloading -> {
            AlertDialog(
                onDismissRequest = {},
                shape = RoundedCornerShape(26.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                title = { Text("Downloading v${state.release.versionName}") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        val pct = state.progressPercent
                        if (pct != null) {
                            LinearProgressIndicator(
                                progress = { pct / 100f },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text(
                                text = "$pct% downloaded",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text(
                                text = "Downloading APK from GitHub…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = onCancelDownloadClick) {
                        Text("Cancel")
                    }
                },
            )
        }

        is OtaUpdateUiState.ReadyToInstall -> {
            AlertDialog(
                onDismissRequest = onDismissClick,
                shape = RoundedCornerShape(26.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.InstallMobile,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp),
                    )
                },
                title = { Text("Ready to install") },
                text = {
                    Text(
                        text = "${state.release.apkFileName ?: "Update APK"} downloaded. Tap Install to upgrade to v${state.release.versionName}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { onInstallApkClick(state.apkFile) },
                        shape = RoundedCornerShape(50),
                    ) {
                        Text("Install update")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismissClick) {
                        Text("Close")
                    }
                },
            )
        }

        is OtaUpdateUiState.Error -> {
            AlertDialog(
                onDismissRequest = onDismissClick,
                shape = RoundedCornerShape(26.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                title = { Text("Update failed", fontWeight = FontWeight.SemiBold) },
                text = {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                confirmButton = {
                    val release = state.release
                    if (release != null) {
                        Button(
                            onClick = { onOpenReleasePageClick(release.htmlUrl) },
                            shape = RoundedCornerShape(50),
                        ) {
                            Text("Open in browser")
                        }
                    } else {
                        TextButton(onClick = onDismissClick) {
                            Text("OK")
                        }
                    }
                },
                dismissButton = {
                    if (state.release != null) {
                        TextButton(onClick = onDismissClick) {
                            Text("Dismiss")
                        }
                    }
                },
            )
        }
    }
}
