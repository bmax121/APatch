package me.bmax.apatch.ui.webui

import java.util.Locale

/** Domain the module webroot is served from by the WebViewAssetLoader in WebUIActivity. */
internal const val WEBUI_DOMAIN = "mui.kernelsu.org"

internal enum class WebUINavigation {
    /** Let the WebView load the URL itself. */
    LOAD_IN_WEBVIEW,

    /** Cancel the navigation and hand the URL to another app via Intent.ACTION_VIEW. */
    OPEN_EXTERNALLY,

    /** Cancel the navigation and drop the URL. */
    BLOCK,
}

/**
 * Decides how a navigation reported by WebViewClient.shouldOverrideUrlLoading is handled.
 *
 * The WebView exposes the privileged `ksu` JavaScript interface, so only top level
 * navigations to the module origin may stay inside it. The origin check mirrors
 * WebViewAssetLoader, which compares scheme and authority exactly: a URL the loader would
 * not serve (e.g. `http://`, another port or user info) would otherwise be fetched from the
 * network and rendered with the interface attached.
 *
 * Plain web links and `mailto:`/`tel:` are opened in another app. Every other scheme
 * (`intent:`, `file:`, `content:`, `javascript:`, custom schemes, ...) is dropped.
 * Sub frame navigations keep the default WebView behaviour.
 */
internal fun resolveWebUINavigation(
    scheme: String?,
    authority: String?,
    isForMainFrame: Boolean,
): WebUINavigation {
    if (!isForMainFrame) return WebUINavigation.LOAD_IN_WEBVIEW
    if (scheme == "https" && authority == WEBUI_DOMAIN) return WebUINavigation.LOAD_IN_WEBVIEW

    return when (scheme?.lowercase(Locale.ROOT)) {
        "http", "https" -> if (authority.isNullOrEmpty()) {
            WebUINavigation.BLOCK
        } else {
            WebUINavigation.OPEN_EXTERNALLY
        }
        "mailto", "tel" -> WebUINavigation.OPEN_EXTERNALLY
        else -> WebUINavigation.BLOCK
    }
}
