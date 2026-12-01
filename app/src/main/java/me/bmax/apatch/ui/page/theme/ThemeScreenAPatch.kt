package me.bmax.apatch.ui.page.theme

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import me.bmax.apatch.R
import me.bmax.apatch.ui.UiMode
import me.bmax.apatch.ui.component.APScaffold
import me.bmax.apatch.ui.component.APSettingsGroup
import me.bmax.apatch.ui.component.APText
import me.bmax.apatch.ui.component.APTopBar
import me.bmax.apatch.ui.component.ActionItem
import me.bmax.apatch.ui.component.SwitchItem
import me.bmax.apatch.ui.component.settingsitem.DropdownItemAPatch
import me.bmax.apatch.ui.theme.apatch.APatchTheme
import me.bmax.apatch.ui.theme.apatch.AccentPresets

@Composable
internal fun ThemeScreenAPatch(
    state: ThemeUiState,
    actions: ThemeScreenActions,
    viewModel: ThemeViewModel,
) {
    val colors = APatchTheme.colors
    val uiModes = listOf(
        stringResource(R.string.settings_ui_name_apatch),
        stringResource(R.string.settings_ui_name_miuix),
    )
    val themeModes = listOf(
        stringResource(R.string.settings_theme_mode_system),
        stringResource(R.string.settings_theme_mode_light),
        stringResource(R.string.settings_theme_mode_dark),
    )
    val accentNames = AccentPresets.map { stringResource(it.nameRes) }
    val accentIndex = AccentPresets.indexOfFirst { it.key == state.accentPreset }.coerceAtLeast(0)
    val accentSwatches = AccentPresets.map { if (colors.isDark) it.darkAccent else it.lightAccent }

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
                DropdownItemAPatch(
                    icon = Icons.Rounded.Dashboard,
                    title = stringResource(R.string.settings_ui_mode),
                    summary = if (state.uiMode == UiMode.APatch.value) {
                        stringResource(R.string.settings_ui_mode_apatch_summary)
                    } else {
                        stringResource(R.string.settings_ui_mode_miuix_summary)
                    },
                    items = uiModes,
                    selectedIndex = if (state.uiMode == UiMode.APatch.value) 0 else 1,
                    onSelectedIndexChange = {
                        actions.onSetUiMode(if (it == 0) UiMode.APatch.value else UiMode.Miuix.value)
                    },
                )
                ActionItem(
                    icon = Icons.Filled.ZoomIn,
                    title = stringResource(R.string.settings_page_scale),
                    summary = stringResource(R.string.settings_page_scale_summary),
                    trailing = {
                        APText(
                            text = "${(pageScale * 100).roundToInt()}%",
                            style = APatchTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )
                    },
                    onClick = viewModel::showPageScaleDialog,
                )
            }

            APSettingsGroup(title = stringResource(R.string.settings_theme)) {
                SwitchItem(
                    icon = Icons.Filled.BlurOn,
                    title = stringResource(R.string.settings_blur_enabled),
                    summary = stringResource(R.string.settings_blur_enabled_summary),
                    checked = state.blurEnabled,
                    onCheckedChange = actions.onSetBlur,
                )
                DropdownItemAPatch(
                    icon = Icons.Rounded.Palette,
                    title = stringResource(R.string.settings_theme),
                    summary = stringResource(R.string.settings_theme_summary),
                    items = themeModes,
                    selectedIndex = state.themeMode % 3,
                    onSelectedIndexChange = actions.onSetThemeMode,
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
                    DropdownItemAPatch(
                        icon = Icons.Rounded.Colorize,
                        title = stringResource(R.string.settings_key_color),
                        items = accentNames,
                        selectedIndex = accentIndex,
                        valueColor = accentSwatches[accentIndex],
                        itemColors = accentSwatches,
                        onSelectedIndexChange = { viewModel.setAccentPreset(AccentPresets[it].key) },
                    )
                }
            }
        }
    }
}
