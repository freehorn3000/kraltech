package dev.cluvex.zedsecure.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Handle to a web content host, so the screen can route the system back gesture
 * into the page history instead of leaving the tab.
 */
class WebViewHandle internal constructor() {
    internal var onBack: () -> Boolean = { false }
    internal var onCanGoBack: () -> Boolean = { false }

    /** Returns true when the page consumed the back press. */
    fun goBack(): Boolean = onBack()

    fun canGoBack(): Boolean = onCanGoBack()
}

@Composable
expect fun rememberWebViewHandle(): WebViewHandle

@Composable
expect fun WebContent(
    url: String,
    handle: WebViewHandle,
    modifier: Modifier = Modifier,
    onCanGoBackChanged: (Boolean) -> Unit = {},
)
