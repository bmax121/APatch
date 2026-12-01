package me.bmax.apatch.ui.page.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import me.bmax.apatch.ui.LocalUiMode
import me.bmax.apatch.ui.UiMode
import me.bmax.apatch.ui.navigation.LocalNavigator
import me.bmax.apatch.ui.page.settings.PageScaleDialogAPatch
import me.bmax.apatch.ui.page.settings.PageScaleDialogMiuix

@Composable
fun ThemeScreen(viewModel: ThemeViewModel = viewModel()) {
    val navigator = LocalNavigator.current

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val keyColorIndex = viewModel.colorValues.indexOf(uiState.keyColor).coerceAtLeast(0)

    val state = ThemeUiState(
        uiMode = uiState.uiMode,
        themeMode = uiState.themeMode,
        keyColorIndex = keyColorIndex,
        blurEnabled = uiState.blurEnabled,
        useSystemAccent = uiState.useSystemAccent,
        accentPreset = uiState.accentPreset,
    )

    val currentOnBack by rememberUpdatedState(dropUnlessResumed { navigator.popBackStack() })
    val actions = remember(viewModel) {
        ThemeScreenActions(
            onBack = { currentOnBack() },
            onSetUiMode = viewModel::setUiMode,
            onSetThemeMode = viewModel::setThemeMode,
            onSetKeyColor = viewModel::setKeyColor,
            onSetPageScale = viewModel::setPageScale,
            onSetBlur = viewModel::setBlurEnabled,
        )
    }

    // Page Scale dialog
    if (uiState.showPageScaleDialog) {
        when (LocalUiMode.current) {
            UiMode.Miuix -> PageScaleDialogMiuix(viewModel)
            UiMode.APatch -> PageScaleDialogAPatch(viewModel)
        }
    }

    when (LocalUiMode.current) {
        UiMode.Miuix -> ThemeScreenMiuix(state, actions, viewModel)
        UiMode.APatch -> ThemeScreenAPatch(state, actions, viewModel)
    }
}

@Immutable
data class ThemeUiState(
    val uiMode: String,
    val themeMode: Int,
    val keyColorIndex: Int,
    val blurEnabled: Boolean,
    val useSystemAccent: Boolean,
    val accentPreset: String,
)

@Immutable
class ThemeScreenActions(
    val onBack: () -> Unit,
    val onSetUiMode: (String) -> Unit,
    val onSetThemeMode: (Int) -> Unit,
    val onSetKeyColor: (Int) -> Unit,
    val onSetPageScale: (Float) -> Unit,
    val onSetBlur: (Boolean) -> Unit,
)
