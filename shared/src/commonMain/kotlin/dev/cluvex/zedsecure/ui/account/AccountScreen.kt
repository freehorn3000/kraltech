package dev.cluvex.zedsecure.ui.account

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.cluvex.zedsecure.shared.resources.Res
import dev.cluvex.zedsecure.shared.resources.account_not_configured
import dev.cluvex.zedsecure.ui.platform.BackHandler
import dev.cluvex.zedsecure.ui.platform.WebContent
import dev.cluvex.zedsecure.ui.platform.rememberWebViewHandle
import org.jetbrains.compose.resources.stringResource

@Composable
fun AccountScreen(baseUrl: String, innerPadding: PaddingValues) {
    if (baseUrl.isBlank()) {
        Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(Res.string.account_not_configured),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(32.dp),
            )
        }
        return
    }

    val handle = rememberWebViewHandle()
    var canGoBack by remember { mutableStateOf(false) }

    BackHandler(enabled = canGoBack) { handle.goBack() }

    WebContent(
        url = baseUrl,
        handle = handle,
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        onCanGoBackChanged = { canGoBack = it },
    )
}
