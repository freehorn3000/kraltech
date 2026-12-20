package dev.cluvex.zedsecure.ui.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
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
    val image: String = "",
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
                    image = notice.image,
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
                    alerts.forEach { alert ->
                        platform.notifyAccountAlert(
                            alert.id,
                            alert.title,
                            alert.body,
                            absolutePanelUrl(baseUrl, alert.image).orEmpty(),
                        )
                    }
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
            imageUrl = absolutePanelUrl(baseUrl, current.image),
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
    imageUrl: String?,
    onDismiss: () -> Unit,
    onOpenNotices: () -> Unit,
    onOpenLink: (String) -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = true),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF171029)),
            ) {
                if (imageUrl != null) {
                    val context = LocalPlatformContext.current
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(imageUrl).crossfade(true).build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .background(Color(0xFF221741)),
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFC9F53D)),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "اعلان iLine",
                            color = Color(0xFFC9F53D),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = alert.title,
                        color = Color(0xFFF3EFFF),
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                    )
                    if (alert.body.isNotBlank()) {
                        Text(
                            text = alert.body,
                            color = Color(0xFFB9B0D4),
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text(text = "بستن", color = Color(0xFF9C93B8))
                        }
                        if (alert.link.isNotBlank()) {
                            TextButton(onClick = { onOpenLink(alert.link) }) {
                                Text(text = "مشاهده", color = Color(0xFFC9F53D), fontWeight = FontWeight.Bold)
                            }
                        } else {
                            TextButton(onClick = onOpenNotices) {
                                Text(text = "مشاهده در اعلان‌ها", color = Color(0xFFC9F53D), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
