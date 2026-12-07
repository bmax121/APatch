package me.bmax.apatch.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.window.SecureFlagPolicy
import me.bmax.apatch.ui.theme.apatch.APatchTheme
import me.bmax.apatch.ui.theme.apatch.LocalAPContentColor
import me.bmax.apatch.ui.theme.apatch.LocalAPatchTypography
import me.bmax.apatch.util.ui.APDialogBlurBehindUtils.Companion.setupWindowBlurListener

@Composable
fun APDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    properties: DialogProperties = DialogProperties(
        decorFitsSystemWindows = true,
        usePlatformDefaultWidth = false,
        securePolicy = SecureFlagPolicy.SecureOff,
    ),
    contentPadding: PaddingValues = PaddingValues(24.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = APatchTheme.colors
    val shape = RoundedCornerShape(24.dp)

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = properties,
    ) {
        (LocalView.current.parent as? DialogWindowProvider)?.window?.let { window ->
            setupWindowBlurListener(window)
        }
        CompositionLocalProvider(LocalAPContentColor provides colors.textPrimary) {
            Column(
                modifier = modifier
                    .widthIn(min = 280.dp, max = 360.dp)
                    .fillMaxWidth(0.88f)
                    .wrapContentHeight()
                    .shadow(24.dp, shape, ambientColor = colors.scrim, spotColor = colors.scrim)
                    .clip(shape)
                    .background(colors.surface, shape)
                    .border(1.dp, colors.borderStrong, shape)
                    .padding(contentPadding),
                content = content,
            )
        }
    }
}

@Composable
internal fun APAlertDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit = {},
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable (() -> Unit)? = null,
) {
    APDialog(onDismissRequest = onDismissRequest) {
        CompositionLocalProvider(
            LocalAPContentColor provides APatchTheme.colors.textPrimary,
            LocalAPatchTypography provides APatchTheme.typography.copy(bodyMedium = APatchTheme.typography.titleLarge),
        ) {
            title()
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.weight(1f, fill = false)) { text() }
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
        ) {
            dismissButton?.invoke()
            confirmButton()
        }
    }
}
