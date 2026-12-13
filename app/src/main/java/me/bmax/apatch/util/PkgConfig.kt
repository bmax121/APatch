package me.bmax.apatch.util

import android.os.Parcelable
import android.util.Log
import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import kotlinx.parcelize.Parcelize
import me.bmax.apatch.APApplication
import me.bmax.apatch.Natives
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStreamWriter
import java.io.RandomAccessFile

object PkgConfig {
    private const val TAG = "PkgConfig"

    private const val CSV_HEADER = "pkg,exclude,allow,uid,to_uid,sctx"
    private val CSV_COLUMNS = CSV_HEADER.split(',')

    @Immutable
    @Parcelize
    @Keep
    data class Config(
        var pkg: String = "", var exclude: Int = 0, var allow: Int = 0, var profile: Natives.Profile
    ) : Parcelable {
        companion object {
            fun fromLine(line: String): Config? {
                val sp = line.split(',', limit = 6)
                if (sp.size < 6) return null
                val pkg = sp[0].trim().removePrefix("\uFEFF")
                val exclude = sp[1].trim().toIntOrNull()
                val allow = sp[2].trim().toIntOrNull()
                val uid = sp[3].trim().toIntOrNull()
                val toUid = sp[4].trim().toIntOrNull()
                val scontext = sp[5].trim()
                if (pkg.isEmpty() || exclude == null || allow == null ||
                    uid == null || toUid == null || scontext.isEmpty()
                ) return null
                return Config(pkg, exclude, allow, Natives.Profile(uid, toUid, scontext))
            }
        }

        fun isDefault(): Boolean {
            return allow == 0 && exclude == 0
        }

        fun toLine(): String {
            return "${pkg},${exclude},${allow},${profile.uid},${profile.toUid},${profile.scontext}"
        }
    }

    private fun isHeaderLine(line: String): Boolean {
        val columns = line.trimStart().removePrefix("\uFEFF").split(',')
        if (columns.size != CSV_COLUMNS.size) return false
        return columns.indices.all { columns[it].trim() == CSV_COLUMNS[it] }
    }

    private fun readConfigs(file: File = File(APApplication.PACKAGE_CONFIG_FILE)): HashMap<Int, Config> {
        val configs = HashMap<Int, Config>()
        if (file.exists()) {
            file.readLines().filter { it.isNotBlank() }.forEach {
                Log.d(TAG, it)
                // Skip the CSV header (and a possible UTF-8 BOM) quietly:
                // it is not a malformed row.
                if (isHeaderLine(it)) return@forEach
                val p = Config.fromLine(it)
                if (p == null) {
                    Log.w(TAG, "Skip malformed package_config line: $it")
                } else if (!p.isDefault()) {
                    configs[p.profile.uid] = p
                }
            }
        }
        return configs
    }

    /** Reads the root-only config file; the only way outside code should read it. */
    suspend fun readConfigsPrivileged(): HashMap<Int, Config> =
        try {
            RootIo.withRoot { readConfigs() }
        } catch (_: SuUnavailableException) {
            Log.e(TAG, "su failed, abort reading package config")
            HashMap()
        }

    private fun writeConfigs(configs: HashMap<Int, Config>, change: Config) {
        val file = File(APApplication.PACKAGE_CONFIG_FILE)
        if (!file.parentFile?.exists()!!) file.parentFile?.mkdirs()
        // Write to a sibling temp file then rename into place: a concurrent
        // reader (apd uid-listener / kernel reload) must never observe a
        // half-written config, or it would treat every grant as gone. The temp
        // name is app-specific to avoid clashing with apd's own .tmp writer.
        val tmp = File(file.parentFile, "package_config.app.tmp")
        try {
            FileOutputStream(tmp, false).use { fos ->
                OutputStreamWriter(fos, Charsets.UTF_8).use { writer ->
                    writer.write(CSV_HEADER + '\n')
                    configs.values.forEach {
                        if (!it.isDefault()) {
                            writer.write(it.toLine() + '\n')
                        }
                    }
                    writer.flush()
                    fos.fd.sync()
                }
            }
            val uid = change.profile.uid
            if (readConfigs(tmp)[uid] != change.takeUnless { it.isDefault() }) {
                throw IOException("Failed to verify package config for uid $uid")
            }
            if (!tmp.renameTo(file)) {
                throw IOException("Failed to atomically replace ${file.path}")
            }
        } catch (e: Exception) {
            tmp.delete()
            throw e
        }
    }

    private fun <T> withConfigLock(block: () -> T): T {
        val lockFile = File(
            File(APApplication.PACKAGE_CONFIG_FILE).parentFile,
            "package_config.lock"
        )
        lockFile.parentFile?.mkdirs()
        val raf = try {
            RandomAccessFile(lockFile, "rw")
        } catch (e: Exception) {
            Log.w(TAG, "Failed to open config lock, proceeding unlocked", e)
            return block()
        }
        return raf.use { r ->
            val lock = try {
                r.channel.lock()
            } catch (e: Exception) {
                Log.w(TAG, "Failed to acquire config lock, proceeding unlocked", e)
                return@use block()
            }
            lock.use { block() }
        }
    }

    suspend fun changeConfig(config: Config) {
        RootIo.withRoot {
            synchronized(PkgConfig.javaClass) {
                withConfigLock {
                    val configs = readConfigs()
                    val uid = config.profile.uid
                    // Root App should not be excluded
                    if (config.allow == 1) {
                        config.exclude = 0
                    }
                    if (config.allow == 0 && configs[uid] != null && config.exclude != 0) {
                        configs.remove(uid)
                    } else {
                        Log.d(TAG, "change config: $config")
                        configs[uid] = config
                    }
                    writeConfigs(configs, config)
                }
            }
        }
    }
}
