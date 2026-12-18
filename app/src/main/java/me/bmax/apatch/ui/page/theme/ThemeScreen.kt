package me.bmax.apatch.ui.page.theme

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.InvertColors
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.RadioItem
import me.bmax.apatch.ui.component.SwitchItem
import me.bmax.apatch.ui.navigation.LocalNavigator

private data class APColor(val name: String, @param:StringRes val nameId: Int)

private fun colorsList(): List<APColor> = listOf(
    APColor("amber", R.string.amber_theme),
    APColor("blue_grey", R.string.blue_grey_theme),
    APColor("blue", R.string.blue_theme),
    APColor("brown", R.string.brown_theme),
    APColor("cyan", R.string.cyan_theme),
    APColor("deep_orange", R.string.deep_orange_theme),
    APColor("deep_purple", R.string.deep_purple_theme),
    APColor("green", R.string.green_theme),
    APColor("indigo", R.string.indigo_theme),
    APColor("light_blue", R.string.light_blue_theme),
    APColor("light_green", R.string.light_green_theme),
    APColor("lime", R.string.lime_theme),
    APColor("orange", R.string.orange_theme),
    APColor("pink", R.string.pink_theme),
    APColor("purple", R.string.purple_theme),
    APColor("red", R.string.red_theme),
    APColor("sakura", R.string.sakura_theme),
    APColor("teal", R.string.teal_theme),
    APColor("yellow", R.string.yellow_theme),
)

@Composable
private fun colorNameToString(colorName: String): Int {
    return colorsList().find { it.name == colorName }?.nameId ?: R.string.blue_theme
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeScreen(viewModel: ThemeViewModel = viewModel()) {
    val navigator = LocalNavigator.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showColorDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_theme)) },
                navigationIcon = {
                    IconButton(onClick = { navigator.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            SwitchItem(
                icon = Icons.Filled.InvertColors,
                title = stringResource(R.string.settings_night_mode_follow_sys),
                summary = stringResource(R.string.settings_night_mode_follow_sys_summary),
                checked = state.nightFollowSys,
                onCheckedChange = { viewModel.setNightFollowSys(it) }
            )

            if (!state.nightFollowSys) {
                SwitchItem(
                    icon = Icons.Filled.DarkMode,
                    title = stringResource(R.string.settings_night_theme_enabled),
                    checked = state.nightEnabled,
                    onCheckedChange = { viewModel.setNightEnabled(it) }
                )
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SwitchItem(
                    icon = Icons.Filled.ColorLens,
                    title = stringResource(R.string.settings_use_system_color_theme),
                    summary = stringResource(R.string.settings_use_system_color_theme_summary),
                    checked = state.useSystemColor,
                    onCheckedChange = { viewModel.setUseSystemColor(it) }
                )
            }

            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || !state.useSystemColor) {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.settings_custom_color_theme)) },
                    supportingContent = {
                        Text(
                            text = stringResource(colorNameToString(state.customColor)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.outline
                        )
                    },
                    leadingContent = { Icon(Icons.Filled.FormatColorFill, null) },
                    modifier = Modifier.clickable { showColorDialog = true }
                )
            }

            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_page_scale)) },
                supportingContent = {
                    Text(
                        text = "${(state.pageScale * 100).toInt()}%",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.outline
                    )
                },
                leadingContent = { Icon(Icons.Filled.ZoomIn, null) },
                modifier = Modifier.clickable { viewModel.showPageScaleDialog() }
            )
        }
    }

    if (showColorDialog) {
        AlertDialog(
            onDismissRequest = { showColorDialog = false },
            title = { Text(stringResource(R.string.settings_custom_color_theme)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    colorsList().forEach { color ->
                        RadioItem(
                            title = stringResource(color.nameId),
                            selected = color.name == state.customColor,
                            onClick = {
                                showColorDialog = false
                                viewModel.setCustomColor(color.name)
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showColorDialog = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        )
    }

    if (state.showPageScaleDialog) {
        var scale by remember(state.pageScale) { mutableFloatStateOf(state.pageScale) }
        AlertDialog(
            onDismissRequest = { viewModel.dismissPageScaleDialog() },
            title = { Text(stringResource(R.string.settings_page_scale)) },
            text = {
                Column {
                    Text(stringResource(R.string.settings_page_scale_summary))
                    Slider(
                        value = scale,
                        onValueChange = { scale = it },
                        valueRange = 0.8f..1.1f,
                        steps = 5
                    )
                    Text("${(scale * 100).toInt()}%")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setPageScale(scale)
                    viewModel.dismissPageScaleDialog()
                }) {
                    Text(stringResource(android.R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissPageScaleDialog() }) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        )
    }
}
