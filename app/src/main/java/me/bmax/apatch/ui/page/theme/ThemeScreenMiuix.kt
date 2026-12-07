package me.bmax.apatch.ui.page.theme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Style
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.bmax.apatch.R
import me.bmax.apatch.ui.UiMode
import me.bmax.apatch.ui.component.settingsitem.DropdownItemMiuix as DropdownItem
import me.bmax.apatch.ui.component.settingsitem.SwitchItemMiuix as SwitchItem
import me.bmax.apatch.ui.component.sliderpreference.SliderPreferenceMiuix as SliderPreference
import me.bmax.apatch.ui.theme.blurEffect
import me.bmax.apatch.ui.theme.getAppBarColor
import me.bmax.apatch.ui.theme.rememberBlurBackdrop
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back

@Composable
fun ThemeScreenMiuix(
    state: ThemeUiState,
    actions: ThemeScreenActions,
    viewModel: ThemeViewModel,
) {
    val backdrop = rememberBlurBackdrop(state.blurEnabled)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            SmallTopAppBar(
                modifier = Modifier.blurEffect(backdrop),
                color = backdrop.getAppBarColor(),
                title = stringResource(R.string.settings_theme),
                navigationIcon = {
                    IconButton(onClick = actions.onBack) {
                        Icon(MiuixIcons.Back, contentDescription = null)
                    }
                },
            )
        }
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 16.dp,
                bottom = innerPadding.calculateBottomPadding() + 16.dp,
                start = innerPadding.calculateStartPadding(layoutDirection),
                end = innerPadding.calculateEndPadding(layoutDirection),
            )
        ) {
            // UI Mode
            item {
                SmallTitle(stringResource(R.string.settings_ui_mode))
                Card(modifier = Modifier.padding(horizontal = 16.dp)) {
                    DropdownItem(
                        title = stringResource(R.string.settings_ui_mode),
                        summary = if (state.uiMode == UiMode.APatch.value) {
                            stringResource(R.string.settings_ui_mode_apatch_summary)
                        } else {
                            stringResource(R.string.settings_ui_mode_miuix_summary)
                        },
                        items = listOf(stringResource(R.string.settings_ui_name_miuix), stringResource(R.string.settings_ui_name_apatch)),
                        selectedIndex = if (state.uiMode == UiMode.APatch.value) 1 else 0,
                        icon = Icons.Rounded.Dashboard,
                        onSelectedIndexChange = { index ->
                            actions.onSetUiMode(if (index == 0) UiMode.Miuix.value else UiMode.APatch.value)
                        }
                    )
                }
            }

            // Theme + Key Color + Palette Style
            item {
                SmallTitle(stringResource(R.string.settings_theme))
                Card(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SwitchItem(
                        title = stringResource(R.string.settings_blur_enabled),
                        summary = stringResource(R.string.settings_blur_enabled_summary),
                        icon = Icons.Filled.BlurOn,
                        checked = state.blurEnabled,
                        onCheckedChange = actions.onSetBlur,
                    )
                    DropdownItem(
                        title = stringResource(R.string.settings_theme),
                        summary = stringResource(R.string.settings_theme_summary),
                        items = listOf(
                            stringResource(R.string.settings_theme_mode_system),
                            stringResource(R.string.settings_theme_mode_light),
                            stringResource(R.string.settings_theme_mode_dark),
                            stringResource(R.string.settings_theme_mode_monet_system),
                            stringResource(R.string.settings_theme_mode_monet_light),
                            stringResource(R.string.settings_theme_mode_monet_dark),
                        ),
                        selectedIndex = state.themeMode,
                        icon = Icons.Rounded.Palette,
                        onSelectedIndexChange = { actions.onSetThemeMode(it) }
                    )
                    AnimatedVisibility(visible = state.themeMode in 3..5) {
                        Column {
                            val keyColorItems = listOf(
                                stringResource(R.string.settings_key_color_default),
                                stringResource(R.string.color_red),
                                stringResource(R.string.color_green),
                                stringResource(R.string.color_blue),
                                stringResource(R.string.color_purple),
                                stringResource(R.string.color_orange),
                                stringResource(R.string.color_teal),
                                stringResource(R.string.color_pink),
                                stringResource(R.string.color_brown),
                            )
                            DropdownItem(
                                title = stringResource(R.string.settings_key_color),
                                summary = keyColorItems.getOrElse(state.keyColorIndex) { keyColorItems.first() },
                                items = keyColorItems,
                                selectedIndex = state.keyColorIndex,
                                icon = Icons.Rounded.Colorize,
                                onSelectedIndexChange = { actions.onSetKeyColor(it) }
                            )
                        }
                    }
                }
            }

            // Page Scale
            item {
                SmallTitle(stringResource(R.string.settings_page_scale))
                Card(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SliderPreference(
                        title = stringResource(R.string.settings_page_scale),
                        summary = stringResource(R.string.settings_page_scale_summary),
                        icon = Icons.Filled.ZoomIn,
                        value = pageScale,
                        onValueChangeFinished = actions.onSetPageScale,
                        valueRange = 0.8f..1.1f,
                        keyPoints = listOf(0.8f, 0.9f, 1.0f, 1.1f),
                        onClick = { viewModel.showPageScaleDialog() },
                    )
                }
            }
        }
    }
}
