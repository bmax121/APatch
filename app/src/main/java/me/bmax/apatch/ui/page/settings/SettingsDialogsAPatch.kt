package me.bmax.apatch.ui.page.settings

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import me.bmax.apatch.ui.component.APButtonVariant
import me.bmax.apatch.ui.component.APCard
import me.bmax.apatch.ui.component.APDialog
import me.bmax.apatch.ui.component.APIcon
import me.bmax.apatch.ui.component.APSettingsGroup
import me.bmax.apatch.ui.component.APText
import me.bmax.apatch.ui.component.APTextField
import me.bmax.apatch.ui.component.ActionItem
import me.bmax.apatch.ui.component.dialog.APBottomSheet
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
            APButton(
                onClick = {
                    val scale = (text.toIntOrNull()?.coerceIn(80, 110) ?: (currentPageScale * 100).toInt()) / 100f
                    viewModel.setPageScale(scale)
                    viewModel.dismissPageScaleDialog()
                },
                variant = APButtonVariant.Primary,
            ) {
                APText(stringResource(android.R.string.ok), style = APatchTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            APButton(
                onClick = { viewModel.dismissPageScaleDialog() },
                variant = APButtonVariant.Secondary,
            ) {
                APText(stringResource(android.R.string.cancel), style = APatchTheme.typography.labelLarge)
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
        APText(
            text = stringResource(R.string.setting_reset_su_path),
            style = APatchTheme.typography.titleLarge,
            color = APatchTheme.colors.textPrimary,
            modifier = Modifier.padding(bottom = 14.dp),
        )

        APTextField(
            value = suPath,
            onValueChange = { suPath = it },
            label = stringResource(R.string.setting_reset_su_new_path),
            isError = !isPathValid,
        )

        Spacer(Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
        ) {
            APButton(
                onClick = { viewModel.dismissDialog() },
                variant = APButtonVariant.Secondary,
            ) {
                APText(stringResource(android.R.string.cancel), style = APatchTheme.typography.labelLarge)
            }
            APButton(
                enabled = isPathValid,
                variant = APButtonVariant.Primary,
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
            ) {
                APText(stringResource(android.R.string.ok), style = APatchTheme.typography.labelLarge)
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

    APBottomSheet(onDismissRequest = { viewModel.dismissDialog() }) {
        APText(
            text = stringResource(R.string.send_log),
            style = APatchTheme.typography.titleMedium,
            color = APatchTheme.colors.textPrimary,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            APCard(
                modifier = Modifier.weight(1f),
                containerColor = APatchTheme.colors.surfaceVariant,
                shape = RoundedCornerShape(18.dp),
                onClick = {
                    val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH_mm")
                    val current = LocalDateTime.now().format(formatter)
                    exportBugreportLauncher.launch("APatch_bugreport_${current}.tar.gz")
                    viewModel.dismissDialog()
                },
            ) {
                LogOptionContent(Icons.Rounded.Save, stringResource(R.string.save_log))
            }

            APCard(
                modifier = Modifier.weight(1f),
                containerColor = APatchTheme.colors.surfaceVariant,
                shape = RoundedCornerShape(18.dp),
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
                },
            ) {
                LogOptionContent(Icons.Rounded.Share, stringResource(R.string.send_log))
            }
        }
    }
}

@Composable
private fun LogOptionContent(icon: ImageVector, label: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 18.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(APatchTheme.colors.accentSubtle),
            contentAlignment = Alignment.Center,
        ) {
            APIcon(
                imageVector = icon,
                contentDescription = null,
                tint = APatchTheme.colors.accent,
                modifier = Modifier.size(22.dp),
            )
        }
        APText(
            text = label,
            style = APatchTheme.typography.labelLarge,
            color = APatchTheme.colors.textPrimary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun SelinuxHideWarningDialogAPatch(
    uiState: SettingsUiState,
    viewModel: SettingsViewModel
) {
    APDialog(onDismissRequest = { viewModel.dismissDialog() }) {
        APText(
            text = stringResource(R.string.settings_selinux_hide_warning_title),
            style = APatchTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 14.dp),
        )
        if ((uiState.kernelVersionCode ?: 0) < 510) {
            APText(
                text = stringResource(R.string.settings_selinux_hide_warning_below_5_10),
                style = APatchTheme.typography.bodyMedium,
                color = APatchTheme.colors.textSecondary,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
        if (!uiState.isGki) {
            APText(
                text = stringResource(R.string.settings_selinux_hide_warning_non_gki),
                style = APatchTheme.typography.bodyMedium,
                color = APatchTheme.colors.textSecondary,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
        ) {
            APButton(
                onClick = { viewModel.dismissDialog() },
                variant = APButtonVariant.Secondary,
            ) {
                APText(stringResource(android.R.string.cancel), style = APatchTheme.typography.labelLarge)
            }
            APButton(
                onClick = { viewModel.confirmSelinuxHide() },
                variant = APButtonVariant.Primary,
            ) {
                APText(stringResource(android.R.string.ok), style = APatchTheme.typography.labelLarge)
            }
        }
    }
}
