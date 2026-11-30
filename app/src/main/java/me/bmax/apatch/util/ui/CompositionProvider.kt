package me.bmax.apatch.util.ui

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.dp
import me.bmax.apatch.ui.component.APSnackbarHostState

val LocalSnackbarHost = compositionLocalOf<APSnackbarHostState> {
    error("CompositionLocal LocalSnackbarController not present")
}

val LocalAPBottomBarPadding = compositionLocalOf { 0.dp }
val LocalAPBottomBarVisible = compositionLocalOf { false }
