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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.distinctUntilChanged
import me.bmax.apatch.R
import me.bmax.apatch.ui.page.patchmode.OtaDirectPatchState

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
    var url by rememberSaveable { mutableStateOf(initialUrl) }
    var showError by remember { mutableStateOf(false) }
    val urlValid = isValidOtaUrl(url)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.patch_ota_dialog_title)) },
        text = {
            Column {
                OutlinedTextField(
                    value = url,
                    onValueChange = {
                        url = it
                        if (showError) showError = false
                    },
                    label = { Text(stringResource(R.string.patch_ota_url_label)) },
                    placeholder = { Text(stringResource(R.string.patch_ota_url_hint)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    isError = showError && !urlValid,
                    supportingText = if (showError && !urlValid) {
                        { Text(stringResource(R.string.patch_ota_url_invalid)) }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (!urlValid) showError = true else onConfirm(url.trim())
            }) {
                Text(stringResource(R.string.patch_ota_extract_action))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    )
}

@Composable
fun OtaPatchProgressDialog(
    state: OtaDirectPatchState,
    log: String,
    onCancel: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (!state.visible) return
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

    AlertDialog(
        onDismissRequest = { if (canDismiss) onDismiss() },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (state.isExtracting || state.isPatching) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                }
                Text(
                    text = titleText,
                    color = if (state.error.isNotEmpty()) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurface
                )
            }
        },
        text = {
            Column {
                if (state.isExtracting) {
                    state.progress?.let { progress ->
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (state.statusText.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = state.statusText,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (state.error.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = state.error,
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }

                if (log.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 100.dp, max = 260.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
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
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            when {
                state.isExtracting -> TextButton(onClick = onCancel) {
                    Text(stringResource(android.R.string.cancel))
                }
                state.isPatching -> TextButton(onClick = {}, enabled = false) {
                    Text(stringResource(R.string.patch_patching))
                }
                else -> TextButton(onClick = onDismiss) {
                    Text(stringResource(android.R.string.ok))
                }
            }
        }
    )
}
