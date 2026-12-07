package me.bmax.apatch.ui.page.terminal

import android.os.Bundle
import androidx.annotation.MainThread
import androidx.core.net.toUri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.bmax.apatch.data.repository.ApModuleRepository
import me.bmax.apatch.data.repository.ApModuleRepositoryImpl
import me.bmax.apatch.data.repository.ModuleInstallResult
import me.bmax.apatch.ui.navigation.MODULE_TYPE
import me.bmax.apatch.ui.navigation.TERMINAL_TASK_TYPE
import me.bmax.apatch.util.LogBuffer

class TerminalViewModel @JvmOverloads constructor(
    private val savedStateHandle: SavedStateHandle,
    private val moduleRepo: ApModuleRepository = ApModuleRepositoryImpl,
) : ViewModel() {
    private val savedTask = savedStateHandle.get<TerminalUiState>(TASK_STATE_KEY)
    val wasRestored = savedTask != null

    private val _uiState = MutableStateFlow(savedTask?.copy(isRunning = false) ?: TerminalUiState())
    val uiState = _uiState.asStateFlow()

    private val restoredLog = savedStateHandle.get<Bundle>(LOG_STATE_KEY)?.getString(LOG_TEXT_KEY).orEmpty()
    private val _logs = MutableStateFlow(restoredLog)
    val logs = _logs.asStateFlow()

    private val logBuffer = LogBuffer(
        scope = viewModelScope,
        intervalMs = 16,
        maxLength = MAX_LOG_LENGTH,
    ) { _logs.value = it }

    private val fullLog = StringBuilder(restoredLog)
    private val logLock = Any()

    private val clearScreenSequence = "\u001B[H\u001B[J"

    private companion object {
        const val TASK_STATE_KEY = "terminal_task_state"
        const val LOG_STATE_KEY = "terminal_log_state"
        const val LOG_TEXT_KEY = "text"
        const val MAX_LOG_LENGTH = 100_000
    }

    init {
        savedStateHandle.setSavedStateProvider(LOG_STATE_KEY) {
            Bundle().apply { putString(LOG_TEXT_KEY, _logs.value) }
        }
    }

    @MainThread
    fun executeTask(
        taskType: TERMINAL_TASK_TYPE,
        targetId: String,
        moduleType: MODULE_TYPE,
        targetIds: List<String> = emptyList()
    ) {
        if (savedStateHandle.contains(TASK_STATE_KEY)) return
        publishTaskState(TerminalUiState(isRunning = true))

        viewModelScope.launch(Dispatchers.IO) {
            val result = try {
                when (taskType) {
                    TERMINAL_TASK_TYPE.INSTALL -> {
                        val uris = targetIds.ifEmpty { listOf(targetId) }
                        var succeeded = false
                        var needsMetaModule = false
                        uris.forEachIndexed { index, uriString ->
                            appendLog("[${index + 1}/${uris.size}] ${uriString.toUri().lastPathSegment.orEmpty()}")
                            val installResult = try {
                                moduleRepo.installModule(
                                    uri = uriString.toUri(),
                                    type = moduleType,
                                    onStdout = { appendLog(it) },
                                    onStderr = { appendLog(it) }
                                )
                            } catch (error: CancellationException) {
                                throw error
                            } catch (error: Exception) {
                                appendLog(error.localizedMessage ?: error.javaClass.simpleName)
                                ModuleInstallResult(success = false)
                            }
                            succeeded = succeeded || installResult.success
                            needsMetaModule = needsMetaModule || installResult.needsMetaModule
                            appendLog(if (installResult.success) "Install succeeded" else "Install failed")
                        }
                        ModuleInstallResult(succeeded, needsMetaModule)
                    }

                    TERMINAL_TASK_TYPE.ACTION -> ModuleInstallResult(
                        success = moduleRepo.runAction(
                            moduleId = targetId,
                            onStdout = { appendLog(it) },
                            onStderr = { appendLog(it) }
                        ),
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                appendLog(error.localizedMessage ?: error.javaClass.simpleName)
                ModuleInstallResult(success = false)
            }

            logBuffer.flush()
            withContext(Dispatchers.Main) {
                publishTaskState(
                    TerminalUiState(
                        isFinished = true,
                        isSuccess = result.success,
                        showMetaModuleWarning = result.needsMetaModule,
                    )
                )
            }
        }
    }

    private fun publishTaskState(state: TerminalUiState) {
        savedStateHandle[TASK_STATE_KEY] = state
        _uiState.value = state
    }

    fun dismissMetaModuleWarning() {
        publishTaskState(_uiState.value.copy(showMetaModuleWarning = false))
    }

    private fun appendLog(line: String) = synchronized(logLock) {
        if (line.startsWith(clearScreenSequence)) {
            val remainder = line.removePrefix(clearScreenSequence)
            if (remainder.isNotEmpty()) fullLog.append(remainder).append('\n')
            logBuffer.clearAndAppend(remainder)
        } else {
            fullLog.append(line).append('\n')
            logBuffer.append(line)
        }
    }

    fun getFullLog(): String = synchronized(logLock) { fullLog.toString() }
}
