package me.bmax.apatch.ui.page.patch

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import kotlinx.coroutines.flow.distinctUntilChanged
import me.bmax.apatch.R
import me.bmax.apatch.ui.LocalUiMode
import me.bmax.apatch.ui.UiMode
import me.bmax.apatch.ui.component.APButton
import me.bmax.apatch.ui.component.APButtonVariant
import me.bmax.apatch.ui.component.APCircularProgress
import me.bmax.apatch.ui.component.APDialog
import me.bmax.apatch.ui.component.APLinearProgress
import me.bmax.apatch.ui.component.APSurface
import me.bmax.apatch.ui.component.APText
import me.bmax.apatch.ui.component.APTextField
import me.bmax.apatch.ui.page.patchmode.OtaDirectPatchState
import me.bmax.apatch.ui.theme.apatch.APatchTheme
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

private fun isValidOtaUrl(url: String): Boolean {
    val trimmed = url.trim()
    return (trimmed.startsWith("http://", ignoreCase = true) ||
        trimmed.startsWith("https://", ignoreCase = true)) &&
        trimmed.length > 10 &&
        !trimmed.any { it.isWhitespace() }
}

@Composable
fun OtaUrlDialog(
    initialUrl: String = "",
    onDismiss: () -> Unit,
    onConfirm: (url: String) -> Unit,
) {
    when (LocalUiMode.current) {
        UiMode.Miuix -> OtaUrlDialogMiuix(initialUrl, onDismiss, onConfirm)
        UiMode.APatch -> OtaUrlDialogAPatch(initialUrl, onDismiss, onConfirm)
    }
}

@Composable
private fun OtaUrlDialogAPatch(
    initialUrl: String,
    onDismiss: () -> Unit,
    onConfirm: (url: String) -> Unit,
) {
    val colors = APatchTheme.colors
    var url by rememberSaveable { mutableStateOf(initialUrl) }
    var showError by remember { mutableStateOf(false) }

    val urlValid = isValidOtaUrl(url)

    APDialog(onDismissRequest = onDismiss) {
        APText(
            text = stringResource(R.string.patch_ota_dialog_title),
            style = APatchTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary,
        )
        Spacer(Modifier.height(14.dp))

        APTextField(
            value = url,
            onValueChange = {
                url = it
                if (showError) showError = false
            },
            label = stringResource(R.string.patch_ota_url_label),
            placeholder = stringResource(R.string.patch_ota_url_hint),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            isError = showError && !urlValid,
            modifier = Modifier.fillMaxWidth(),
        )
        if (showError && !urlValid) {
            Spacer(Modifier.height(4.dp))
            APText(
                text = stringResource(R.string.patch_ota_url_invalid),
                style = APatchTheme.typography.bodySmall,
                color = colors.danger,
            )
        }

        Spacer(Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
        ) {
            APButton(
                onClick = onDismiss,
                variant = APButtonVariant.Secondary,
                shape = RoundedCornerShape(12.dp),
            ) {
                APText(stringResource(android.R.string.cancel))
            }
            APButton(
                onClick = {
                    if (!urlValid) {
                        showError = true
                    } else {
                        onConfirm(url.trim())
                    }
                },
                variant = APButtonVariant.Primary,
                shape = RoundedCornerShape(12.dp),
            ) {
                APText(stringResource(R.string.patch_ota_extract_action))
            }
        }
    }
}

