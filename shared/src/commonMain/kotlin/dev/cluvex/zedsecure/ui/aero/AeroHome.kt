package dev.cluvex.zedsecure.ui.aero

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.cluvex.zedsecure.data.account.PanelAccount
import dev.cluvex.zedsecure.domain.model.ConnectionState
import dev.cluvex.zedsecure.platform.fmt
import dev.cluvex.zedsecure.shared.resources.Res
import dev.cluvex.zedsecure.shared.resources.*
import dev.cluvex.zedsecure.ui.account.NoticeBellBadge
import dev.cluvex.zedsecure.ui.account.NoticesBadgeState
import dev.cluvex.zedsecure.ui.components.FlagBadge
import dev.cluvex.zedsecure.ui.connection.ConnectionUiState
import dev.cluvex.zedsecure.ui.format.formatRate
import dev.cluvex.zedsecure.ui.navigation.TopDestination
import dev.cluvex.zedsecure.ui.update.UpdateBadgeState
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/* --------------------------------------------------------------- palette -- */

private val AeroBgTop = Color(0xFFF8F6FF)
private val AeroBgBottom = Color(0xFFEFEAFF)
private val AeroPurple = Color(0xFF6A4BFF)
private val AeroPurpleDeep = Color(0xFF4E30E0)
private val AeroPurpleSoft = Color(0xFFEDE7FF)
private val AeroGreen = Color(0xFF16A34A)
private val AeroGreenLight = Color(0xFF3DD68C)
private val AeroRed = Color(0xFFE5484D)
private val AeroInk = Color(0xFF1E1A2E)
private val AeroMuted = Color(0xFF8B85A3)
private val AeroCardBorder = Color(0xFFE9E3FA)
private val AeroCyan = Color(0xFF0EA5E9)
private val AeroAmber = Color(0xFFF59E0B)

/** One server card shown on the Aero home screen. Values come from real profiles. */
data class AeroServer(
    val id: String,
    val name: String,
    val detail: String,
    val countryCode: String?,
    val pingMs: Int?,
    val selected: Boolean,
)

