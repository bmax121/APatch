package me.bmax.apatch.ui.page.terminal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.bmax.apatch.R
import me.bmax.apatch.ui.LocalUiMode
import me.bmax.apatch.ui.UiMode
import me.bmax.apatch.ui.component.APButton
import me.bmax.apatch.ui.component.APButtonVariant
import me.bmax.apatch.ui.component.APDialog
import me.bmax.apatch.ui.component.APText
import me.bmax.apatch.ui.theme.apatch.APatchTheme
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.window.WindowDialog

@Composable
internal fun MetaModuleWarningDialog(onDismiss: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    val onLearnMore = { uriHandler.openUri("https://apatch.dev/meta-module.html") }
    val title = stringResource(R.string.warning_of_meta_module_title)
    val summary = stringResource(R.string.warning_of_meta_module_summary)
    val learnMore = stringResource(R.string.learn_more)
    val ok = stringResource(android.R.string.ok)

    when (LocalUiMode.current) {
        UiMode.APatch -> APDialog(onDismissRequest = onDismiss) {
            APText(title, style = APatchTheme.typography.titleLarge)
            APText(
                summary,
                modifier = Modifier.padding(top = 12.dp, bottom = 18.dp),
                color = APatchTheme.colors.textSecondary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
            ) {
                APButton(onClick = onLearnMore, variant = APButtonVariant.Secondary) {
                    APText(learnMore, style = APatchTheme.typography.labelLarge)
                }
                APButton(onClick = onDismiss, variant = APButtonVariant.Primary) {
                    APText(ok, style = APatchTheme.typography.labelLarge)
                }
            }
        }

        UiMode.Miuix -> WindowDialog(show = true, title = title, onDismissRequest = onDismiss) {
            Text(summary)
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextButton(text = learnMore, onClick = onLearnMore, modifier = Modifier.weight(1f))
                TextButton(
                    text = ok,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}
