package me.bmax.apatch.ui.page.theme

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.bmax.apatch.R
import me.bmax.apatch.ui.UiMode
import me.bmax.apatch.ui.component.APScaffold
import me.bmax.apatch.ui.component.APSettingsGroup
import me.bmax.apatch.ui.component.APTopBar
import me.bmax.apatch.ui.component.ActionItem
import me.bmax.apatch.ui.component.RadioItem
import me.bmax.apatch.ui.component.SwitchItem
import me.bmax.apatch.ui.theme.apatch.AccentPresets

@Composable
internal fun ThemeScreenAPatch(
    state: ThemeUiState,
    actions: ThemeScreenActions,
    viewModel: ThemeViewModel,
) {
    APScaffold(
        topBar = {
            APTopBar(title = stringResource(R.string.settings_theme), onBack = actions.onBack)
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding())
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            APSettingsGroup(title = stringResource(R.string.settings_ui_mode)) {
                RadioItem(
                    title = stringResource(R.string.settings_ui_name_apatch),
                    selected = state.uiMode == UiMode.APatch.value,
                    onClick = { actions.onSetUiMode(UiMode.APatch.value) },
                )
                RadioItem(
                    title = stringResource(R.string.settings_ui_name_miuix),
                    selected = state.uiMode == UiMode.Miuix.value,
                    onClick = { actions.onSetUiMode(UiMode.Miuix.value) },
                )
            }
            APSettingsGroup(title = stringResource(R.string.settings_theme)) {
                listOf(
                    R.string.settings_theme_mode_system,
                    R.string.settings_theme_mode_light,
                    R.string.settings_theme_mode_dark,
                ).forEachIndexed { index, title ->
                    RadioItem(
                        title = stringResource(title),
                        selected = state.themeMode % 3 == index,
                        onClick = { actions.onSetThemeMode(index) },
                    )
                }
                ActionItem(
                    title = stringResource(R.string.settings_page_scale),
                    onClick = viewModel::showPageScaleDialog,
                )
            }
            APSettingsGroup(title = stringResource(R.string.settings_custom_color_theme)) {
                val supportsSystemAccent = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                if (supportsSystemAccent) {
                    SwitchItem(
                        title = stringResource(R.string.settings_use_system_color_theme),
                        summary = stringResource(R.string.settings_use_system_color_theme_summary),
                        checked = state.useSystemAccent,
                        onCheckedChange = viewModel::setUseSystemAccent,
                    )
                }
                if (!supportsSystemAccent || !state.useSystemAccent) {
                    AccentPresets.forEach { preset ->
                        RadioItem(
                            title = stringResource(preset.nameRes),
                            selected = state.accentPreset == preset.key,
                            onClick = { viewModel.setAccentPreset(preset.key) },
                        )
                    }
                }
            }
        }
    }
}