@Composable
fun AeroHome(
    ui: ConnectionUiState,
    activeName: String?,
    servers: List<AeroServer>,
    account: PanelAccount?,
    reduceMotion: Boolean,
    contentPadding: PaddingValues,
    onToggleConnection: () -> Unit,
    onPickServer: (String) -> Unit,
    onOpenServers: () -> Unit,
    onOpenNotices: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAccount: () -> Unit,
) {
    val connected = ui.state == ConnectionState.Connected
    val connecting = ui.state == ConnectionState.Connecting || ui.state == ConnectionState.Reconnecting
    val statusColor = when {
        connected -> AeroGreen
        connecting -> AeroPurple
        else -> AeroRed
    }
    val statusLabel = stringResource(
        when {
            connected -> Res.string.aero_connected
            connecting -> Res.string.aero_connecting
            else -> Res.string.aero_disconnected
        },
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(AeroBgTop, AeroBgBottom))),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
        ) {
            AeroHeader(
                onOpenNotices = onOpenNotices,
                onOpenSupport = onOpenSupport,
                onOpenSettings = onOpenSettings,
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(8.dp))

                BoxWithConstraints(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    val buttonSize = minOf(192.dp, maxWidth * 0.55f).coerceIn(170.dp, 192.dp)
                    AeroConnectButton(
                        state = ui.state,
                        size = buttonSize,
                        reduceMotion = reduceMotion,
                        onToggle = onToggleConnection,
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(statusColor),
                    )
                    Text(
                        text = statusLabel,
                        color = statusColor,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Spacer(Modifier.height(4.dp))
                Text(
                    text = formatHms(if (connected) ui.elapsedSeconds else 0),
                    color = AeroInk,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.headlineMedium.copy(textDirection = TextDirection.Ltr),
                    maxLines = 1,
                )
                Text(
                    text = stringResource(Res.string.aero_duration_hint),
                    color = AeroMuted,
                    style = MaterialTheme.typography.labelMedium,
                )

                Spacer(Modifier.height(22.dp))
                AeroServerGrid(
                    servers = servers,
                    onPickServer = onPickServer,
                    onOpenServers = onOpenServers,
                )

                Spacer(Modifier.height(12.dp))
                AeroStatsRow(
                    downloadBps = ui.downloadBps,
                    uploadBps = ui.uploadBps,
                    connected = connected,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (account != null && account.hasAccount) {
                    Spacer(Modifier.height(12.dp))
                    AeroSubscriptionCard(account = account, onClick = onOpenAccount)
                }

                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

/* ---------------------------------------------------------------- header -- */

@Composable
private fun AeroHeader(
    onOpenNotices: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val unread = NoticesBadgeState.unread
    val update = UpdateBadgeState.available
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            IconButton(onClick = onOpenNotices) {
                Icon(
                    painter = painterResource(Res.drawable.ic_notifications),
                    contentDescription = stringResource(Res.string.notices_title),
                    tint = AeroInk,
                )
            }
            NoticeBellBadge(
                count = unread,
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 6.dp),
            )
        }
        IconButton(onClick = onOpenSupport) {
            Icon(
                painter = painterResource(Res.drawable.ic_fill_favorite),
                contentDescription = stringResource(Res.string.aero_support),
                tint = AeroInk,
            )
        }
        Spacer(Modifier.weight(1f))
        if (update != null) {
            IconButton(onClick = { UpdateBadgeState.requestOpen() }) {
                Icon(
                    painter = painterResource(Res.drawable.ic_download),
                    contentDescription = stringResource(Res.string.update_available_title),
                    tint = AeroPurple,
                )
            }
        }
        IconButton(onClick = onOpenSettings) {
            Icon(
                painter = painterResource(Res.drawable.ic_settings),
                contentDescription = stringResource(Res.string.aero_settings),
                tint = AeroInk,
            )
        }
    }
}

/* --------------------------------------------------------------- connect -- */

@Composable
private fun AeroConnectButton(
    state: ConnectionState,
    size: Dp,
    reduceMotion: Boolean,
    onToggle: () -> Unit,
) {
    val connected = state == ConnectionState.Connected
    val connecting = state == ConnectionState.Connecting || state == ConnectionState.Reconnecting
    val busy = state == ConnectionState.Disconnecting
    val accent = if (connected) AeroGreen else AeroPurple
    val fill = if (connected) {
        Brush.linearGradient(listOf(AeroGreenLight, AeroGreen))
    } else {
        Brush.linearGradient(listOf(Color(0xFF8B6CFF), AeroPurpleDeep))
    }
    val pulseScale = if (connecting && !reduceMotion) {
        val transition = rememberInfiniteTransition(label = "aero-pulse")
        val p by transition.animateFloat(
            initialValue = 0.97f,
            targetValue = 1.03f,
            animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
            label = "aero-pulse-scale",
        )
        p
    } else {
        1f
    }
    val description = stringResource(
        when {
            busy -> Res.string.state_disconnecting
            connected -> Res.string.action_disconnect
            else -> Res.string.action_connect
        },
    )
    val outer = size + 34.dp
    Box(
        modifier = Modifier.size(outer),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val radius = this.size.minDimension / 2f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.26f), Color.Transparent),
                    center = center,
                    radius = radius,
                ),
                radius = radius,
            )
            drawCircle(
                color = accent.copy(alpha = 0.22f),
                radius = radius * 0.98f,
                style = Stroke(width = 1.5.dp.toPx()),
            )
            drawCircle(
                color = accent.copy(alpha = 0.12f),
                radius = radius * 0.90f,
                style = Stroke(width = 1.5.dp.toPx()),
            )
        }
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = pulseScale
                    scaleY = pulseScale
                }
                .shadow(12.dp, CircleShape)
                .clip(CircleShape)
                .background(fill)
                .semantics { contentDescription = description }
                .clickable(enabled = !busy, role = Role.Button, onClick = onToggle),
            contentAlignment = Alignment.Center,
        ) {
            if (connecting || busy) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 4.dp,
                    trackColor = Color.White.copy(alpha = 0.25f),
                    modifier = Modifier.size(size * 0.24f),
                )
            } else {
                Icon(
                    painter = painterResource(Res.drawable.ic_fill_power),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.28f),
                )
            }
        }
    }
}

/* ---------------------------------------------------------------- servers -- */

