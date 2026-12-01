package me.bmax.apatch.data.repository

import android.net.Uri
import android.util.Log
import com.topjohnwu.superuser.ShellUtils
import com.topjohnwu.superuser.io.SuFile
import me.bmax.apatch.APApplication
import me.bmax.apatch.R
import me.bmax.apatch.apApp
import me.bmax.apatch.ui.navigation.MODULE_TYPE
import me.bmax.apatch.ui.page.apm.ModuleInfo
import me.bmax.apatch.util.HanziToPinyin
import me.bmax.apatch.util.ModuleParser
import me.bmax.apatch.util.createRootShell
import me.bmax.apatch.util.getRootShell
import me.bmax.apatch.util.hasMetaModule
import me.bmax.apatch.util.listModuleJson
import me.bmax.apatch.util.streamShellOutput
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.Locale

object ApModuleRepositoryImpl : ApModuleRepository {
    private const val TAG = "ApModuleRepo"

    override suspend fun listModules(): Result<List<ModuleInfo>> {
        return runCatching {
            val result = listModuleJson()
            val array = JSONArray(result)
            val h2p = HanziToPinyin.getInstance()

            (0 until array.length()).mapNotNull { i ->
                runCatching { parseModuleInfo(array.getJSONObject(i), h2p) }
                    .onFailure { Log.w(TAG, "Skip malformed module", it) }
                    .getOrNull()
            }
        }
    }

    override suspend fun getModuleCount(): Int {
        return runCatching {
            JSONArray(listModuleJson()).length()
        }.getOrDefault(0)
    }

    override suspend fun checkModuleUpdate(module: ModuleInfo): Triple<String, String, String> {
        if (module.updateJson.isEmpty() || module.remove || module.update || !module.enabled) {
            return Triple("", "", "")
        }

        val response = runCatching {
            val request = okhttp3.Request.Builder().url(module.updateJson).build()
            apApp.okhttpClient.newCall(request).execute()
        }.getOrNull()

        val body = runCatching {
            response?.takeIf { it.isSuccessful }?.body?.string()
        }.getOrNull() ?: return Triple("", "", "")
        val updateJson = runCatching { JSONObject(body) }.getOrNull() ?: return Triple("", "", "")

        val version = updateJson.optString("version", "").sanitizeVersion()
        val versionCode = updateJson.optInt("versionCode", 0)
        val zipUrl = updateJson.optString("zipUrl", "")
        val changelog = updateJson.optString("changelog", "")

        if (versionCode <= module.versionCode || zipUrl.isEmpty()) {
            return Triple("", "", "")
        }
        return Triple(zipUrl, version, changelog)
    }

    override suspend fun checkMetaModuleWarning(modules: List<ModuleInfo>): String? {
        val needsMount = modules.any { module ->
            val moduleDir = "/data/adb/modules/${module.id}"
            SuFile.open("$moduleDir/system").isDirectory &&
                    !SuFile.open("$moduleDir/skip_mount").isFile
        }
        if (!needsMount) return null

        val metaDir = "/data/adb/metamodule"
        return when {
            !SuFile.open("$metaDir/module.prop").isFile -> apApp.getString(R.string.no_meta_module_installed)
            SuFile.open("$metaDir/remove").isFile -> apApp.getString(R.string.meta_module_removed)
            SuFile.open("$metaDir/disable").isFile -> apApp.getString(R.string.meta_module_disabled)
            else -> null
        }
    }

    override suspend fun toggleModule(id: String, enable: Boolean): Boolean {
        val cmd = if (enable) "module enable ${ShellUtils.escapedString(id)}"
        else "module disable ${ShellUtils.escapedString(id)}"
        val result = execApd(cmd)
        Log.i(TAG, "$cmd result: $result")
        return result
    }

    override suspend fun uninstallModule(id: String): Boolean {
        val result = execApd("module uninstall ${ShellUtils.escapedString(id)}")
        Log.i(TAG, "uninstall module $id result: $result")
        return result
    }

    override suspend fun undoUninstallModule(id: String): Boolean {
        val result = execApd("module undo-uninstall ${ShellUtils.escapedString(id)}")
        Log.i(TAG, "undo-uninstall module $id result: $result")
        return result
    }

