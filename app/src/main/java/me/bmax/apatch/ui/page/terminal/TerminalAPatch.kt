package me.bmax.apatch.ui.page.terminal

import android.os.Environment
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.foundation.text.BasicText
import me.bmax.apatch.ui.component.APFloatingActionButton
import me.bmax.apatch.ui.component.APIcon
import me.bmax.apatch.ui.component.APIconButton
import me.bmax.apatch.ui.component.APTopBar
import me.bmax.apatch.ui.component.APScaffold
import me.bmax.apatch.ui.theme.apatch.APatchTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.KeyEventBlocker
import me.bmax.apatch.ui.navigation.TERMINAL_TASK_TYPE
import me.bmax.apatch.util.rebootJailbreakAware
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TerminalScreenAPatch(
    taskType: TERMINAL_TASK_TYPE,
    onBack: () -> Unit,
    viewModel: TerminalViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val logs = viewModel.logs.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        snapshotFlow { scrollState.maxValue }
            .distinctUntilChanged()
            .collect { scrollState.scrollTo(it) }
    }

    APScaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            APTopBar(
                title = stringResource(
                    if (taskType == TERMINAL_TASK_TYPE.INSTALL) R.string.apm_install else R.string.apm_action
                ),
                onBack = onBack,
                actions = {
                    APIconButton(onClick = {
                        scope.launch(Dispatchers.IO) {
                            runCatching {
                                val format = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
                                val file = File(
                                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                                    "APatch_${taskType.name}_${format.format(Date())}.log",
                                )
                                file.writeText(viewModel.getFullLog())
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(context, R.string.log_saved, Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }) {
                        APIcon(Icons.Filled.Save, contentDescription = stringResource(R.string.save_log))
                    }
                },
            )
        },
        floatingActionButton = {
            if (taskType == TERMINAL_TASK_TYPE.INSTALL && state.isFinished && state.isSuccess) {
                APFloatingActionButton(
                    tonal = true,
                    onClick = { scope.launch(Dispatchers.IO) { rebootJailbreakAware() } }
                ) {
                    APIcon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.reboot),
                        tint = APatchTheme.colors.accent,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    ) { innerPadding ->
        KeyEventBlocker { it.key == Key.VolumeDown || it.key == Key.VolumeUp }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState),
        ) {
            BasicText(
                modifier = Modifier.padding(12.dp),
                text = logs.value,
                style = TextStyle(
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = APatchTheme.colors.textPrimary
                )
            )
        }
    }
}
