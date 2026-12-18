package me.bmax.apatch.ui.webui

import org.junit.Assert.assertEquals
import org.junit.Test
import java.net.URI

class WebUINavigationTest {

    /** Resolves a top level navigation, splitting the URL like android.net.Uri does. */
    private fun resolve(url: String, isForMainFrame: Boolean = true): WebUINavigation {
        val uri = URI(url)
        return resolveWebUINavigation(uri.scheme, uri.authority, isForMainFrame)
    }

    private fun assertNavigation(expected: WebUINavigation, vararg urls: String) {
        for (url in urls) {
            assertEquals(url, expected, resolve(url))
        }
    }

    @Test
    fun moduleOriginStaysInWebView() {
        assertNavigation(
            WebUINavigation.LOAD_IN_WEBVIEW,
            "https://mui.kernelsu.org",
            "https://mui.kernelsu.org/",
            "https://mui.kernelsu.org/index.html",
            "https://mui.kernelsu.org/sub/page.html?tab=1#top",
        )
    }

    @Test
    fun externalWebLinksOpenExternally() {
        assertNavigation(
            WebUINavigation.OPEN_EXTERNALLY,
            "https://github.com/bmax121/APatch",
            "http://example.com/",
            "https://kernelsu.org/",
            "https://example.com/?next=https://mui.kernelsu.org/",
        )
    }

    @Test
    fun lookalikeOriginsOpenExternally() {
        assertNavigation(
            WebUINavigation.OPEN_EXTERNALLY,
            // Not served by the asset loader, so the WebView would fetch them from the network.
            "http://mui.kernelsu.org/index.html",
            "https://mui.kernelsu.org:8443/index.html",
            "https://user@mui.kernelsu.org/index.html",
            "https://mui.kernelsu.org.evil.example/index.html",
            "https://evil.example/mui.kernelsu.org/index.html",
            "https://sub.mui.kernelsu.org/",
        )
    }

    @Test
    fun originMatchIsExactLikeAssetLoader() {
        // WebView canonicalizes scheme and host to lower case before calling the client;
        // anything else is not served by WebViewAssetLoader and must not stay inside.
        assertNavigation(
            WebUINavigation.OPEN_EXTERNALLY,
            "HTTPS://mui.kernelsu.org/index.html",
            "https://MUI.KERNELSU.ORG/index.html",
            "Https://Mui.KernelSU.org/",
            "HTTP://EXAMPLE.COM/",
        )
    }

    @Test
    fun mailAndPhoneLinksOpenExternally() {
        assertNavigation(
            WebUINavigation.OPEN_EXTERNALLY,
            "mailto:dev@example.com",
            "MAILTO:dev@example.com",
            "tel:+123456789",
        )
    }

    @Test
    fun dangerousAndUnknownSchemesAreBlocked() {
        assertNavigation(
            WebUINavigation.BLOCK,
            "javascript:alert(1)",
            "JavaScript:alert(1)",
            "file:///data/adb/modules/test/webroot/index.html",
            "content://com.android.providers.downloads.documents/document/1",
            "intent://scan/#Intent;scheme=zxing;package=com.example;end",
            "data:text/html;base64,PGgxPmhpPC9oMT4=",
            "blob:https://mui.kernelsu.org/0d2f8a3e",
            "ksu://icon/com.android.settings",
            "about:blank",
            "market://details?id=com.example",
            "sms:+123456789",
        )
    }

    @Test
    fun malformedUrlsAreBlocked() {
        assertNavigation(WebUINavigation.BLOCK, "https:///index.html", "/relative/path")
        assertEquals(WebUINavigation.BLOCK, resolveWebUINavigation(null, null, true))
        assertEquals(WebUINavigation.BLOCK, resolveWebUINavigation("", null, true))
        assertEquals(WebUINavigation.BLOCK, resolveWebUINavigation("https", "", true))
    }

    @Test
    fun subFrameNavigationsKeepDefaultBehaviour() {
        assertEquals(WebUINavigation.LOAD_IN_WEBVIEW, resolve("https://example.com/", isForMainFrame = false))
        assertEquals(WebUINavigation.LOAD_IN_WEBVIEW, resolve("https://mui.kernelsu.org/frame.html", isForMainFrame = false))
    }
}