@Composable
private fun AeroServerGrid(
    servers: List<AeroServer>,
    onPickServer: (String) -> Unit,
    onOpenServers: () -> Unit,
) {
    if (servers.isEmpty()) {
        val shape = RoundedCornerShape(20.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(3.dp, shape)
                .clip(shape)
                .background(Color.White)
                .border(1.dp, AeroCardBorder, shape)
                .clickable(role = Role.Button, onClick = onOpenServers)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_dns),
                contentDescription = null,
                tint = AeroPurple,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = stringResource(Res.string.aero_no_server),
                    color = AeroInk,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(Res.string.aero_pick_server),
                    color = AeroMuted,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        servers.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowItems.forEach { server ->
                    AeroServerCard(
                        server = server,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (server.selected) onOpenServers() else onPickServer(server.id)
                        },
                    )
                }
                if (rowItems.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AeroServerCard(
    server: AeroServer,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    val selected = server.selected
    val fill = if (selected) {
        Brush.linearGradient(listOf(Color(0xFF8B6CFF), AeroPurpleDeep))
    } else {
        Brush.linearGradient(listOf(Color.White, Color.White))
    }
    val titleColor = if (selected) Color.White else AeroInk
    val subColor = if (selected) Color.White.copy(alpha = 0.82f) else AeroMuted
    val ping = server.pingMs?.takeIf { it > 0 }
    val pingColor = when {
        selected -> Color.White
        ping == null -> AeroMuted
        ping < 100 -> AeroGreen
        ping < 200 -> AeroAmber
        else -> AeroRed
    }
    Row(
        modifier = modifier
            .height(88.dp)
            .shadow(if (selected) 10.dp else 3.dp, shape)
            .clip(shape)
            .background(fill)
            .then(if (selected) Modifier else Modifier.border(1.dp, AeroCardBorder, shape))
            .semantics { contentDescription = server.name }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FlagBadge(countryCode = server.countryCode, size = 24.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = server.name,
                color = titleColor,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = server.detail.ifBlank { server.countryCode.orEmpty() },
                color = subColor,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(6.dp))
        Column(horizontalAlignment = Alignment.End) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (selected) Color.White else pingColor),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (ping != null) "$ping ms" else "—",
                    color = pingColor,
                    style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Ltr),
                    fontWeight = FontWeight.SemiBold,
                )
            }
            if (selected) {
                Spacer(Modifier.height(3.dp))
                Icon(
                    painter = painterResource(Res.drawable.ic_check),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}

/* ---------------------------------------------------------------- traffic -- */

@Composable
private fun AeroStatsRow(
    downloadBps: Long,
    uploadBps: Long,
    connected: Boolean,
    modifier: Modifier = Modifier,
) {
    val down = formatRate(if (connected) downloadBps else 0L)
    val up = formatRate(if (connected) uploadBps else 0L)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AeroStatCard(
            modifier = Modifier.weight(1f),
            icon = Res.drawable.ic_download,
            label = stringResource(Res.string.home_download),
            value = down.first,
            unit = down.second,
            accent = AeroPurple,
            tint = AeroPurpleSoft,
        )
        AeroStatCard(
            modifier = Modifier.weight(1f),
            icon = Res.drawable.ic_upload,
            label = stringResource(Res.string.home_upload),
            value = up.first,
            unit = up.second,
            accent = AeroCyan,
            tint = Color(0xFFE6F6FE),
        )
    }
}

@Composable
private fun AeroStatCard(
    icon: DrawableResource,
    label: String,
    value: String,
    unit: String,
    accent: Color,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = modifier
            .height(78.dp)
            .shadow(3.dp, shape)
            .clip(shape)
            .background(Color.White)
            .border(1.dp, AeroCardBorder, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(tint),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(19.dp),
            )
        }
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = label,
                color = AeroMuted,
                style = MaterialTheme.typography.labelSmall,
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = value,
                    color = AeroInk,
                    style = MaterialTheme.typography.titleLarge.copy(textDirection = TextDirection.Ltr),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = unit,
                    color = AeroMuted,
                    style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Ltr),
                    modifier = Modifier.padding(bottom = 3.dp),
                )
            }
        }
    }
}

/* ----------------------------------------------------------- subscription -- */

@Composable
private fun AeroSubscriptionCard(
    account: PanelAccount,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    val total = account.volumeGb
    val remaining = (account.volumeGb - account.usedGb).coerceAtLeast(0.0)
    val fraction = if (total > 0) (remaining / total).toFloat().coerceIn(0f, 1f) else 0f
    val ended = account.ended || (!account.noTimeLimit && account.daysLeft <= 0)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(3.dp, shape)
            .clip(shape)
            .background(Color.White)
            .border(1.dp, AeroCardBorder, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.aero_remaining),
                color = AeroMuted,
                style = MaterialTheme.typography.labelMedium,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "${aeroNum(remaining)} / ${aeroNum(total)} GB",
                color = AeroInk,
                style = MaterialTheme.typography.labelLarge.copy(textDirection = TextDirection.Ltr),
                fontWeight = FontWeight.SemiBold,
            )
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { fraction },
            color = AeroPurple,
            trackColor = AeroPurpleSoft,
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(CircleShape),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = when {
                account.noTimeLimit -> stringResource(Res.string.aero_no_limit)
                ended -> stringResource(Res.string.aero_ended)
                else -> stringResource(Res.string.aero_days_left, account.daysLeft)
            },
            color = if (ended) AeroRed else AeroMuted,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

/* -------------------------------------------------------------- tab bar -- */

@Composable
fun AeroTabBar(
    tabs: List<TopDestination>,
    current: TopDestination,
    onSelect: (TopDestination) -> Unit,
) {
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        shadowElevation = 12.dp,
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(64.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEach { dest ->
                val selected = current == dest
                val tint = if (selected) AeroPurple else AeroMuted
                val label = stringResource(dest.labelRes)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .semantics { contentDescription = label }
                        .clickable(role = Role.Tab, onClick = { onSelect(dest) }),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        painter = painterResource(dest.icon),
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = label,
                        color = tint,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/* ---------------------------------------------------------------- helpers -- */

private fun formatHms(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val h = safe / 3600
    val m = (safe % 3600) / 60
    val s = safe % 60
    return "%02d:%02d:%02d".fmt(h, m, s)
}

private fun aeroNum(value: Double): String {
    val rounded = kotlin.math.round(value * 10.0) / 10.0
    return if (rounded % 1.0 == 0.0) rounded.toInt().toString() else "%.1f".fmt(rounded)
}
