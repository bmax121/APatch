package me.bmax.apatch.ui.webui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import me.bmax.apatch.ui.component.APAlertDialog
import me.bmax.apatch.ui.component.APButton
import me.bmax.apatch.ui.component.APButtonVariant
import me.bmax.apatch.ui.component.APText
import me.bmax.apatch.ui.component.APTextField
import me.bmax.apatch.ui.theme.apatch.APatchTheme

@Composable
fun HandleWebUIEventAPatch(
    event: WebUIEvent?,
    onAlertResult: () -> Unit,
    onConfirmResult: (Boolean) -> Unit,
    onPromptResult: (String?) -> Unit
) {
    when (event) {
        is WebUIEvent.ShowAlert -> {
            val showDialog = remember(event) { mutableStateOf(true) }
            if (showDialog.value) {
                APAlertDialog(
                    onDismissRequest = {
                        onAlertResult()
                        showDialog.value = false
                    },
                    confirmButton = {
                        APButton(
                            onClick = {
                                onAlertResult()
                                showDialog.value = false
                            },
                        ) {
                            APText(stringResource(android.R.string.ok))
                        }
                    },
                    text = {
                        APText(event.message)
                    }
                )
            }
        }

        is WebUIEvent.ShowConfirm -> {
            val showDialog = remember(event) { mutableStateOf(true) }
            if (showDialog.value) {
                APAlertDialog(
                    onDismissRequest = {
                        onConfirmResult(false)
                        showDialog.value = false
                    },
                    confirmButton = {
                        APButton(
                            onClick = {
                                onConfirmResult(true)
                                showDialog.value = false
                            },
                            variant = APButtonVariant.Primary,
                        ) {
                            APText(stringResource(android.R.string.ok), style = APatchTheme.typography.labelLarge)
                        }
                    },
                    dismissButton = {
                        APButton(
                            onClick = {
                                onConfirmResult(false)
                                showDialog.value = false
                            },
                            variant = APButtonVariant.Secondary,
                        ) {
                            APText(stringResource(android.R.string.cancel), style = APatchTheme.typography.labelLarge)
                        }
                    },
                    text = {
                        APText(event.message)
                    }
                )
            }
        }

        is WebUIEvent.ShowPrompt -> {
            val showDialog = remember(event) { mutableStateOf(true) }
            var text by remember(event) { mutableStateOf(event.defaultValue) }
            if (showDialog.value) {
                APAlertDialog(
                    onDismissRequest = {
                        onPromptResult(null)
                        showDialog.value = false
                    },
                    confirmButton = {
                        APButton(
                            onClick = {
                                onPromptResult(text)
                                showDialog.value = false
                            },
                            variant = APButtonVariant.Primary,
                        ) {
                            APText(stringResource(android.R.string.ok), style = APatchTheme.typography.labelLarge)
                        }
                    },
                    dismissButton = {
                        APButton(
                            onClick = {
                                onPromptResult(null)
                                showDialog.value = false
                            },
                            variant = APButtonVariant.Secondary,
                        ) {
                            APText(stringResource(android.R.string.cancel), style = APatchTheme.typography.labelLarge)
                        }
                    },
                    text = {
                        Column {
                            APTextField(
                                label = event.message,
                                value = text,
                                onValueChange = { text = it },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                )
            }
        }

        null -> {}
    }
}
