package dev.cluvex.zedsecure.ui.platform

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.net.http.SslError
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView

@Composable
actual fun rememberWebViewHandle(): WebViewHandle = remember { WebViewHandle() }

@SuppressLint("SetJavaScriptEnabled")
@Composable
actual fun WebContent(
    url: String,
    handle: WebViewHandle,
    modifier: Modifier,
    onCanGoBackChanged: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val emit = rememberUpdatedState(onCanGoBackChanged)
    val allowedHost = remember(url) { runCatching { Uri.parse(url).host }.getOrNull() }
    var webView by remember { mutableStateOf<WebView?>(null) }

    DisposableEffect(handle) {
        handle.onBack = {
            val wv = webView
            if (wv != null && wv.canGoBack()) {
                wv.goBack()
                emit.value(wv.canGoBack())
                true
            } else {
                false
            }
        }
        handle.onCanGoBack = { webView?.canGoBack() == true }
        onDispose {
            handle.onBack = { false }
            handle.onCanGoBack = { false }
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val wv = WebView(ctx)

            with(wv.settings) {
                javaScriptEnabled = true
                domStorageEnabled = true
                allowFileAccess = false
                allowContentAccess = false
                setSupportMultipleWindows(false)
                javaScriptCanOpenWindowsAutomatically = false
                setGeolocationEnabled(false)
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            }

            with(CookieManager.getInstance()) {
                setAcceptCookie(true)
                setAcceptThirdPartyCookies(wv, false)
            }

            wv.webChromeClient = WebChromeClient()
            wv.webViewClient = object : WebViewClient() {
                override fun onReceivedSslError(
                    view: WebView?,
                    handler: SslErrorHandler?,
                    error: SslError?,
                ) {
                    handler?.cancel()
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView,
                    request: WebResourceRequest,
                ): Boolean = route(ctx, request.url, allowedHost)

                @Deprecated("Deprecated in Java")
                override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean =
                    url != null && route(ctx, Uri.parse(url), allowedHost)

                override fun onPageFinished(view: WebView?, url: String?) {
                    emit.value(view?.canGoBack() == true)
                }
            }

            webView = wv
            wv
        },
        update = { emit.value(it.canGoBack()) },
        onRelease = {
            it.stopLoading()
            it.webChromeClient = null
            it.webViewClient = WebViewClient()
            it.removeAllViews()
            it.destroy()
            webView = null
        },
    )

    LaunchedEffect(url) {
        val wv = webView ?: return@LaunchedEffect
        if (url.startsWith("https://")) wv.loadUrl(url) else wv.loadUrl("about:blank")
    }
}

/**
 * The account page may redirect to another subdomain of the same site (login, SSO, …),
 * so the in-app allowlist is the whole registrable domain and not just its host.
 */
private fun isSameSite(host: String?, allowedHost: String?): Boolean {
    val target = host?.trim()?.lowercase() ?: return false
    val base = allowedHost?.trim()?.lowercase() ?: return false
    if (target == base) return true
    val parent = base.split('.').takeLast(2).joinToString(".")
    return target == parent || target.endsWith(".$parent")
}

/**
 * Keeps the panel domain inside the app and sends everything else to the system browser.
 * Non http/https schemes (intent:, file:, javascript:) are dropped outright so a link in the
 * page cannot launch arbitrary components.
 */
private fun route(context: Context, uri: Uri, allowedHost: String?): Boolean {
    val scheme = uri.scheme?.lowercase().orEmpty()
    if (scheme != "http" && scheme != "https") return true
    if (scheme == "https" && isSameSite(uri.host, allowedHost)) {
        return false
    }
    return try {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        true
    } catch (e: ActivityNotFoundException) {
        true
    }
}
