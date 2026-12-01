package me.bmax.apatch.ui.page.settings

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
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
import me.bmax.apatch.ui.component.APButton
import me.bmax.apatch.ui.component.APButtonVariant
import me.bmax.apatch.ui.component.APDialog
import me.bmax.apatch.ui.component.APScaffold
import me.bmax.apatch.ui.component.APSettingsGroup
import me.bmax.apatch.ui.component.APText
import me.bmax.apatch.ui.component.APTopBar
import me.bmax.apatch.ui.component.ActionItem
import me.bmax.apatch.ui.component.RadioItem
import me.bmax.apatch.ui.component.SwitchItem
import me.bmax.apatch.ui.theme.apatch.APatchTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import me.bmax.apatch.APApplication
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.UninstallType
import me.bmax.apatch.ui.navigation.LocalNavigator
import me.bmax.apatch.ui.page.patch.PatchMode
import me.bmax.apatch.util.formatSize

@Composable
fun SettingScreenAPatch(
    modifier: Modifier,
    viewModel: SettingsViewModel,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val navigator = LocalNavigator.current

    var showLanguageDialog by remember { mutableStateOf(false) }
    var showUninstallDialog by remember { mutableStateOf(false) }

    if (showLanguageDialog) {
        LanguageDialogAPatch(
            current = uiState.currentLanguageIndex,
            onDismiss = { showLanguageDialog = false },
            viewModel = viewModel,
        )
    }

    if (showUninstallDialog) {
        UninstallDialogAPatch(
            onDismiss = { showUninstallDialog = false },
        )
    }

    APScaffold(
        modifier = modifier,
        topBar = { APTopBar(title = stringResource(R.string.settings)) },
    ) { paddingValues ->
        SettingsDialogOverlay(uiState, viewModel)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = paddingValues.calculateTopPadding())
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 6.dp,
                    bottom = paddingValues.calculateBottomPadding() + 24.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            APSettingsGroup {
                // Global mount
                if (uiState.isKpatchReady && uiState.isApatchReady) {
                    SwitchItem(
                        title = stringResource(R.string.settings_global_namespace_mode),
                        summary = stringResource(R.string.settings_global_namespace_mode_summary),
                        icon = Icons.Filled.Engineering,
                        checked = uiState.isGlobalNamespaceEnabled,
                        onCheckedChange = { viewModel.toggleGlobalNamespace(it) }
                    )
                }

                // Hide SELinux modification
                if (uiState.isKpatchReady && uiState.isApatchReady) {
                    SwitchItem(
                        title = stringResource(R.string.settings_selinux_hide),
                        summary = stringResource(R.string.settings_selinux_hide_summary),
                        icon = Icons.Filled.Security,
                        checked = uiState.selinuxHideEnabled,
                        enabled = uiState.kernelSupported || uiState.selinuxHideEnabled,
                        onCheckedChange = { viewModel.requestSelinuxHide(it) }
                    )
                }

                // WebView Debug
                if (uiState.isApatchReady) {
                    SwitchItem(
                        title = stringResource(R.string.enable_web_debugging),
                        summary = stringResource(R.string.enable_web_debugging_summary),
                        icon = Icons.Filled.DeveloperMode,
                        checked = uiState.enableWebDebugging,
                        onCheckedChange = { viewModel.setWebDebugging(it) }
                    )
                }
                // Check Update
                SwitchItem(
                    title = stringResource(R.string.settings_check_update),
                    summary = stringResource(R.string.settings_check_update_summary),
                    icon = Icons.Filled.Update,
                    checked = uiState.checkUpdate,
                    onCheckedChange = { isChecked ->
                        viewModel.setCheckUpdate(isChecked)
                    }
                )

                // language
                val languageName = stringArrayResource(R.array.languages)[uiState.currentLanguageIndex]
                ActionItem(
                    title = stringResource(R.string.settings_app_language),
                    summary = languageName,
                    icon = Icons.Filled.Translate,
                    onClick = { showLanguageDialog = true }
                )
                // Theme
                ActionItem(
                    title = stringResource(R.string.settings_theme),
                    summary = stringResource(R.string.settings_theme_summary),
                    icon = Icons.Rounded.Palette,
                    onClick = { navigator.navigateToTheme() }
                )

                // reset su path
                if (uiState.isKpatchReady) {
                    ActionItem(
                        title = stringResource(R.string.setting_reset_su_path),
                        summary = stringResource(R.string.setting_reset_su_path_summary),
                        icon = Icons.Filled.Commit,
                        onClick = { viewModel.showDialog(SettingDialogType.RESET_SU_PATH) }
                    )
                }

                // save log
                ActionItem(
                    title = stringResource(R.string.send_log),
                    summary = stringResource(R.string.send_log_summary),
                    icon = Icons.Filled.BugReport,
                    onClick = { viewModel.showDialog(SettingDialogType.SEND_LOG) }
                )

                // clean cache
                ActionItem(
                    title = stringResource(R.string.settings_clean_cache),
                    summary = formatSize(uiState.cacheSize),
                    icon = Icons.Filled.CleaningServices,
                    onClick = {
                        if (uiState.cacheSize > 0L) {
                            viewModel.showDialog(SettingDialogType.CLEAR_CACHE)
                        } else {
                            Toast.makeText(context, R.string.no_cache_to_clear, Toast.LENGTH_SHORT).show()
                        }
                    }
                )

                // uninstall
                ActionItem(
                    title = stringResource(R.string.home_dialog_uninstall_title),
                    summary = stringResource(R.string.mode_uninstall_method_all_summary),
                    icon = Icons.Rounded.DeleteForever,
                    onClick = { showUninstallDialog = true }
                )

                // about
                ActionItem(
                    title = stringResource(R.string.home_more_menu_about),
                    summary = stringResource(R.string.about_summary),
                    icon = Icons.Filled.Info,
                    onClick = { navigator.navigateToAbout() }
                )
            }
        }
    }
}

@Composable
private fun LanguageDialogAPatch(
    current: Int,
    onDismiss: () -> Unit,
    viewModel: SettingsViewModel,
) {
    val context = LocalContext.current
    val languages = stringArrayResource(R.array.languages)
    val languagesValues = stringArrayResource(R.array.languages_values)

    APDialog(onDismissRequest = onDismiss) {
        APText(
            text = stringResource(R.string.settings_app_language),
            style = APatchTheme.typography.titleLarge,
            color = APatchTheme.colors.textPrimary,
            modifier = Modifier.padding(bottom = 10.dp),
        )
        LazyColumn(modifier = Modifier.heightIn(max = 380.dp)) {
            itemsIndexed(languages) { index, language ->
                RadioItem(
                    title = language,
                    selected = current == index,
                    onClick = {
                        val tag = if (index == 0) "" else languagesValues[index]
                        viewModel.updateLanguage(context, tag, index)
                        onDismiss()
                    },
                )
            }
        }
    }
}

@Composable
private fun UninstallDialogAPatch(onDismiss: () -> Unit) {
    val navigator = LocalNavigator.current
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

    APDialog(onDismissRequest = onDismiss) {
        APText(
            text = stringResource(R.string.home_dialog_uninstall_title),
            style = APatchTheme.typography.titleLarge,
        )
        UninstallType.entries.filter { it != UninstallType.NONE }.forEach { type ->
            ActionItem(
                icon = type.icon,
                title = stringResource(type.titleRes),
                summary = stringResource(type.summaryRes),
                onClick = { runAction(type) },
            )
        }
        APButton(onClick = onDismiss, variant = APButtonVariant.Secondary) {
            APText(stringResource(android.R.string.cancel))
        }
    }
}
