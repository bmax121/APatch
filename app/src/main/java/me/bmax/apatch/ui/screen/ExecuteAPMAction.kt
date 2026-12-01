package me.bmax.apatch.ui.screen

import android.os.Environment
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Save
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.APIcon
import me.bmax.apatch.ui.component.APIconButton
import me.bmax.apatch.ui.component.APScaffold
import me.bmax.apatch.ui.component.APSnackbarHost
import me.bmax.apatch.ui.component.APText
import me.bmax.apatch.ui.component.APTopBar
import me.bmax.apatch.ui.component.KeyEventBlocker
import me.bmax.apatch.ui.theme.APatchTheme
import me.bmax.apatch.util.runAPModuleAction
import me.bmax.apatch.util.ui.LocalSnackbarHost
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
@Destination<RootGraph>
fun ExecuteAPMActionScreen(navigator: DestinationsNavigator, moduleId: String) {
    val colors = APatchTheme.colors
    var text by rememberSaveable { mutableStateOf("") }
    val logContent = remember { StringBuilder() }
    val snackBarHost = LocalSnackbarHost.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    var actionResult: Boolean

    val clearScreenSequence = "\u001B[H\u001B[J"

    fun appendOutput(line: String) {
        logContent.append(line).append("\n")
        text = (text + line + "\n").takeLast(100_000)
    }

    fun appendLog(line: String) {
        if (line.startsWith(clearScreenSequence)) {
            text = ""
            line.removePrefix(clearScreenSequence)
                .takeIf { it.isNotEmpty() }
                ?.let(::appendOutput)
        } else {
            appendOutput(line)
        }
    }

    LaunchedEffect(Unit) {
        if (text.isNotEmpty()) {
            return@LaunchedEffect
        }
        withContext(Dispatchers.IO) {
            runAPModuleAction(
                moduleId,
                onStdout = { appendLog(it) },
                onStderr = { appendLog(it) }
            ).let {
                actionResult = it
            }
        }
        if (actionResult) {
            navigator.popBackStack()
        }
    }

    APScaffold(
        topBar = {
            APTopBar(
                title = stringResource(R.string.apm_action),
                onBack = dropUnlessResumed { navigator.popBackStack() },
                actions = {
                    APIconButton(
                        onClick = {
                            scope.launch {
                                val format = SimpleDateFormat("yyyy-MM-dd-HH-mm-ss", Locale.getDefault())
                                val date = format.format(Date())
                                val file = File(
                                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                                    "APatch_apm_action_log_${date}.log"
                                )
                                file.writeText(logContent.toString())
                                snackBarHost.showSnackbar("Log saved to ${file.absolutePath}")
                            }
                        }
                    ) {
                        APIcon(
                            imageVector = Icons.Rounded.Save,
                            contentDescription = "Save log",
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            )
        },
        snackbarHost = { APSnackbarHost(snackBarHost) }
    ) { innerPadding ->
        KeyEventBlocker {
            it.key == Key.VolumeDown || it.key == Key.VolumeUp
        }
        val consoleShape = RoundedCornerShape(18.dp)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = innerPadding.calculateTopPadding() + 8.dp,
                    bottom = innerPadding.calculateBottomPadding() + 20.dp,
                    start = 16.dp,
                    end = 16.dp,
                )
                .clip(consoleShape)
                .background(colors.consoleBg, consoleShape)
                .border(1.dp, colors.consoleBorder, consoleShape)
                .verticalScroll(scrollState)
                .padding(14.dp),
        ) {
            LaunchedEffect(text) {
                scrollState.animateScrollTo(scrollState.maxValue)
            }
            APText(
                text = text,
                style = APatchTheme.typography.mono,
                color = colors.consoleText,
            )
        }
    }
}
