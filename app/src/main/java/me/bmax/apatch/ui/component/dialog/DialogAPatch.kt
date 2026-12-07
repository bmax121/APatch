package me.bmax.apatch.ui.component.dialog

import android.graphics.text.LineBreaker
import android.os.Build
import android.text.Layout
import android.text.method.LinkMovementMethod
import android.view.ViewGroup
import android.widget.TextView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.noties.markwon.Markwon
import io.noties.markwon.utils.NoCopySpannableFactory
import me.bmax.apatch.ui.component.APAlertDialog
import me.bmax.apatch.ui.component.APButton
import me.bmax.apatch.ui.component.APButtonVariant
import me.bmax.apatch.ui.component.APSurface
import me.bmax.apatch.ui.component.APText
import me.bmax.apatch.ui.component.dialog.ConfirmDialogVisuals
import me.bmax.apatch.ui.component.loadingindicator.LoadingIndicator
import me.bmax.apatch.ui.theme.apatch.APatchTheme

@Composable
internal fun LoadingDialogAPatch() {
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnClickOutside = false,
            dismissOnBackPress = false,
            usePlatformDefaultWidth = false
        )
    ) {
        APSurface(
            modifier = Modifier.size(100.dp),
            shape = RoundedCornerShape(16.dp),
            color = APatchTheme.colors.background
        ) {
            Box(
                contentAlignment = Alignment.Center,
            ) {
                LoadingIndicator()
            }
        }
    }
}

@Composable
internal fun ConfirmDialogAPatch(
    visuals: ConfirmDialogVisuals,
    confirm: () -> Unit,
    dismiss: () -> Unit
) {
    APAlertDialog(
        onDismissRequest = dismiss,
        title = { APText(visuals.title) },
        text = {
            if (visuals.isMarkdown) {
                MarkdownContentAPatch(content = visuals.content)
            } else {
                APText(text = visuals.content)
            }
        },
        confirmButton = {
            APButton(onClick = confirm, variant = APButtonVariant.Primary) {
                APText(
                    visuals.confirm ?: stringResource(id = android.R.string.ok),
                    style = APatchTheme.typography.labelLarge,
                )
            }
        },
        dismissButton = {
            APButton(onClick = dismiss, variant = APButtonVariant.Secondary) {
                APText(
                    visuals.dismiss ?: stringResource(id = android.R.string.cancel),
                    style = APatchTheme.typography.labelLarge,
                )
            }
        }
    )
}

@Composable
private fun MarkdownContentAPatch(content: String) {
    val contentColor = APatchTheme.colors.textPrimary.toArgb()

    AndroidView(
        factory = { context ->
            TextView(context).apply {
                movementMethod = LinkMovementMethod.getInstance()
                setSpannableFactory(NoCopySpannableFactory.getInstance())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    breakStrategy = LineBreaker.BREAK_STRATEGY_SIMPLE
                    hyphenationFrequency = Layout.HYPHENATION_FREQUENCY_NONE
                }

                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                )
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight(),
        update = {
            Markwon.create(it.context).setMarkdown(it, content)
            it.setTextColor(contentColor)
        }
    )
}

@Composable
internal fun EditableDialogAPatch(
    title: String,
    content: @Composable () -> Unit,
    confirmText: String?,
    dismissText: String?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    APAlertDialog(
        onDismissRequest = onDismiss,
        title = { APText(title) },
        text = content,
        confirmButton = {
            APButton(onClick = onConfirm, variant = APButtonVariant.Primary) {
                APText(
                    confirmText ?: stringResource(id = android.R.string.ok),
                    style = APatchTheme.typography.labelLarge,
                )
            }
        },
        dismissButton = {
            APButton(onClick = onDismiss, variant = APButtonVariant.Secondary) {
                APText(
                    dismissText ?: stringResource(id = android.R.string.cancel),
                    style = APatchTheme.typography.labelLarge,
                )
            }
        }
    )
}
