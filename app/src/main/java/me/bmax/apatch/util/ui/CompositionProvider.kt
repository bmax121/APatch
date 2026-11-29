package me.bmax.apatch.util.ui

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import me.bmax.apatch.ui.component.APSnackbarHostState

val LocalSnackbarHost = compositionLocalOf<APSnackbarHostState> {
    error("CompositionLocal LocalSnackbarController not present")
}

val LocalAPBottomBarPadding = compositionLocalOf<Dp> { 0.dp }
