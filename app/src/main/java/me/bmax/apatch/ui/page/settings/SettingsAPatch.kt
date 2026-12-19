package me.bmax.apatch.ui.page.settings

import android.widget.Toast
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
import me.bmax.apatch.ui.component.APButton
import me.bmax.apatch.ui.component.APButtonVariant
import me.bmax.apatch.ui.component.APCard
import me.bmax.apatch.ui.component.APDialog
import me.bmax.apatch.ui.component.APDivider
import me.bmax.apatch.ui.component.APPressIndication
import me.bmax.apatch.ui.component.APRadioIndicator
import me.bmax.apatch.ui.component.APScaffold
import me.bmax.apatch.ui.component.APSettingsGroup
import me.bmax.apatch.ui.component.APText
import me.bmax.apatch.ui.component.APTopBar
import me.bmax.apatch.ui.component.ActionItem
import me.bmax.apatch.ui.component.SwitchItem
import me.bmax.apatch.ui.component.settingsitem.DropdownItemAPatch
import me.bmax.apatch.ui.theme.apatch.APatchTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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

    var showUninstallDialog by remember { mutableStateOf(false) }

    if (showUninstallDialog) {
        UninstallDialogAPatch(
            isJailbreak = uiState.isJailbreak,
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
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = paddingValues.calculateTopPadding() + 6.dp,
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

                // SELinux mode
                if (uiState.isKpatchReady && uiState.isApatchReady) {
                    val selinuxModeItems = listOf(
                        stringResource(R.string.settings_selinux_mode_magiskpolicy),
                        stringResource(R.string.settings_selinux_mode_hide),
                        stringResource(R.string.settings_selinux_mode_avc),
                    )
                    DropdownItemAPatch(
                        title = stringResource(R.string.settings_selinux_mode),
                        summary = stringResource(R.string.settings_selinux_mode_summary),
                        items = selinuxModeItems,
                        selectedIndex = uiState.selinuxMode.ordinal,
                        icon = Icons.Filled.Security,
                        onSelectedIndexChange = { index ->
                            SelinuxMode.entries.getOrNull(index)?.let {
                                viewModel.requestSelinuxMode(it)
                            }
                        }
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
                val languagesValues = stringArrayResource(R.array.languages_values)
                DropdownItemAPatch(
                    title = stringResource(R.string.settings_app_language),
                    summary = stringResource(R.string.settings_app_language_summary),
                    items = stringArrayResource(R.array.languages).toList(),
                    selectedIndex = uiState.currentLanguageIndex,
                    icon = Icons.Filled.Translate,
                    onSelectedIndexChange = { index ->
                        val tag = if (index == 0) "" else languagesValues[index]
                        viewModel.updateLanguage(context, tag, index)
                    }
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
                if (uiState.isApatchInstalled) {
                    ActionItem(
                        title = stringResource(R.string.home_dialog_uninstall_title),
                        summary = stringResource(R.string.mode_uninstall_method_all_summary),
                        icon = Icons.Rounded.DeleteForever,
                        onClick = { showUninstallDialog = true }
                    )
                }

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
private fun UninstallDialogAPatch(
    isJailbreak: Boolean = false,
    onDismiss: () -> Unit,
) {
    val navigator = LocalNavigator.current
    val colors = APatchTheme.colors
    var selected by rememberSaveable { mutableStateOf<UninstallType?>(null) }
    val options = if (isJailbreak) {
        listOf(UninstallType.TEMPORARY)
    } else {
        UninstallType.entries.filter { it != UninstallType.NONE }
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

    APDialog(onDismissRequest = onDismiss) {
        APText(
            text = title,
            style = APatchTheme.typography.titleLarge,
            modifier = Modifier.padding(bottom = 12.dp),
        )
        Column(
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            APText(
                text = stringResource(R.string.home_dialog_uninstall_message),
                style = APatchTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
            APCard(
                modifier = Modifier.fillMaxWidth().selectableGroup(),
                containerColor = colors.background,
            ) {
                options.forEachIndexed { index, type ->
                    if (index > 0) {
                        APDivider(Modifier.padding(horizontal = 14.dp))
                    }
                    UninstallOptionRow(
                        title = stringResource(type.titleRes),
                        summary = stringResource(type.summaryRes),
                        selected = selected == type,
                        onClick = { selected = type },
                    )
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
        ) {
            APButton(
                onClick = onDismiss,
                variant = APButtonVariant.Secondary,
                modifier = Modifier.weight(1f),
            ) {
                APText(stringResource(android.R.string.cancel), style = APatchTheme.typography.labelLarge)
            }
            APButton(
                onClick = { selected?.let(runAction) },
                enabled = selected != null,
                variant = APButtonVariant.Danger,
                modifier = Modifier.weight(1f),
            ) {
                APText(title, style = APatchTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun UninstallOptionRow(
    title: String,
    summary: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = selected,
                interactionSource = null,
                indication = APPressIndication,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        APRadioIndicator(selected = selected)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            APText(title, style = APatchTheme.typography.titleSmall)
            APText(
                summary,
                style = APatchTheme.typography.bodySmall,
                color = APatchTheme.colors.textSecondary,
            )
        }
    }
}
