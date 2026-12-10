package dev.cluvex.zedsecure.ui.account

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import dev.cluvex.zedsecure.data.account.PanelClient
import dev.cluvex.zedsecure.data.account.PanelSession
import dev.cluvex.zedsecure.data.config.ConfigRepository

/**
 * Builds the panel client and its controller once per screen, so the account,
 * wallet and orders tabs all talk to the panel with the same stored session.
 */
@Composable
fun rememberAccountController(repository: ConfigRepository, baseUrl: String): AccountController {
    val session = remember(repository) {
        PanelSession(
            get = { key -> repository.getExtra(key) },
            put = { key, value -> repository.putExtra(key, value) },
        )
    }
    val client = remember(baseUrl, session) { PanelClient(baseUrl, session) }
    return remember(repository, client) { AccountController(repository, client, session) }
}
