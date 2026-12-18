package me.bmax.apatch.ui.page.settings

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Commit
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Update
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import me.bmax.apatch.APApplication
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.SwitchItem
import me.bmax.apatch.ui.component.UninstallType
import me.bmax.apatch.ui.navigation.LocalNavigator
import me.bmax.apatch.ui.page.patch.PatchMode
import me.bmax.apatch.util.formatSize
import me.bmax.apatch.util.ui.LocalSnackbarHost

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingScreen(
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 0.dp,
    isCurrentPage: Boolean = true,
    viewModel: SettingsViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackBarHost = LocalSnackbarHost.current
    val navigator = LocalNavigator.current
    val context = LocalContext.current

    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
    var showUninstallDialog by remember { mutableStateOf(false) }

    SettingsDialogOverlay(uiState, viewModel)

    if (showLanguageDialog) {
        LanguageDialog(uiState.currentLanguageIndex) { index ->
            showLanguageDialog = false
            val values = context.resources.getStringArray(R.array.languages_values)
            val tag = if (index == 0) "" else values[index]
            viewModel.updateLanguage(context, tag, index)
        }
    }

    if (showUninstallDialog) {
        UninstallDialog(
            isJailbreak = uiState.isJailbreak,
            onDismiss = { showUninstallDialog = false }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.settings)) })
        },
        snackbarHost = { SnackbarHost(snackBarHost) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = paddingValues.calculateBottomPadding() + bottomPadding + 24.dp)
                .padding(top = paddingValues.calculateTopPadding())
        ) {
            // global mount
            if (uiState.isKpatchReady && uiState.isApatchReady) {
                SwitchItem(
                    icon = Icons.Filled.Engineering,
                    title = stringResource(id = R.string.settings_global_namespace_mode),
                    summary = stringResource(id = R.string.settings_global_namespace_mode_summary),
                    checked = uiState.isGlobalNamespaceEnabled,
                    onCheckedChange = { viewModel.toggleGlobalNamespace(it) }
                )
            }

            // hide SELinux modification
            if (uiState.isKpatchReady && uiState.isApatchReady) {
                SwitchItem(
                    icon = Icons.Filled.Security,
                    title = stringResource(id = R.string.settings_selinux_hide),
                    summary = stringResource(id = R.string.settings_selinux_hide_summary),
                    checked = uiState.selinuxHideEnabled,
                    enabled = uiState.kernelSupported || uiState.selinuxHideEnabled,
                    onCheckedChange = { viewModel.requestSelinuxHide(it) }
                )
            }

            // webview debug
            if (uiState.isApatchReady) {
                SwitchItem(
                    icon = Icons.Filled.DeveloperMode,
                    title = stringResource(id = R.string.enable_web_debugging),
                    summary = stringResource(id = R.string.enable_web_debugging_summary),
                    checked = uiState.enableWebDebugging,
                    onCheckedChange = { viewModel.setWebDebugging(it) }
                )
            }

            SwitchItem(
                icon = Icons.Filled.Update,
                title = stringResource(id = R.string.settings_check_update),
                summary = stringResource(id = R.string.settings_check_update_summary),
                checked = uiState.checkUpdate,
                onCheckedChange = { viewModel.setCheckUpdate(it) }
            )

            val languages = stringArrayResource(id = R.array.languages)
            val languageSummary = uiState.currentLanguageIndex
                .takeIf { it in languages.indices }
                ?.let { languages[it] }
                ?: stringResource(id = R.string.system_default)

            SettingsActionItem(
                icon = Icons.Filled.Translate,
                title = stringResource(R.string.settings_app_language),
                summary = languageSummary,
                onClick = { showLanguageDialog = true }
            )

            SettingsActionItem(
                icon = Icons.Rounded.Palette,
                title = stringResource(R.string.settings_theme),
                summary = stringResource(R.string.settings_theme_summary),
                onClick = { navigator.navigateToTheme() }
            )

            if (uiState.isKpatchReady) {
                SettingsActionItem(
                    icon = Icons.Filled.Commit,
                    title = stringResource(R.string.setting_reset_su_path),
                    summary = uiState.suPath.ifBlank { stringResource(R.string.setting_reset_su_path_summary) },
                    onClick = { viewModel.showDialog(SettingDialogType.RESET_SU_PATH) }
                )
            }

            SettingsActionItem(
                icon = Icons.Filled.BugReport,
                title = stringResource(R.string.send_log),
                summary = stringResource(R.string.send_log_summary),
                onClick = { viewModel.showDialog(SettingDialogType.SEND_LOG) }
            )

            SettingsActionItem(
                icon = Icons.Filled.CleaningServices,
                title = stringResource(R.string.settings_clean_cache),
                summary = formatSize(uiState.cacheSize),
                onClick = {
                    if (uiState.cacheSize > 0L) {
                        viewModel.showDialog(SettingDialogType.CLEAR_CACHE)
                    } else {
                        Toast.makeText(context, R.string.no_cache_to_clear, Toast.LENGTH_SHORT).show()
                    }
                }
            )

            if (uiState.isApatchInstalled) {
                SettingsActionItem(
                    icon = Icons.Rounded.DeleteForever,
                    title = stringResource(R.string.home_dialog_uninstall_title),
                    summary = stringResource(R.string.mode_uninstall_method_all_summary),
                    onClick = { showUninstallDialog = true }
                )
            }

            SettingsActionItem(
                icon = Icons.Filled.Info,
                title = stringResource(R.string.home_more_menu_about),
                summary = stringResource(R.string.about_summary),
                onClick = { navigator.navigateToAbout() }
            )
        }
    }
}

