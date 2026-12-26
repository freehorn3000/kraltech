@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.cluvex.zedsecure.ui.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.cluvex.zedsecure.core.VpnManager
import dev.cluvex.zedsecure.data.update.Distribution
import dev.cluvex.zedsecure.data.update.NudgePolicy
import dev.cluvex.zedsecure.data.update.UpdateChecker
import dev.cluvex.zedsecure.data.update.UpdateInfo
import dev.cluvex.zedsecure.domain.model.AppSettings
import dev.cluvex.zedsecure.domain.model.ConnectionState
import dev.cluvex.zedsecure.platform.AppInfo
import dev.cluvex.zedsecure.platform.currentTimeMillis
import dev.cluvex.zedsecure.shared.resources.Res
import dev.cluvex.zedsecure.shared.resources.*
import kotlinx.coroutines.launch
import dev.cluvex.zedsecure.ui.platform.InstallPermissionRequired
import dev.cluvex.zedsecure.ui.platform.LocalPlatform
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import dev.cluvex.zedsecure.ui.platform.appVerticalScroll

@Composable
fun NudgeHost(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    val platform = LocalPlatform.current
    val status by VpnManager.status.collectAsStateWithLifecycle()
    val busy = status.state == ConnectionState.Connecting ||
        status.state == ConnectionState.Reconnecting ||
        status.state == ConnectionState.Disconnecting

    var showRate by remember { mutableStateOf(false) }
    val currentSettings by rememberUpdatedState(settings)

    // Keeps checking while the app is open: once at launch and then every few
    // minutes when the last check is older than the interval. A successful check
    // stores the time; a failed one is retried on the next pass. The home screen
    // shows the update icon only while a newer release exists.
    LaunchedEffect(Unit) {
        var firstPass = true
        while (true) {
            val s = currentSettings
            val now = currentTimeMillis()
            val due = firstPass || s.lastUpdateCheckMs == 0L ||
                now - s.lastUpdateCheckMs >= NudgePolicy.UPDATE_CHECK_INTERVAL_MS
            if (due) {
                val socks = if (VpnManager.status.value.state == ConnectionState.Connected) {
                    VpnManager.activeSocksPort
                } else {
                    null
                }
                val info = UpdateChecker.fetchLatest(
                    platform.distribution,
                    platform.deviceAbis,
                    socks,
                    s.language.tag ?: "en",
                )
                if (info != null) {
                    firstPass = false
                    onUpdateSettings { it.copy(lastUpdateCheckMs = currentTimeMillis()) }
                    val newer = UpdateChecker.compareVersions(info.versionName, AppInfo.versionName) > 0
                    UpdateBadgeState.publish(if (newer) info else null)
                }
            }
            delay(5L * 60 * 1000)
        }
    }

    LaunchedEffect(settings.successfulConnections, settings.ratePromptLastShownMs) {
        if (platform.distribution != Distribution.PlayStore) return@LaunchedEffect
        if (settings.rateNeverAsk) return@LaunchedEffect
        if (settings.successfulConnections < NudgePolicy.RATE_MIN_CONNECTIONS) return@LaunchedEffect
        val now = currentTimeMillis()
        if (now - settings.ratePromptLastShownMs < NudgePolicy.RATE_INTERVAL_MS) return@LaunchedEffect
        showRate = true
        onUpdateSettings { it.copy(ratePromptLastShownMs = now) }
    }

    UpdateBadgeHost()

    if (showRate && !busy) {
        RateDialog(
            onDismiss = { showRate = false },
            onNever = {
                showRate = false
                onUpdateSettings { it.copy(rateNeverAsk = true) }
            },
        )
    }
}

