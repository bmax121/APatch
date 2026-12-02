package me.bmax.apatch.ui.webui

import android.app.DownloadManager
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.net.URLConnection

private const val DEFAULT_DOWNLOAD_NAME = "download.bin"

internal fun sanitizeWebUIDownloadFileName(requestedFileName: String?): String {
    val trimmed = requestedFileName?.trim().orEmpty()
    if (trimmed.isEmpty()) return DEFAULT_DOWNLOAD_NAME

    val candidate = trimmed
        .substringAfterLast('/')
        .substringAfterLast('\\')
        .trim()

    if (candidate.isEmpty() || candidate == "." || candidate == "..") {
        return DEFAULT_DOWNLOAD_NAME
    }
    return candidate
}

internal fun resolveDownloadMimeType(fileName: String, providedMimeType: String?): String =
    providedMimeType?.trim()?.takeIf { it.isNotEmpty() }
        ?: URLConnection.guessContentTypeFromName(fileName)
        ?: "application/octet-stream"

/**
 * A destination for bytes that originated inside the WebView (blobs / data URLs).
 *
 * On Android 10+ this is a MediaStore.Downloads entry, which is the system supported
 * way to contribute a file to the Downloads collection. On older versions the file is
 * written to the app-owned Downloads directory and registered with the system
 * DownloadManager, which then shows the system completion notification.
 */
internal interface WebUIDownloadTarget {
    val uri: Uri?
    fun openOutput(): OutputStream?
    fun publish()
    fun discard()
}

internal fun createDownloadTarget(
    context: Context,
    fileName: String,
    mimeType: String,
): WebUIDownloadTarget? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
    MediaStoreDownloadTarget.create(context, fileName, mimeType)
} else {
    LegacyDownloadTarget(context, fileName, mimeType)
}

@RequiresApi(Build.VERSION_CODES.Q)
private class MediaStoreDownloadTarget(
    private val context: Context,
    override val uri: Uri,
) : WebUIDownloadTarget {
    companion object {
        fun create(context: Context, fileName: String, mimeType: String): MediaStoreDownloadTarget? {
            val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = runCatching {
                context.contentResolver.insert(collection, values)
            }.getOrNull() ?: return null
            return MediaStoreDownloadTarget(context, uri)
        }
    }

    override fun openOutput(): OutputStream? = runCatching {
        context.contentResolver.openOutputStream(uri)
    }.getOrNull()

    override fun publish() {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.IS_PENDING, 0)
        }
        context.contentResolver.update(uri, values, null, null)
    }

    override fun discard() {
        runCatching { context.contentResolver.delete(uri, null, null) }
    }
}

@Suppress("DEPRECATION")
private class LegacyDownloadTarget(
    private val context: Context,
    private val fileName: String,
    private val mimeType: String,
) : WebUIDownloadTarget {
    private val file = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), fileName)

    override val uri: Uri? = null

    override fun openOutput(): OutputStream? = runCatching { FileOutputStream(file) }.getOrNull()

    override fun publish() {
        if (!file.exists()) return
        runCatching {
            context.getSystemService(DownloadManager::class.java).addCompletedDownload(
                fileName,
                fileName,
                true,
                mimeType,
                file.absolutePath,
                file.length(),
                true,
            )
        }
    }

    override fun discard() {
        runCatching { file.delete() }
    }
}
