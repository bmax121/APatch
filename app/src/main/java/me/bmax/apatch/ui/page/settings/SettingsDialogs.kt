package me.bmax.apatch.ui.page.settings

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.bmax.apatch.BuildConfig
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.dialog.ConfirmResult
import me.bmax.apatch.ui.component.dialog.rememberConfirmDialog
import me.bmax.apatch.ui.component.dialog.rememberLoadingDialog
import me.bmax.apatch.util.clearAppCache
import me.bmax.apatch.util.formatSize
import me.bmax.apatch.util.getBugreportFile
import me.bmax.apatch.util.outputStream

@Composable
fun SettingsDialogOverlay(uiState: SettingsUiState, viewModel: SettingsViewModel) {
    when (uiState.currentDialog) {
        SettingDialogType.RESET_SU_PATH -> ResetSUPathDialog(uiState, viewModel)
        SettingDialogType.CLEAR_CACHE -> ClearDialog(uiState.cacheSize, viewModel)
        SettingDialogType.SEND_LOG -> LogDialog(viewModel)
        SettingDialogType.SELINUX_HIDE_WARNING -> SelinuxHideWarningDialog(uiState, viewModel)
        SettingDialogType.NONE -> { /* None */ }
    }
}

@Composable
private fun ResetSUPathDialog(uiState: SettingsUiState, viewModel: SettingsViewModel) {
    val context = LocalContext.current
    var suPath by remember { mutableStateOf(uiState.suPath) }
    val valid = suPath.startsWith("/") && suPath.trim().length > 1

    AlertDialog(
        onDismissRequest = { viewModel.dismissDialog() },
        title = { Text(stringResource(id = R.string.setting_reset_su_path)) },
        text = {
            OutlinedTextField(
                value = suPath,
                onValueChange = { suPath = it },
                label = { Text(stringResource(id = R.string.setting_reset_su_new_path)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                enabled = valid,
                onClick = {
                    viewModel.resetSuPath(suPath.trim()) { success ->
                        Toast.makeText(
                            context,
                            if (success) R.string.success else R.string.failure,
                            Toast.LENGTH_SHORT
                        ).show()
                        viewModel.refreshSuPath()
                        viewModel.dismissDialog()
                    }
                }
            ) {
                Text(stringResource(id = android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = { viewModel.dismissDialog() }) {
                Text(stringResource(id = android.R.string.cancel))
            }
        }
    )
}

@Composable
private fun SelinuxHideWarningDialog(uiState: SettingsUiState, viewModel: SettingsViewModel) {
    val kernelVersion = uiState.kernelVersionCode
    val isGki = uiState.isGki

    AlertDialog(
        onDismissRequest = { viewModel.dismissDialog() },
        title = { Text(stringResource(id = R.string.settings_selinux_hide_warning_title)) },
        text = {
            Column {
                if ((kernelVersion ?: 0) < 510) {
                    Text(
                        text = stringResource(id = R.string.settings_selinux_hide_warning_below_5_10),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(8.dp))
                }
                if (!isGki) {
                    Text(
                        text = stringResource(id = R.string.settings_selinux_hide_warning_non_gki),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { viewModel.confirmSelinuxHide() }) {
                Text(stringResource(id = android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = { viewModel.dismissDialog() }) {
                Text(stringResource(id = android.R.string.cancel))
            }
        }
    )
}

@Composable
private fun LogDialog(viewModel: SettingsViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val loadingDialog = rememberLoadingDialog()
    val logSavedMessage = stringResource(R.string.log_saved)

    val exportBugreportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/gzip")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                loadingDialog.show()
                runCatching {
                    uri.outputStream().use { output ->
                        getBugreportFile(context).inputStream().use { it.copyTo(output) }
                    }
                }.onSuccess {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, logSavedMessage, Toast.LENGTH_LONG).show()
                    }
                }
                loadingDialog.hide()
                withContext(Dispatchers.Main) {
                    viewModel.dismissDialog()
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = { viewModel.dismissDialog() },
        title = { Text(stringResource(R.string.send_log)) },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f).padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null)
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = {
                        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH_mm")
                        val current = LocalDateTime.now().format(formatter)
                        exportBugreportLauncher.launch("APatch_bugreport_${current}.tar.gz")
                    }) {
                        Text(stringResource(R.string.save_log), textAlign = TextAlign.Center)
                    }
                }
                Column(
                    modifier = Modifier.weight(1f).padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null)
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = {
                        scope.launch {
                            val bugreport = loadingDialog.withLoading {
                                withContext(Dispatchers.IO) { getBugreportFile(context) }
                            }
                            val uri = FileProvider.getUriForFile(
                                context,
                                "${BuildConfig.APPLICATION_ID}.fileprovider",
                                bugreport
                            )
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                putExtra(Intent.EXTRA_STREAM, uri)
                                setDataAndType(uri, "application/gzip")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(
                                Intent.createChooser(shareIntent, context.getString(R.string.send_log))
                            )
                            viewModel.dismissDialog()
                        }
                    }) {
                        Text(stringResource(R.string.send_log), textAlign = TextAlign.Center)
                    }
                }
            }
        },
        confirmButton = {}
    )
}

@Composable
private fun ClearDialog(cacheSize: Long, viewModel: SettingsViewModel) {
    val context = LocalContext.current
    val loading = rememberLoadingDialog()
    var confirmed by remember { mutableStateOf(false) }

    val title = stringResource(R.string.clear_cache_title)
    val message = stringResource(R.string.clear_cache_message, formatSize(cacheSize))

    if (confirmed) {
        LaunchedEffect(Unit) {
            loading.withLoading { clearAppCache(context) }
            viewModel.refreshCacheSize()
            viewModel.dismissDialog()
        }
        return
    }

    val confirmDialog = rememberConfirmDialog()
    val okText = stringResource(android.R.string.ok)
    val cancelText = stringResource(android.R.string.cancel)
    LaunchedEffect(Unit) {
        val result = confirmDialog.awaitConfirm(
            title = title,
            content = message,
            confirm = okText,
            dismiss = cancelText
        )
        if (result == ConfirmResult.Confirmed) {
            confirmed = true
        } else {
            viewModel.dismissDialog()
        }
    }
}
