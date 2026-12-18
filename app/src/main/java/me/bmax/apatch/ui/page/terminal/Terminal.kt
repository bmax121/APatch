package me.bmax.apatch.ui.page.terminal

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.KeyEventBlocker
import me.bmax.apatch.ui.component.dialog.rememberRebootAction
import me.bmax.apatch.ui.navigation.MODULE_TYPE
import me.bmax.apatch.ui.navigation.TERMINAL_TASK_TYPE
import me.bmax.apatch.ui.navigation.TERMINAL_TASK_TYPE.ACTION
import me.bmax.apatch.ui.navigation.TERMINAL_TASK_TYPE.INSTALL
import me.bmax.apatch.util.RebootMode
import me.bmax.apatch.util.ui.LocalSnackbarHost

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TerminalScreen(
    taskType: TERMINAL_TASK_TYPE,
    targetId: String,
    targetIds: List<String> = emptyList(),
    moduleType: MODULE_TYPE,
    onBack: () -> Unit,
    viewModel: TerminalViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val logs by viewModel.logs.collectAsStateWithLifecycle()
    val currentOnBack by rememberUpdatedState(onBack)
    LaunchedEffect(viewModel, taskType, targetId, targetIds, moduleType) {
        viewModel.executeTask(taskType, targetId, moduleType, targetIds)
    }
    LaunchedEffect(state.isFinished, state.isSuccess, taskType) {
        if (!viewModel.wasRestored && state.isFinished && state.isSuccess && taskType == ACTION) {
            currentOnBack()
        }
    }

    val context = LocalContext.current
    val snackBarHost = LocalSnackbarHost.current
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val logSaved = stringResource(R.string.log_saved)
    val doReboot = rememberRebootAction()

    // old code wrote into Downloads directly, scoped storage says no
    val saveLogLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(viewModel.getFullLog().toByteArray())
                }
            }.onSuccess {
                scope.launch { snackBarHost.showSnackbar(logSaved) }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(if (taskType == INSTALL) R.string.apm_install else R.string.apm_action))
                },
                navigationIcon = {
                    IconButton(onClick = currentOnBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    IconButton(onClick = { saveLogLauncher.launch("APatch_log.txt") }) {
                        Icon(Icons.Filled.Save, contentDescription = stringResource(R.string.save_log))
                    }
                }
            )
        },
        floatingActionButton = {
            if (state.isFinished && state.isSuccess && taskType == INSTALL) {
                val rebootLabel = stringResource(R.string.reboot)
                ExtendedFloatingActionButton(
                    onClick = { doReboot(RebootMode.NORMAL) },
                    icon = { Icon(Icons.Filled.Refresh, rebootLabel) },
                    text = { Text(text = rebootLabel) },
                )
            }
        },
        snackbarHost = { SnackbarHost(snackBarHost) }
    ) { innerPadding ->
        KeyEventBlocker {
            it.key == Key.VolumeDown || it.key == Key.VolumeUp
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState),
        ) {
            LaunchedEffect(logs) {
                scrollState.animateScrollTo(scrollState.maxValue)
            }
            Text(
                modifier = Modifier.padding(8.dp),
                text = logs,
                fontSize = MaterialTheme.typography.bodySmall.fontSize,
                fontFamily = FontFamily.Monospace,
                lineHeight = MaterialTheme.typography.bodySmall.lineHeight,
            )
        }
    }

    if (state.showMetaModuleWarning) {
        MetaModuleWarningDialog(onDismiss = viewModel::dismissMetaModuleWarning)
    }
}
