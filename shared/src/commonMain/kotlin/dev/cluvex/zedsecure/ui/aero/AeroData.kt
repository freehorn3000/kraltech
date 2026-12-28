package dev.cluvex.zedsecure.ui.aero

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.cluvex.zedsecure.core.AutoSelect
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
    val autoSession by AutoSelect.session.collectAsStateWithLifecycle()
    LaunchedEffect(aero) {
        if (aero) {
            controller.refresh(silent = true)
            while (true) {
                delay(60_000)
                controller.refresh(silent = true)
            }
        }
    }
    val autoMemberId = autoSession?.takeIf { it.profileId == activeId }?.selectedProfileId
    val autoMemberPing = autoSession?.takeIf { it.profileId == activeId }?.status?.let { status ->
        status.members.firstOrNull { it.tag == status.selected }?.delayMs?.takeIf { it > 0 }?.toInt()
    }
    val servers = remember(profiles, activeId, aero, autoMemberId, autoMemberPing) {
        if (!aero) {
            emptyList()
        } else {
            val usable = profiles.filter { !it.isLocked }
            val byPing = compareBy<VpnProfile>(
                { it.lastPingMs?.takeIf { ms -> ms > 0 } ?: Int.MAX_VALUE },
                { it.name.lowercase() },
            )
            val active = profiles.firstOrNull { it.id == activeId }
                ?: usable.firstOrNull { it.id == autoMemberId }
                ?: usable.sortedWith(byPing).firstOrNull()
            val others = usable.filter { it.id != active?.id }.sortedWith(byPing)
            (listOfNotNull(active) + others).take(4).map { p ->
                AeroServer(
                    id = p.id,
                    name = p.name,
                    detail = "",
                    countryCode = ProfileCountry.of(p),
                    pingMs = p.lastPingMs?.takeIf { it > 0 }
                        ?: if (p.id == autoMemberId) autoMemberPing else null,
                    selected = p.id == active?.id,
                )
            }
        }
    }
    return AeroData(servers = servers, account = if (aero) ui.account else null)
}
