package dev.cluvex.zedsecure.ui.aero

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.cluvex.zedsecure.data.account.PanelAccount
import dev.cluvex.zedsecure.data.config.ConfigRepository
import dev.cluvex.zedsecure.domain.config.ProfileCountry
import dev.cluvex.zedsecure.domain.config.VpnProfile
import dev.cluvex.zedsecure.platform.AppInfo
import dev.cluvex.zedsecure.ui.account.rememberAccountController
import dev.cluvex.zedsecure.ui.platform.Platform
import kotlinx.coroutines.delay

/** Real data for the Aero home: fastest servers and the active panel subscription. */
data class AeroData(
    val servers: List<AeroServer>,
    val account: PanelAccount?,
)

@Composable
fun rememberAeroData(
    aero: Boolean,
    repository: ConfigRepository,
    platform: Platform,
    profiles: List<VpnProfile>,
    activeId: String?,
): AeroData {
    val controller = rememberAccountController(repository, AppInfo.accountUrl, platform)
    val ui by controller.state.collectAsStateWithLifecycle()
    LaunchedEffect(aero) {
        if (aero) {
            controller.refresh(silent = true)
            while (true) {
                delay(60_000)
                controller.refresh(silent = true)
            }
        }
    }
    val servers = remember(profiles, activeId, aero) {
        if (!aero) {
            emptyList()
        } else {
            val usable = profiles.filter { !it.isLocked }
            val active = usable.firstOrNull { it.id == activeId }
            val others = usable.filter { it.id != activeId }
                .sortedWith(compareBy({ it.lastPingMs ?: Int.MAX_VALUE }, { it.name.lowercase() }))
            (listOfNotNull(active) + others).take(4).map { p ->
                AeroServer(
                    id = p.id,
                    name = p.name,
                    detail = p.transportLabel.removeSuffix(" · sing-box"),
                    countryCode = ProfileCountry.of(p),
                    pingMs = p.lastPingMs,
                    selected = p.id == activeId,
                )
            }
        }
    }
    return AeroData(servers = servers, account = if (aero) ui.account else null)
}
