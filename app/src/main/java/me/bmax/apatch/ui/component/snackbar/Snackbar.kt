package me.bmax.apatch.ui.component.snackbar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import me.bmax.apatch.ui.LocalUiMode
import me.bmax.apatch.ui.UiMode
import top.yukonga.miuix.kmp.basic.SnackbarDuration
import top.yukonga.miuix.kmp.basic.SnackbarHostState as MiuixSnackbarHostState
import top.yukonga.miuix.kmp.basic.SnackbarResult as MiuixSnackbarResult
import me.bmax.apatch.ui.component.APSnackbarDuration
import me.bmax.apatch.ui.component.APSnackbarHostState
import me.bmax.apatch.ui.component.APSnackbarResult

/**
 * Dual-UI snackbar host state: holds one host per UI mode and dispatches
 * [showSnackbar] to the active mode's host.
 *
 * Returns true when the snackbar action was performed (e.g. reboot clicked).
 */
@Stable
class AppSnackbarHostState {
    val miuixState = MiuixSnackbarHostState()
    val apatchState = APSnackbarHostState()

    // Kept in sync during composition (see rememberAppSnackbarHostState)
    var mode: UiMode = UiMode.Miuix

    suspend fun showSnackbar(
        message: String,
        actionLabel: String? = null,
        duration: SnackbarDuration = SnackbarDuration.Short
    ): Boolean {
        return when (mode) {
            UiMode.Miuix ->
                miuixState.showSnackbar(
                    message = message,
                    actionLabel = actionLabel,
                    duration = duration
                ) == MiuixSnackbarResult.ActionPerformed

            UiMode.APatch ->
                apatchState.showSnackbar(
                    message = message,
                    actionLabel = actionLabel,
                    duration = if (duration == SnackbarDuration.Short) {
                        APSnackbarDuration.Short
                    } else {
                        APSnackbarDuration.Long
                    }
                ) == APSnackbarResult.ActionPerformed
        }
    }
}

@Composable
fun rememberAppSnackbarHostState(): AppSnackbarHostState {
    val state = remember { AppSnackbarHostState() }
    state.mode = LocalUiMode.current
    return state
}
