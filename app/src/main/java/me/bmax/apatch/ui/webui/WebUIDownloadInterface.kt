package me.bmax.apatch.ui.webui

import android.content.Intent
import android.util.Base64
import android.util.Log
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.widget.Toast
import androidx.core.net.toUri
import me.bmax.apatch.R
import java.io.OutputStream
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * JS bridge used by the injected assets/webview/download.js.
 *
 * Regular HTTP(S) links are handed to the system default browser via ACTION_VIEW.
 * Bytes that only exist inside the WebView (blob:/data: URLs) cannot be opened by an
 * external app, so those are streamed straight into the system Downloads collection
 * with no custom downloader service or HTTP client.
 */
class WebUIDownloadInterface(private val webView: WebView) {
    private data class PendingDownload(
        val fileName: String,
        val target: WebUIDownloadTarget,
        val output: OutputStream,
    )

    private val pending = ConcurrentHashMap<String, PendingDownload>()

    companion object {
        private const val TAG = "WebUIDownload"
    }

    @JavascriptInterface
    fun openExternal(url: String) {
        val context = webView.context
        val uri = runCatching { url.toUri() }.getOrNull() ?: return
        if (uri.scheme != "http" && uri.scheme != "https") return

        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure { Log.e(TAG, "Failed to open $url", it) }
    }

    /**
     * Save a small blob that was fully read into a base64 string by download.js.
     */
    @JavascriptInterface
    fun save(base64: String, fileName: String?) {
        val context = webView.context
        val name = sanitizeWebUIDownloadFileName(fileName)
        val mimeType = resolveDownloadMimeType(name, null)

        val target = createDownloadTarget(context, name, mimeType)
        val output = target?.openOutput()
        if (target == null || output == null) {
            target?.discard()
            Log.e(TAG, "Failed to create download target for $name")
            notifyFailed(context.getString(R.string.webui_download_failed, name))
            return
        }

        val success = runCatching {
            output.use { it.write(Base64.decode(base64, Base64.DEFAULT)) }
            target.publish()
        }.isSuccess

        if (success) {
            postToast(context.getString(R.string.webui_download_complete, name))
        } else {
            target.discard()
            notifyFailed(context.getString(R.string.webui_download_failed, name))
        }
    }

    /**
     * Start a streaming download for a large blob. The returned id is passed back by
     * download.js to [writeDownloadChunk] and finally to [completeChunkedDownload].
     */
    @JavascriptInterface
    fun startChunkedDownload(fileName: String?, mimeType: String?): String {
        val context = webView.context
        val name = sanitizeWebUIDownloadFileName(fileName)
        val resolvedMime = resolveDownloadMimeType(name, mimeType)

        val target = createDownloadTarget(context, name, resolvedMime)
        val output = target?.openOutput()
        if (target == null || output == null) {
            target?.discard()
            Log.e(TAG, "Failed to create chunked download target for $name")
            return ""
        }

        val id = UUID.randomUUID().toString()
        pending[id] = PendingDownload(name, target, output)
        return id
    }

    @JavascriptInterface
    fun writeDownloadChunk(id: String, base64Chunk: String): Boolean {
        val download = pending[id] ?: return false
        return synchronized(download) {
            runCatching {
                download.output.write(Base64.decode(base64Chunk, Base64.DEFAULT))
                true
            }.getOrElse {
                Log.e(TAG, "Failed to write chunk for $id", it)
                false
            }
        }
    }

    @JavascriptInterface
    fun completeChunkedDownload(id: String): Boolean {
        val download = pending.remove(id) ?: return false

        val success = runCatching {
            synchronized(download) {
                download.output.flush()
                download.output.close()
            }
            download.target.publish()
        }.isSuccess

        if (success) {
            postToast(webView.context.getString(R.string.webui_download_complete, download.fileName))
        } else {
            download.target.discard()
            notifyFailed(webView.context.getString(R.string.webui_download_failed, download.fileName))
        }
        return success
    }

    @JavascriptInterface
    fun cancelChunkedDownload(id: String) {
        val download = pending.remove(id) ?: return
        runCatching {
            synchronized(download) { download.output.close() }
        }
        download.target.discard()
    }

    fun destroy() {
        pending.keys.toList().forEach { cancelChunkedDownload(it) }
    }

    private fun notifyFailed(message: String) {
        postToast(message)
    }

    private fun postToast(message: String) {
        webView.post {
            Toast.makeText(webView.context, message, Toast.LENGTH_SHORT).show()
        }
    }
}