@Composable
private fun SettingsActionItem(
    icon: ImageVector,
    title: String,
    summary: String,
    onClick: () -> Unit
) {
    ListItem(
        leadingContent = { Icon(icon, contentDescription = null) },
        headlineContent = { Text(title) },
        supportingContent = {
            Text(
                text = summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.outline
            )
        },
        modifier = Modifier.clickable { onClick() }
    )
}

@Composable
private fun LanguageDialog(currentIndex: Int, onSelect: (Int) -> Unit) {
    val languages = stringArrayResource(id = R.array.languages)
    var selected by remember { mutableStateOf(currentIndex) }

    AlertDialog(
        onDismissRequest = { onSelect(currentIndex) },
        title = { Text(stringResource(R.string.settings_app_language)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                languages.forEachIndexed { index, language ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = selected == index,
                                onClick = {
                                    selected = index
                                    onSelect(index)
                                }
                            )
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RadioButton(selected = selected == index, onClick = {
                            selected = index
                            onSelect(index)
                        })
                        Text(language)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSelect(currentIndex) }) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    )
}

@Composable
private fun UninstallDialog(isJailbreak: Boolean, onDismiss: () -> Unit) {
    val navigator = LocalNavigator.current
    var selected by rememberSaveable { mutableStateOf<UninstallType?>(null) }
    val options = if (isJailbreak) {
        listOf(UninstallType.TEMPORARY)
    } else {
        listOf(UninstallType.TEMPORARY, UninstallType.RESTORE_STOCK_IMAGE, UninstallType.PERMANENT)
    }
    val title = stringResource(R.string.home_dialog_uninstall_title)

    val runAction = { type: UninstallType ->
        onDismiss()
        when (type) {
            UninstallType.TEMPORARY -> APApplication.uninstallApatch()
            UninstallType.RESTORE_STOCK_IMAGE -> navigator.navigateToPatches(PatchMode.UNPATCH)
            UninstallType.PERMANENT -> {
                APApplication.uninstallApatch()
                navigator.navigateToPatches(PatchMode.UNPATCH)
            }
            else -> {}
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = stringResource(R.string.home_dialog_uninstall_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                Column(modifier = Modifier.selectableGroup()) {
                    options.forEachIndexed { index, type ->
                        if (index > 0) {
                            HorizontalDivider()
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = selected == type,
                                    onClick = { selected = type }
                                )
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            RadioButton(selected = selected == type, onClick = { selected = type })
                            Column {
                                Text(
                                    text = stringResource(type.titleRes),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = stringResource(type.summaryRes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = selected != null,
                onClick = { selected?.let(runAction) }
            ) {
                Text(title, color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    )
}