    override suspend fun installModule(
        uri: Uri,
        type: MODULE_TYPE,
        onStdout: (String) -> Unit,
        onStderr: (String) -> Unit
    ): ModuleInstallResult {
        val file = File.createTempFile("module_${type}_", ".zip", apApp.cacheDir)

        try {
            val copied = try {
                apApp.contentResolver.openInputStream(uri)?.use { input ->
                    file.outputStream().use { output -> input.copyTo(output) }
                } != null
            } catch (error: IOException) {
                Log.e(TAG, "Copy module failed", error)
                false
            }
            if (!copied) return ModuleInstallResult(success = false)

            val stdoutCb = streamShellOutput(onStdout)
            val stderrCb = streamShellOutput(onStderr)

            val result = createRootShell().use { shell ->
                shell.newJob()
                    .add("${APApplication.APD_PATH} module install ${ShellUtils.escapedString(file.absolutePath)}")
                    .to(stdoutCb, stderrCb)
                    .exec()
            }

            Log.i(TAG, "Install $type module result: ${result.isSuccess}")
            return ModuleInstallResult(
                success = result.isSuccess,
                needsMetaModule = result.isSuccess && type == MODULE_TYPE.APM && needsMetaModule(file),
            )
        } finally {
            file.delete()
        }
    }

    private fun needsMetaModule(archive: File): Boolean = try {
        if (hasMetaModule()) {
            false
        } else {
            val moduleId = ModuleParser.readModuleId(archive)
            moduleId != null && (
                SuFile.open("/data/adb/modules_update/$moduleId/system").isDirectory ||
                    SuFile.open("/data/adb/modules/$moduleId/system").isDirectory
                )
        }
    } catch (error: Exception) {
        Log.w(TAG, "Check MetaModule requirement failed", error)
        false
    }

    override suspend fun runAction(
        moduleId: String,
        onStdout: (String) -> Unit,
        onStderr: (String) -> Unit
    ): Boolean {
        if (!ModuleParser.isValidModuleId(moduleId)) return false

        val stdoutCb = streamShellOutput(onStdout)
        val stderrCb = streamShellOutput(onStderr)

        val result = createRootShell().use { shell ->
            shell.newJob()
                .add("${APApplication.APD_PATH} module action ${ShellUtils.escapedString(moduleId)}")
                .to(stdoutCb, stderrCb)
                .exec()
        }
        Log.i(TAG, "runAction $moduleId result: ${result.isSuccess}")
        return result.isSuccess
    }

    private fun execApd(args: String): Boolean {
        return ShellUtils.fastCmdResult(getRootShell(), "${APApplication.APD_PATH} $args")
    }

    private fun parseModuleInfo(obj: JSONObject, h2p: HanziToPinyin): ModuleInfo {
        val name = obj.optString("name")
        return ModuleInfo(
            id = obj.getString("id"),
            name = name,
            pinyinName = h2p.toPinyinString(name).lowercase(Locale.getDefault()),
            author = obj.optString("author", "Unknown"),
            version = obj.optString("version", "Unknown"),
            versionCode = obj.optInt("versionCode", 0),
            description = obj.optString("description"),
            enabled = obj.getBoolean("enabled"),
            update = obj.getBoolean("update"),
            remove = obj.getBoolean("remove"),
            updateJson = obj.optString("updateJson"),
            hasWebUi = obj.getBooleanCompat("web"),
            hasActionScript = obj.getBooleanCompat("action"),
            metamodule = obj.getBooleanCompat("metamodule"),
            actionIconPath = obj.optString("actionIcon").takeIf { it.isNotBlank() },
            webUiIconPath = obj.optString("webuiIcon").takeIf { it.isNotBlank() }
        )
    }

    private fun String.sanitizeVersion(): String {
        return this.replace(Regex("[^a-zA-Z0-9.\\-_]"), "_")
    }

    private fun JSONObject.getBooleanCompat(key: String, default: Boolean = false): Boolean {
        if (!has(key)) return default
        return when (val value = opt(key)) {
            null -> default
            is Boolean -> value
            is String -> value.equals("true", ignoreCase = true) || value == "1"
            is Number -> value.toInt() != 0
            else -> default
        }
    }
}
