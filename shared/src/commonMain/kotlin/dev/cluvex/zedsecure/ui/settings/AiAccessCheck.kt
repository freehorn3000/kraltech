package dev.cluvex.zedsecure.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.cluvex.zedsecure.core.VpnManager
import dev.cluvex.zedsecure.domain.model.ConnectionState
import dev.cluvex.zedsecure.platform.currentTimeMillis
import dev.cluvex.zedsecure.platform.httpGetResponse
import dev.cluvex.zedsecure.shared.resources.Res
import dev.cluvex.zedsecure.shared.resources.*
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private enum class AiStatus { OK, REGION_BLOCKED, IP_BLOCKED, BLOCKED, UNREACHABLE }

private data class AiTarget(val name: String, val url: String)

private data class AiResult(
    val target: AiTarget,
    val status: AiStatus,
    val code: Int? = null,
    val ms: Long? = null,
)

private val AI_TARGETS = listOf(
    AiTarget("ChatGPT", "https://chatgpt.com/"),
    AiTarget("Claude", "https://claude.ai/"),
    AiTarget("Gemini", "https://gemini.google.com/"),
    AiTarget("Copilot", "https://copilot.microsoft.com/"),
    AiTarget("Perplexity", "https://www.perplexity.ai/"),
    AiTarget("Grok", "https://grok.com/"),
)

private const val BROWSER_UA =
    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

private val REGION_MARKERS = listOf(
    "unsupported_country",
    "unsupported country",
    "not available in your country",
    "not available in your region",
    "isn't available in your country",
    "not supported in your country",
    "not supported in your region",
    "country, region, or territory",
    "not available in your location",
    "unavailable in your country",
    "not yet available in your",
)

private val CHALLENGE_MARKERS = listOf(
    "just a moment",
    "cf-chl",
    "challenge-platform",
    "attention required",
    "checking your browser",
    "verify you are human",
    "enable javascript and cookies to continue",
    "cf-turnstile",
    "captcha",
    "access denied",
)

private fun classify(code: Int, body: String): AiStatus {
    val head = body.take(200_000).lowercase()
    if (REGION_MARKERS.any { it in head }) return AiStatus.REGION_BLOCKED
    if (CHALLENGE_MARKERS.any { it in head }) return AiStatus.IP_BLOCKED
    return when {
        code in 200..299 -> AiStatus.OK
        code == 451 -> AiStatus.REGION_BLOCKED
        code in 500..599 -> AiStatus.UNREACHABLE
        else -> AiStatus.BLOCKED
    }
}

private suspend fun checkOne(target: AiTarget): AiResult {
    val started = currentTimeMillis()
    val response = runCatching {
        httpGetResponse(
            url = target.url,
            userAgent = BROWSER_UA,
            socksPort = VpnManager.activeSocksPort,
            connectTimeoutMs = 8_000,
            readTimeoutMs = 10_000,
        )
    }.getOrNull() ?: return AiResult(
        target = target,
        status = AiStatus.UNREACHABLE,
        ms = currentTimeMillis() - started,
    )
    return AiResult(
        target = target,
        status = classify(response.code, response.body),
        code = response.code,
        ms = currentTimeMillis() - started,
    )
}

private suspend fun checkAll(): List<AiResult> = coroutineScope {
    AI_TARGETS.map { target -> async { checkOne(target) } }.awaitAll()
}

@Composable
private fun statusLabel(status: AiStatus): String = when (status) {
    AiStatus.OK -> stringResource(Res.string.ai_access_status_ok)
    AiStatus.REGION_BLOCKED -> stringResource(Res.string.ai_access_status_region)
    AiStatus.IP_BLOCKED -> stringResource(Res.string.ai_access_status_ip)
    AiStatus.BLOCKED -> stringResource(Res.string.ai_access_status_blocked)
    AiStatus.UNREACHABLE -> stringResource(Res.string.ai_access_status_unreachable)
}

@Composable
internal fun AiAccessCheckDialog(onDismiss: () -> Unit) {
    var running by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<AiResult>?>(null) }
    var vpnOn by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val start: () -> Unit = {
        if (!running) {
            running = true
            scope.launch {
                vpnOn = VpnManager.status.value.state == ConnectionState.Connected
                results = checkAll()
                running = false
            }
        }
    }

    LaunchedEffect(Unit) { start() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.ai_access_title)) },
        text = {
            Column(
                Modifier
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (running) {
                    Text(
                        stringResource(Res.string.ai_access_running),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                val list = results
                if (!running && list != null && !vpnOn) {
                    Text(
                        stringResource(Res.string.ai_access_not_connected),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                list?.forEach { result ->
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                result.target.name,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                            val detail = buildString {
                                result.code?.let { append("HTTP $it") }
                                result.ms?.let {
                                    if (isNotEmpty()) append(" · ")
                                    append("$it ms")
                                }
                            }
                            if (detail.isNotEmpty()) {
                                Text(
                                    detail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Text(
                            statusLabel(result.status),
                            style = MaterialTheme.typography.labelLarge,
                            color = when (result.status) {
                                AiStatus.OK -> MaterialTheme.colorScheme.primary
                                AiStatus.REGION_BLOCKED, AiStatus.IP_BLOCKED, AiStatus.BLOCKED ->
                                    MaterialTheme.colorScheme.error
                                AiStatus.UNREACHABLE -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
                Text(
                    stringResource(Res.string.ai_access_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { start() }, enabled = !running) {
                Text(stringResource(Res.string.ai_access_check_again))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.action_close))
            }
        },
    )
}
