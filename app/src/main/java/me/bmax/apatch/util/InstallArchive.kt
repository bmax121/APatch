package me.bmax.apatch.util

import android.content.Context
import android.net.Uri
import org.apache.commons.compress.archivers.zip.ZipFile
import java.io.File
import java.io.FileNotFoundException

/**
 * Copies the archive to a seekable cache file and opens it with Commons Compress so entries
 * compressed with XZ (method 95) can be read as well as DEFLATE/STORED ones.
 */
internal fun <T> withInstallArchive(
    context: Context,
    uri: Uri,
    read: (ZipFile) -> T,
): T {
    val archive = File.createTempFile("install-archive-", ".zip", context.cacheDir)
    try {
        val input = context.contentResolver.openInputStream(uri)
            ?: throw FileNotFoundException(uri.toString())
        input.use { source ->
            archive.outputStream().use { target -> source.copyTo(target) }
        }
        return archive.withInstallArchive(read)
    } finally {
        archive.delete()
    }
}

internal fun <T> File.withInstallArchive(read: (ZipFile) -> T): T =
    ZipFile.builder()
        .setFile(this)
        .setIgnoreLocalFileHeader(true)
        .get()
        .use(read)
