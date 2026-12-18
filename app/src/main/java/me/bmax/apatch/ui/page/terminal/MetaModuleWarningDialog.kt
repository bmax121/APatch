package me.bmax.apatch.ui.page.terminal

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import me.bmax.apatch.R

@Composable
internal fun MetaModuleWarningDialog(onDismiss: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.warning_of_meta_module_title)) },
        text = { Text(stringResource(R.string.warning_of_meta_module_summary)) },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = { uriHandler.openUri("https://apatch.dev/meta-module.html") }) {
                Text(stringResource(R.string.learn_more))
            }
        }
    )
}