@Composable
fun UpdateDialog(info: UpdateInfo, onDismiss: () -> Unit) {
    val platform = LocalPlatform.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val installable = remember(info) { platform.canInstallUpdate(info) }
    var ready by remember(info) { mutableStateOf(platform.isUpdateDownloaded(info)) }
    var progress by remember { mutableStateOf<Float?>(null) }
    var failed by remember { mutableStateOf(false) }
    var permissionNeeded by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { if (progress == null) onDismiss() },
        icon = {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painterResource(Res.drawable.ic_download),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        },
        title = { Text(stringResource(Res.string.update_available_title)) },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    VersionPill(AppInfo.versionName, MaterialTheme.colorScheme.surfaceVariant)
                    Spacer(Modifier.width(8.dp))
                    Text("→", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.width(8.dp))
                    VersionPill(info.versionName, MaterialTheme.colorScheme.primaryContainer)
                }
                if (info.releaseNotes.isNotBlank()) {
                    Spacer(Modifier.padding(top = 12.dp))
                    Text(
                        stringResource(Res.string.update_whats_new),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.padding(top = 4.dp))
                    Box(Modifier.heightIn(max = 240.dp).appVerticalScroll(rememberScrollState())) {
                        Text(info.releaseNotes, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                if (ready && progress == null) {
                    Spacer(Modifier.padding(top = 12.dp))
                    Text(
                        stringResource(Res.string.update_ready),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                progress?.let { done ->
                    Spacer(Modifier.padding(top = 14.dp))
                    androidx.compose.material3.LinearProgressIndicator(progress = { done }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.padding(top = 6.dp))
                    Text(
                        if (done >= 1f) {
                            stringResource(Res.string.update_verifying)
                        } else {
                            stringResource(Res.string.update_downloading, "${(done * 100).toInt()}%")
                        },
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (permissionNeeded) {
                    Spacer(Modifier.padding(top = 12.dp))
                    Text(
                        stringResource(Res.string.update_permission_needed),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (failed) {
                    Spacer(Modifier.padding(top = 12.dp))
                    Text(
                        stringResource(Res.string.update_failed),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = progress == null,
                onClick = {
                    when {
                        ready -> {
                            permissionNeeded = false
                            failed = false
                            scope.launch {
                                platform.installDownloadedUpdate(info).onFailure { error ->
                                    if (error is InstallPermissionRequired) permissionNeeded = true else failed = true
                                }.onSuccess { onDismiss() }
                            }
                        }
                        installable && !failed -> {
                            progress = 0f
                            permissionNeeded = false
                            scope.launch {
                                platform.downloadUpdate(info) { done -> progress = done }.onFailure { error ->
                                    progress = null
                                    if (error is InstallPermissionRequired) permissionNeeded = true else failed = true
                                }.onSuccess {
                                    progress = null
                                    ready = true
                                }
                            }
                        }
                        else -> {
                            val url = info.downloadUrl
                            if (url != null) platform.openUri(url) else platform.openStorePage()
                            onDismiss()
                        }
                    }
                },
            ) {
                Text(
                    stringResource(
                        when {
                            failed -> Res.string.update_open_page
                            ready -> Res.string.update_action_install
                            else -> Res.string.update_action_update
                        },
                    ),
                )
            }
        },
        dismissButton = {
            TextButton(enabled = progress == null, onClick = onDismiss) { Text(stringResource(Res.string.update_action_later)) }
        },
    )
}

@Composable
private fun VersionPill(version: String, container: androidx.compose.ui.graphics.Color) {
    Surface(shape = RoundedCornerShape(50), color = container) {
        Text(
            version,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun RateDialog(onDismiss: () -> Unit, onNever: () -> Unit) {
    val platform = LocalPlatform.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                repeat(5) {
                    Icon(
                        painterResource(Res.drawable.ic_star),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        },
        title = { Text(stringResource(Res.string.rate_prompt_title)) },
        text = { Text(stringResource(Res.string.rate_prompt_body)) },
        confirmButton = {
            Button(onClick = { platform.openStorePage(); onDismiss() }) {
                Text(stringResource(Res.string.rate_action_rate))
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onNever) { Text(stringResource(Res.string.rate_action_never)) }
                TextButton(onClick = onDismiss) { Text(stringResource(Res.string.rate_action_later)) }
            }
        },
    )
}

@Composable
fun ManualUpdateCheckHost(
    settings: AppSettings,
    trigger: Int,
    onFinished: () -> Unit,
) {
    val platform = LocalPlatform.current
    var found by remember { mutableStateOf<UpdateInfo?>(null) }
    val upToDate = stringResource(Res.string.update_up_to_date)
    val failed = stringResource(Res.string.update_check_failed)

    LaunchedEffect(trigger) {
        if (trigger == 0) return@LaunchedEffect
        val socks = if (VpnManager.status.value.state == ConnectionState.Connected) {
            VpnManager.activeSocksPort
        } else {
            null
        }
        val info = UpdateChecker.fetchLatest(
            platform.distribution,
            platform.deviceAbis,
            socks,
            settings.language.tag ?: "en",
        )
        when {
            info == null -> platform.toast(failed)
            UpdateChecker.compareVersions(info.versionName, AppInfo.versionName) > 0 -> found = info
            else -> platform.toast(upToDate)
        }
        onFinished()
    }

    found?.let { UpdateDialog(info = it, onDismiss = { found = null }) }
}
