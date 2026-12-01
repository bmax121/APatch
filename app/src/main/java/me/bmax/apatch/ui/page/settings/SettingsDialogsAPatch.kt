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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.bmax.apatch.BuildConfig
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.APAlertDialog
import me.bmax.apatch.ui.component.APButton
import me.bmax.apatch.ui.component.APDialog
import me.bmax.apatch.ui.component.APSettingsGroup
import me.bmax.apatch.ui.component.APText
import me.bmax.apatch.ui.component.APTextField
import me.bmax.apatch.ui.component.ActionItem
import me.bmax.apatch.ui.component.dialog.rememberLoadingDialog
import me.bmax.apatch.ui.page.theme.ThemeViewModel
import me.bmax.apatch.ui.page.theme.pageScale
import me.bmax.apatch.ui.theme.apatch.APatchTheme
import me.bmax.apatch.util.getBugreportFile
import me.bmax.apatch.util.outputStream

@Composable
fun PageScaleDialogAPatch(viewModel: ThemeViewModel) {
    val currentPageScale = pageScale
    var text by remember { mutableStateOf((currentPageScale * 100).toInt().toString()) }

    APAlertDialog(
        onDismissRequest = { viewModel.dismissPageScaleDialog() },
        title = { APText(stringResource(R.string.settings_page_scale)) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                APText(stringResource(R.string.settings_page_scale_summary))
                Spacer(Modifier.height(12.dp))
                APTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = text,
                    onValueChange = { newValue ->
                        if (newValue.isEmpty()) text = ""
                        else if (newValue.all { it.isDigit() }) text = newValue
                    },
                    singleLine = true,
                    trailingContent = {
                        APText("%", style = APatchTheme.typography.bodyMedium)
                    }
                )
            }
        },
        confirmButton = {
            APButton(onClick = {
                val scale = (text.toIntOrNull()?.coerceIn(80, 110) ?: (currentPageScale * 100).toInt()) / 100f
                viewModel.setPageScale(scale)
                viewModel.dismissPageScaleDialog()
            }) {
                APText(stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            APButton(onClick = { viewModel.dismissPageScaleDialog() }) {
                APText(stringResource(android.R.string.cancel))
            }
        }
    )
}

@Composable
fun ResetSUPathDialogAPatch(
    uiState: SettingsUiState,
    viewModel: SettingsViewModel
) {
    val context = LocalContext.current
    var suPath by remember(uiState.suPath) { mutableStateOf(uiState.suPath) }
    val isPathValid = suPath.startsWith("/") && suPath.trim().length > 1

    APDialog(onDismissRequest = { viewModel.dismissDialog() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            APText(
                text = stringResource(R.string.setting_reset_su_path),
                style = APatchTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(8.dp))
            APText(
                text = stringResource(R.string.setting_reset_su_path_summary),
                style = APatchTheme.typography.bodyMedium,
                color = APatchTheme.colors.textSecondary
            )
            Spacer(Modifier.height(16.dp))
            APTextField(
                value = suPath,
                onValueChange = { suPath = it },
                label = stringResource(R.string.setting_reset_su_new_path),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                APButton(onClick = { viewModel.dismissDialog() }) {
                    APText(stringResource(android.R.string.cancel))
                }
                Spacer(Modifier.width(8.dp))
                APButton(
                    onClick = {
                        viewModel.resetSuPath(suPath) { success ->
                            Toast.makeText(
                                context,
                                if (success) R.string.success else R.string.failure,
                                Toast.LENGTH_SHORT
                            ).show()
                            viewModel.dismissDialog()
                        }
                    },
                    enabled = isPathValid
                ) {
                    APText(stringResource(android.R.string.ok))
                }
            }
        }
    }
}

@Composable
fun LogDialogAPatch(viewModel: SettingsViewModel) {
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

    APDialog(onDismissRequest = { viewModel.dismissDialog() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp, bottom = 16.dp),
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
        ) {
            APText(
                text = stringResource(R.string.send_log),
                style = APatchTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            Spacer(Modifier.height(24.dp))
            APSettingsGroup {
                ActionItem(
                    icon = Icons.Filled.Save,
                    title = stringResource(R.string.save_log),
                    summary = stringResource(R.string.send_log_summary),
                    onClick = {
                        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH_mm")
                        val current = LocalDateTime.now().format(formatter)
                        exportBugreportLauncher.launch("APatch_bugreport_${current}.tar.gz")
                    }
                )
                ActionItem(
                    icon = Icons.Filled.Share,
                    title = stringResource(R.string.send_log),
                    summary = stringResource(R.string.send_log_summary),
                    onClick = {
                        scope.launch {
                            val bugreport = loadingDialog.withLoading {
                                withContext(Dispatchers.IO) { getBugreportFile(context) }
                            }
                            val uri = androidx.core.content.FileProvider.getUriForFile(
                                context,
                                "${BuildConfig.APPLICATION_ID}.fileprovider",
                                bugreport
                            )
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                putExtra(Intent.EXTRA_STREAM, uri)
                                setDataAndType(uri, "application/gzip")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, logSavedMessage))
                            viewModel.dismissDialog()
                        }
                    }
                )
            }
            Spacer(Modifier.height(16.dp))
            APButton(
                onClick = { viewModel.dismissDialog() },
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                APText(stringResource(android.R.string.cancel))
            }
        }
    }
}

@Composable
fun SelinuxHideWarningDialogAPatch(
    uiState: SettingsUiState,
    viewModel: SettingsViewModel
) {
    APDialog(onDismissRequest = { viewModel.dismissDialog() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            APText(
                text = stringResource(R.string.settings_selinux_hide_warning_title),
                style = APatchTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            if ((uiState.kernelVersionCode ?: 0) < 510) {
                Spacer(Modifier.height(8.dp))
                APText(
                    text = stringResource(R.string.settings_selinux_hide_warning_below_5_10),
                    style = APatchTheme.typography.bodyMedium,
                    color = APatchTheme.colors.textSecondary
                )
            }
            if (!uiState.isGki) {
                Spacer(Modifier.height(8.dp))
                APText(
                    text = stringResource(R.string.settings_selinux_hide_warning_non_gki),
                    style = APatchTheme.typography.bodyMedium,
                    color = APatchTheme.colors.textSecondary
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                APButton(onClick = { viewModel.dismissDialog() }) {
                    APText(stringResource(android.R.string.cancel))
                }
                Spacer(Modifier.width(8.dp))
                APButton(onClick = { viewModel.confirmSelinuxHide() }) {
                    APText(stringResource(android.R.string.ok))
                }
            }
        }
    }
}
