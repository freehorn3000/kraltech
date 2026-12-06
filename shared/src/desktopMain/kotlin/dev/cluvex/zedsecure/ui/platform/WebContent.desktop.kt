package dev.cluvex.zedsecure.ui.platform

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.cluvex.zedsecure.shared.resources.Res
import dev.cluvex.zedsecure.shared.resources.account_open_browser
import org.jetbrains.compose.resources.stringResource

@Composable
actual fun rememberWebViewHandle(): WebViewHandle = remember { WebViewHandle() }

/**
 * Compose Desktop has no embeddable browser engine; the account page opens in the system
 * browser instead so the tab still works on the desktop build.
 */
@Composable
actual fun WebContent(
    url: String,
    handle: WebViewHandle,
    modifier: Modifier,
    onCanGoBackChanged: (Boolean) -> Unit,
) {
    LaunchedEffect(Unit) { onCanGoBackChanged(false) }

    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = url, textAlign = TextAlign.Center)
        Button(
            onClick = {
                runCatching {
                    java.awt.Desktop.getDesktop().browse(java.net.URI(url))
                }
            },
        ) {
            Text(stringResource(Res.string.account_open_browser))
        }
    }
}
