package dev.cluvex.zedsecure.ui.account

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.cluvex.zedsecure.core.VpnManager
import dev.cluvex.zedsecure.data.account.PanelClient
import dev.cluvex.zedsecure.data.account.PanelSession
import dev.cluvex.zedsecure.data.account.absolutePanelUrl
import dev.cluvex.zedsecure.data.config.ConfigRepository
import dev.cluvex.zedsecure.domain.model.ConnectionState
import dev.cluvex.zedsecure.ui.platform.LocalPlatform
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** One alert shown as a pop-up inside the app and (on Android) as a system notification. */
data class AccountAlert(
    val id: String,
    val title: String,
    val body: String,
    val link: String = "",
)

/**
 * A tap on an account notification asks the app to open the notices screen.
 * The account tab consumes the request once it shows the dashboard.
 */
object AccountNoticesOpen {
    private val _requests = MutableStateFlow(0L)
    val requests = _requests.asStateFlow()
    private var pending = false

    fun request() {
        pending = true
        _requests.value = _requests.value + 1
    }

    fun consume(): Boolean {
        val had = pending
        pending = false
        return had
    }
}

/**
 * Reads new panel notices and volume warnings, and marks each one as seen so it is
 * never shown twice. Shared by the in-app host and the Android background job.
 */
object AccountAlertReader {
    suspend fun collect(client: PanelClient, session: PanelSession): List<AccountAlert> {
        val alerts = mutableListOf<AccountAlert>()

        val notices = runCatching { client.notifications() }.getOrNull().orEmpty()
        notices
            .filter { !it.read && it.id.isNotBlank() && it.id !in session.seenNoticeIds }
            .take(5)
            .forEach { notice ->
                session.markNoticeSeen(notice.id)
                alerts += AccountAlert(
                    id = "notice:${notice.id}",
                    title = notice.title.ifBlank { "اعلان تازه" },
                    body = notice.body,
                    link = notice.link,
                )
            }

        val account = runCatching { client.account() }.getOrNull()
        if (account != null && account.hasAccount) {
            val remaining = account.volumeGb - account.usedGb
            val previous = session.volumeAlertKey
            if (!account.ended && previous != null && previous.startsWith("ended:")) {
                // The account works again, so a later end must warn again.
                session.volumeAlertKey = null
            }
            val current = session.volumeAlertKey
            val key = when {
                account.ended -> "ended:${account.volumeGb}"
                account.volumeGb > 0 && (account.usedPct >= 90.0 || remaining <= 1.0) -> "low:${account.volumeGb}"
                else -> null
            }
            if (key != null && key != current) {
                session.volumeAlertKey = key
                alerts += if (account.ended) {
                    AccountAlert(
                        id = key,
                        title = "اکانت شما تمام شد",
                        body = "حجم اکانت به پایان رسید. برای ادامه، بستهٔ مصرفی را از کیف پول بخرید.",
                    )
                } else {
                    AccountAlert(
                        id = key,
                        title = "حجم اکانت در حال اتمام است",
                        body = "کمتر از ۱۰٪ حجم اکانت باقی مانده. برای جلوگیری از قطعی، بستهٔ مصرفی را از کیف پول بخرید.",
                    )
                }
            }
        }
        return alerts
    }
}

/**
 * Global host for account alerts. It polls the panel while the app is open, posts a
 * system notification for each new alert and shows the alerts as pop-ups, one at a
 * time, never while the tunnel is switching state.
 */
@Composable
fun AccountAlertsHost(
    repository: ConfigRepository,
    baseUrl: String,
    onOpenNotices: () -> Unit,
) {
    val platform = LocalPlatform.current
    val status by VpnManager.status.collectAsStateWithLifecycle()
    val busy = status.state == ConnectionState.Connecting ||
        status.state == ConnectionState.Reconnecting ||
        status.state == ConnectionState.Disconnecting

    val session = remember(repository, platform) { panelSession(repository, platform) }
    val client = remember(baseUrl, session) { PanelClient(baseUrl, session) }

    var queue by remember { mutableStateOf<List<AccountAlert>>(emptyList()) }
    val openTick by AccountNoticesOpen.requests.collectAsState()
    LaunchedEffect(openTick) {
        if (openTick > 0) onOpenNotices()
    }

    // One loop for the whole app session: sync the background job, ask for the
    // notification permission after sign-in (not at app launch), and poll the panel.
    var permissionAsked by remember { mutableStateOf(false) }
    var lastSignedIn by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(baseUrl) {
        while (true) {
            val signedIn = session.signedIn
            if (signedIn != lastSignedIn) {
                lastSignedIn = signedIn
                platform.syncBackgroundAlerts(signedIn)
            }
            if (signedIn) {
                if (!permissionAsked && platform.supportsAccountAlerts && !platform.hasAlertPermission()) {
                    permissionAsked = true
                    delay(1_500)
                    platform.requestAlertPermission()
                }
                val alerts = runCatching { AccountAlertReader.collect(client, session) }.getOrDefault(emptyList())
                if (alerts.isNotEmpty()) {
                    alerts.forEach { alert -> platform.notifyAccountAlert(alert.id, alert.title, alert.body) }
                    queue = queue + alerts
                }
            }
            delay(60_000)
        }
    }

    val current = queue.firstOrNull()
    if (current != null && !busy) {
        AccountAlertDialog(
            alert = current,
            onDismiss = { queue = queue.drop(1) },
            onOpenNotices = {
                queue = emptyList()
                AccountNoticesOpen.request()
            },
            onOpenLink = { link ->
                val target = absolutePanelUrl(baseUrl, link)
                if (target != null) {
                    queue = queue.drop(1)
                    platform.openUri(target)
                } else {
                    queue = emptyList()
                    AccountNoticesOpen.request()
                }
            },
        )
    }
}

@Composable
private fun AccountAlertDialog(
    alert: AccountAlert,
    onDismiss: () -> Unit,
    onOpenNotices: () -> Unit,
    onOpenLink: (String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = true),
        containerColor = Color(0xFF171029),
        titleContentColor = Color(0xFFF3EFFF),
        textContentColor = Color(0xFF9C93B8),
        title = {
            Text(text = alert.title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        },
        text = {
            Text(
                text = alert.body,
                fontSize = 13.sp,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            if (alert.link.isNotBlank()) {
                TextButton(onClick = { onOpenLink(alert.link) }) {
                    Text(text = "مشاهده", color = Color(0xFFC9F53D), fontWeight = FontWeight.Bold)
                }
            } else {
                TextButton(onClick = onOpenNotices) {
                    Text(text = "مشاهده در اعلان‌ها", color = Color(0xFFC9F53D), fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "بستن", color = Color(0xFF9C93B8))
            }
        },
    )
}
