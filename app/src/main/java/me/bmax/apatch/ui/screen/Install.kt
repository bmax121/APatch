package me.bmax.apatch.ui.screen

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.topjohnwu.superuser.io.SuFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.APButton
import me.bmax.apatch.ui.component.APButtonVariant
import me.bmax.apatch.ui.component.APDialog
import me.bmax.apatch.ui.component.APFloatingActionButton
import me.bmax.apatch.ui.component.APIcon
import me.bmax.apatch.ui.component.APIconButton
import me.bmax.apatch.ui.component.APScaffold
import me.bmax.apatch.ui.component.APSnackbarHost
import me.bmax.apatch.ui.component.APText
import me.bmax.apatch.ui.component.APTopBar
import me.bmax.apatch.ui.component.KeyEventBlocker
import me.bmax.apatch.ui.component.rememberCustomDialog
import me.bmax.apatch.ui.theme.APatchTheme
import me.bmax.apatch.util.hasMetaModule
import me.bmax.apatch.util.installModule
import me.bmax.apatch.util.reboot
import me.bmax.apatch.util.ui.LocalSnackbarHost
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Properties
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

enum class MODULE_TYPE {
    KPM, APM
}

@Composable
@Destination<RootGraph>
fun InstallScreen(navigator: DestinationsNavigator, uri: Uri, type: MODULE_TYPE) {
    val colors = APatchTheme.colors
    var text by rememberSaveable { mutableStateOf("") }
    val logContent = remember { StringBuilder() }
    var showFloatAction by rememberSaveable { mutableStateOf(false) }

    val clearScreenSequence = "\u001B[H\u001B[J"

    fun appendOutput(line: String) {
        logContent.append(line).append("\n")
        text = (text + line + "\n").takeLast(100_000)
    }

    fun appendLog(line: String) {
        if (line.startsWith(clearScreenSequence)) {
            text = ""
            line.removePrefix(clearScreenSequence)
                .takeIf { it.isNotEmpty() }
                ?.let(::appendOutput)
        } else {
            appendOutput(line)
        }
    }

    val metaModuleAlertDialog = rememberCustomDialog { dismiss: () -> Unit ->
        val uriHandler = LocalUriHandler.current
        APDialog(onDismissRequest = { dismiss() }) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 12.dp),
            ) {
                APIcon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(10.dp))
                APText(
                    text = stringResource(R.string.warning_of_meta_module_title),
                    style = APatchTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )
            }
            APText(
                text = stringResource(R.string.warning_of_meta_module_summary),
                style = APatchTheme.typography.bodyMedium,
                color = colors.textSecondary,
                modifier = Modifier.padding(bottom = 18.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
            ) {
                APButton(
                    onClick = { uriHandler.openUri("https://apatch.dev/meta-module.html") },
                    variant = APButtonVariant.Secondary,
                ) {
                    APText(text = stringResource(id = R.string.learn_more), style = APatchTheme.typography.labelLarge)
                }
                APButton(
                    onClick = { dismiss() },
                    variant = APButtonVariant.Primary,
                ) {
                    APText(text = stringResource(id = android.R.string.ok), style = APatchTheme.typography.labelLarge)
                }
            }
        }
    }

    val context = LocalContext.current
    val snackBarHost = LocalSnackbarHost.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    LaunchedEffect(Unit) {
        if (text.isNotEmpty()) {
            return@LaunchedEffect
        }
        withContext(Dispatchers.IO) {
            installModule(uri, type, onFinish = { success ->
                if (!success) return@installModule

                scope.launch {
                    showFloatAction = true

                    if (hasMetaModule()) return@launch
                    val mountOldDirectory =
                        SuFile.open("/data/adb/modules/${getModuleIdFromUri(context, uri)}/system")
                    val mountNewDirectory =
                        SuFile.open("/data/adb/modules_update/${getModuleIdFromUri(context, uri)}/system")
                    if (!mountNewDirectory.isDirectory && !mountOldDirectory.isDirectory) return@launch

                    metaModuleAlertDialog.show()
                }

            }, onStdout = {
                appendLog(it)
            }, onStderr = {
                appendLog(it)
            })
        }
    }

    APScaffold(
        topBar = {
            APTopBar(
                title = stringResource(R.string.apm_install),
                onBack = dropUnlessResumed { navigator.popBackStack() },
                actions = {
                    APIconButton(
                        onClick = {
                            scope.launch {
                                val format = SimpleDateFormat("yyyy-MM-dd-HH-mm-ss", Locale.getDefault())
                                val date = format.format(Date())
                                val file = File(
                                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                                    "APatch_install_${type}_log_${date}.log"
                                )
                                file.writeText(logContent.toString())
                                snackBarHost.showSnackbar("Log saved to ${file.absolutePath}")
                            }
                        }
                    ) {
                        APIcon(
                            imageVector = Icons.Rounded.Save,
                            contentDescription = stringResource(R.string.save_log),
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            if (showFloatAction) {
                val rebootLabel = stringResource(id = R.string.reboot)
                APFloatingActionButton(
                    text = rebootLabel,
                    onClick = {
                        scope.launch {
                            withContext(Dispatchers.IO) { reboot() }
                        }
                    }
                ) {
                    APIcon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = rebootLabel,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        },
        snackbarHost = { APSnackbarHost(snackBarHost) }
    ) { innerPadding ->
        KeyEventBlocker {
            it.key == Key.VolumeDown || it.key == Key.VolumeUp
        }
        val consoleShape = RoundedCornerShape(18.dp)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = innerPadding.calculateTopPadding() + 8.dp,
                    bottom = innerPadding.calculateBottomPadding() + 84.dp,
                    start = 16.dp,
                    end = 16.dp,
                )
                .clip(consoleShape)
                .background(colors.consoleBg, consoleShape)
                .border(1.dp, colors.consoleBorder, consoleShape)
                .verticalScroll(scrollState)
                .padding(14.dp),
        ) {
            LaunchedEffect(text) {
                scrollState.animateScrollTo(scrollState.maxValue)
            }
            APText(
                text = text,
                style = APatchTheme.typography.mono,
                color = colors.consoleText,
            )
        }
    }
}

fun isUriAccessible(context: Context, uri: Uri): Boolean {
    if (uri == Uri.EMPTY) return false

    return try {
        context.contentResolver.openInputStream(uri)?.use {} != null
    } catch (e: Exception) {
        Log.e("ModuleInstall", "URI is inaccessible: $uri", e)
        false
    }
}

fun extractModuleId(context: Context, uri: Uri): String? {
    if (uri == Uri.EMPTY) return null

    context.contentResolver.openInputStream(uri)?.use { inputStream ->
        ZipInputStream(inputStream).use { zip ->
            var entry: ZipEntry?

            while (zip.nextEntry.also { entry = it } != null) {
                if (entry?.name == "module.prop") {
                    val prop = Properties()
                    prop.load(zip)
                    return prop.getProperty("id")
                }
            }
        }
    }

    return null
}

suspend fun getModuleIdFromUri(context: Context, uri: Uri): String? {
    return withContext(Dispatchers.IO) {
        try {
            if (uri == Uri.EMPTY) return@withContext null
            if (!isUriAccessible(context, uri)) return@withContext null
            extractModuleId(context, uri)
        } catch (_: Exception) {
            null
        }
    }
}
