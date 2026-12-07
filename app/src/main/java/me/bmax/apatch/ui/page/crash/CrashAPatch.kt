package me.bmax.apatch.ui.page.crash

import android.content.ClipData
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.APFloatingActionButton
import me.bmax.apatch.ui.component.APIcon
import me.bmax.apatch.ui.component.APScaffold
import me.bmax.apatch.ui.component.APText
import me.bmax.apatch.ui.component.APTopBar
import me.bmax.apatch.ui.theme.apatch.APatchTheme

@Composable
internal fun CrashScreenAPatch(
    message: String
) {
    val colors = APatchTheme.colors
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()

    APScaffold(
        topBar = {
            APTopBar(title = stringResource(R.string.crash_handle_title))
        },
        floatingActionButton = {
            APFloatingActionButton(
                text = stringResource(R.string.crash_handle_copy),
                onClick = {
                    scope.launch {
                        clipboard.setClipEntry(
                            ClipEntry(ClipData.newPlainText("CrashLog", message)),
                        )
                    }
                }
            ) {
                APIcon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    ) { innerPadding ->
        val consoleShape = RoundedCornerShape(18.dp)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = innerPadding.calculateTopPadding() + 8.dp,
                    bottom = innerPadding.calculateBottomPadding() + 88.dp,
                    start = 16.dp,
                    end = 16.dp,
                )
                .clip(consoleShape)
                .background(colors.consoleBg, consoleShape)
                .border(1.dp, colors.consoleBorder, consoleShape)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
        ) {
            SelectionContainer {
                APText(
                    text = message,
                    style = APatchTheme.typography.mono,
                    color = colors.consoleText,
                )
            }
        }
    }
}