@Composable
private fun OtaUrlDialogMiuix(
    initialUrl: String,
    onDismiss: () -> Unit,
    onConfirm: (url: String) -> Unit,
) {
    var url by rememberSaveable { mutableStateOf(initialUrl) }
    var showError by remember { mutableStateOf(false) }

    val urlValid = isValidOtaUrl(url)

    WindowDialog(
        show = true,
        title = stringResource(R.string.patch_ota_dialog_title),
        onDismissRequest = onDismiss,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            TextField(
                value = url,
                label = stringResource(R.string.patch_ota_url_label),
                onValueChange = {
                    url = it
                    if (showError) showError = false
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier.fillMaxWidth(),
            )
            if (showError && !urlValid) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.patch_ota_url_invalid),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.error,
                )
            }

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextButton(
                    text = stringResource(android.R.string.cancel),
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = stringResource(R.string.patch_ota_extract_action),
                    onClick = {
                        if (!urlValid) {
                            showError = true
                        } else {
                            onConfirm(url.trim())
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}

@Composable
fun OtaPatchProgressDialog(
    state: OtaDirectPatchState,
    log: String,
    onCancel: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (!state.visible) return
    when (LocalUiMode.current) {
        UiMode.Miuix -> OtaPatchProgressDialogMiuix(state, log, onCancel, onDismiss)
        UiMode.APatch -> OtaPatchProgressDialogAPatch(state, log, onCancel, onDismiss)
    }
}

@Composable
private fun OtaPatchProgressDialogAPatch(
    state: OtaDirectPatchState,
    log: String,
    onCancel: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = APatchTheme.colors
    val logScrollState = rememberScrollState()
    val canDismiss = !state.isExtracting && !state.isPatching

    LaunchedEffect(Unit) {
        snapshotFlow { logScrollState.maxValue }
            .distinctUntilChanged()
            .collect { logScrollState.scrollTo(it) }
    }

    val titleText = when {
        state.error.isNotEmpty() -> stringResource(R.string.patch_error_title)
        state.isDone -> stringResource(R.string.patch_ota_done)
        state.isPatching -> stringResource(R.string.patch_patching)
        else -> stringResource(R.string.patch_ota_extracting)
    }

    APDialog(
        onDismissRequest = { if (canDismiss) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = canDismiss,
            dismissOnClickOutside = canDismiss,
            decorFitsSystemWindows = true,
            usePlatformDefaultWidth = false,
            securePolicy = SecureFlagPolicy.SecureOff,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (state.isExtracting || state.isPatching) {
                APCircularProgress(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
            }
            APText(
                text = titleText,
                style = APatchTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (state.error.isNotEmpty()) colors.danger else colors.textPrimary,
            )
        }

        if (state.isExtracting) {
            state.progress?.let { progress ->
                Spacer(Modifier.height(12.dp))
                APLinearProgress(progress = progress)
            }
            if (state.statusText.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                APText(
                    text = state.statusText,
                    style = APatchTheme.typography.mono,
                    fontSize = 11.sp,
                    color = colors.textSecondary,
                )
            }
        }

        if (state.error.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            APSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = colors.dangerSubtle,
                contentColor = colors.danger,
            ) {
                APText(
                    text = state.error,
                    modifier = Modifier.padding(12.dp),
                    style = APatchTheme.typography.bodySmall,
                    color = colors.danger,
                )
            }
        }

        if (log.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            APSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 100.dp, max = 260.dp),
                shape = RoundedCornerShape(12.dp),
                color = colors.surfaceVariant,
            ) {
                SelectionContainer {
                    APText(
                        modifier = Modifier
                            .verticalScroll(logScrollState)
                            .padding(10.dp)
                            .fillMaxWidth(),
                        text = log,
                        fontSize = 11.sp,
                        style = APatchTheme.typography.mono,
                        lineHeight = 16.sp,
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            when {
                state.isExtracting -> {
                    APButton(
                        onClick = onCancel,
                        variant = APButtonVariant.Secondary,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        APText(stringResource(android.R.string.cancel))
                    }
                }
                state.isPatching -> {
                    APButton(
                        onClick = {},
                        enabled = false,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        APText(stringResource(R.string.patch_patching))
                    }
                }
                else -> {
                    APButton(
                        onClick = onDismiss,
                        variant = APButtonVariant.Primary,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        APText(stringResource(android.R.string.ok))
                    }
                }
            }
        }
    }
}

@Composable
private fun OtaPatchProgressDialogMiuix(
    state: OtaDirectPatchState,
    log: String,
    onCancel: () -> Unit,
    onDismiss: () -> Unit,
) {
    val logScrollState = rememberScrollState()
    val canDismiss = !state.isExtracting && !state.isPatching

    LaunchedEffect(Unit) {
        snapshotFlow { logScrollState.maxValue }
            .distinctUntilChanged()
            .collect { logScrollState.scrollTo(it) }
    }

    val titleText = when {
        state.error.isNotEmpty() -> stringResource(R.string.patch_error_title)
        state.isDone -> stringResource(R.string.patch_ota_done)
        state.isPatching -> stringResource(R.string.patch_patching)
        else -> stringResource(R.string.patch_ota_extracting)
    }

    WindowDialog(
        show = true,
        title = titleText,
        onDismissRequest = { if (canDismiss) onDismiss() },
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (state.isExtracting || state.isPatching) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    InfiniteProgressIndicator()
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = state.statusText.ifBlank { titleText },
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
                state.progress?.let { progress ->
                    Spacer(Modifier.height(10.dp))
                    APLinearProgress(
                        progress = progress,
                        color = MiuixTheme.colorScheme.primary,
                    )
                }
            }

            if (state.error.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = state.error,
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.error,
                )
            }

            if (log.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 100.dp, max = 260.dp),
                ) {
                    SelectionContainer {
                        Text(
                            modifier = Modifier
                                .verticalScroll(logScrollState)
                                .padding(10.dp)
                                .fillMaxWidth(),
                            text = log,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 16.sp,
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            when {
                state.isExtracting -> {
                    TextButton(
                        text = stringResource(android.R.string.cancel),
                        onClick = onCancel,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                state.isPatching -> {
                    TextButton(
                        text = stringResource(R.string.patch_patching),
                        enabled = false,
                        onClick = {},
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                else -> {
                    TextButton(
                        text = stringResource(android.R.string.ok),
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                }
            }
        }
    }
}
