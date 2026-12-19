package me.bmax.apatch.util

import android.util.Log
import com.topjohnwu.superuser.ShellUtils
import me.bmax.apatch.APApplication

/**
 * Shared key=value configuration stored in [APApplication.CONFIG_FILE]
 * (`/data/adb/ap/config`) and read consistently by KernelPatch, `apd`, and the manager app.
 */
object APConfig {
    private const val TAG = "APConfig"

    const val KEY_SELINUX_MODE = "selinux_mode"
    const val KEY_GLOBAL_NAMESPACE = "global_namespace"

    fun readAll(): Map<String, String> {
        val content = runCatching {
            val res = rootShellForResult("cat ${APApplication.CONFIG_FILE} 2>/dev/null")
            if (res.isSuccess) res.out.joinToString("\n") else null
        }.getOrNull() ?: return emptyMap()

        val result = LinkedHashMap<String, String>()
        for (rawLine in content.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            val idx = line.indexOf('=')
            if (idx <= 0) continue
            val key = line.substring(0, idx).trim()
            if (key.isNotEmpty()) {
                result[key] = line.substring(idx + 1).trim()
            }
        }
        return result
    }

    fun get(key: String): String? = readAll()[key]

    fun set(key: String, value: String): Boolean {
        require(key.matches(Regex("^[A-Za-z0-9_.-]+$"))) { "Invalid config key: $key" }
        val cfg = APApplication.CONFIG_FILE
        val tmp = "$cfg.tmp"
        val escapedVal = ShellUtils.escapedString(value)
        val command = buildString {
            append("mkdir -p ${APApplication.APATCH_FOLDER} && ")
            append("{ if [ -f $cfg ]; then grep -v '^[[:space:]]*$key[[:space:]]*=' $cfg || true; fi; ")
            append("printf '%s=%s\\n' '$key' $escapedVal; } > $tmp && ")
            append("mv -f $tmp $cfg")
        }
        val success = runCatching { rootShellForResult(command).isSuccess }.getOrDefault(false)
        Log.d(TAG, "set $key=$value result: $success")
        return success
    }

    fun isGlobalNamespaceEnabled(config: Map<String, String> = readAll()): Boolean {
        val v = config[KEY_GLOBAL_NAMESPACE]
        return v == "1" || v.equals("true", ignoreCase = true)
    }

    fun setGlobalNamespaceEnabled(enabled: Boolean): Boolean =
        set(KEY_GLOBAL_NAMESPACE, if (enabled) "1" else "0")
}
