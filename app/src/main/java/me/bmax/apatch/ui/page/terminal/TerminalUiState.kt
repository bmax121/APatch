package me.bmax.apatch.ui.page.terminal

import android.os.Parcelable
import androidx.compose.runtime.Immutable
import kotlinx.parcelize.Parcelize

@Immutable
@Parcelize
data class TerminalUiState(
    val isRunning: Boolean = false,
    val isFinished: Boolean = false,
    val isSuccess: Boolean = false,
    val showMetaModuleWarning: Boolean = false,
) : Parcelable
