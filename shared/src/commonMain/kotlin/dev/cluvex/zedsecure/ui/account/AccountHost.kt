package dev.cluvex.zedsecure.ui.account

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import dev.cluvex.zedsecure.data.account.PanelClient
import dev.cluvex.zedsecure.data.account.PanelSession
import dev.cluvex.zedsecure.data.config.ConfigRepository
import dev.cluvex.zedsecure.ui.platform.LocalPlatform
import dev.cluvex.zedsecure.ui.platform.Platform

/**
 * The stored panel session, shared by the account screens and the background alert
 * job. The cookie is kept encrypted on the device.
 */
fun panelSession(repository: ConfigRepository, platform: Platform): PanelSession = PanelSession(
    get = { key ->
        val stored = repository.getExtra(key)
        if (key == "panel.cookie" && !stored.isNullOrBlank()) {
            val decrypted = platform.decryptSecret(stored)
            if (decrypted.isNotBlank()) decrypted else stored
        } else {
            stored
        }
    },
    put = { key, value ->
        val toStore = if (key == "panel.cookie" && !value.isNullOrBlank()) {
            val encrypted = platform.encryptSecret(value)
            if (encrypted.isNotBlank()) encrypted else value
        } else {
            value
        }
        repository.putExtra(key, toStore)
    },
)

/**
 * Builds the panel client and its controller once per screen, so the account,
 * wallet and orders tabs all talk to the panel with the same stored session.
 */
@Composable
fun rememberAccountController(repository: ConfigRepository, baseUrl: String, platform: Platform = LocalPlatform.current): AccountController {
    val session = remember(repository, platform) { panelSession(repository, platform) }
    val client = remember(baseUrl, session) { PanelClient(baseUrl, session) }
    return remember(repository, client, platform) { AccountController(repository, client, session, platform) }
}
