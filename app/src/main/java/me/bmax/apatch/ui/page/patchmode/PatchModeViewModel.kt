package me.bmax.apatch.ui.page.patchmode

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import me.bmax.apatch.ui.page.patch.PatchMode
import me.bmax.apatch.ui.page.patch.PatchUiState
import me.bmax.apatch.ui.page.patch.utils.PatchEngine
import me.bmax.apatch.util.LogBuffer
import me.bmax.apatch.util.createRootShell
import me.bmax.apatch.util.isABDevice
import me.bmax.apatch.util.isJailbreakMode
import me.bmax.apatch.util.rootAvailable

class PatchModeViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(PatchModeUiState())
    val uiState = _uiState.asStateFlow()

    private val _otaLog = MutableStateFlow("")
    val otaLog: StateFlow<String> = _otaLog.asStateFlow()

    private val actionMutex = Mutex()
    private val errorBuilder = StringBuilder()
    private val logBuffer = LogBuffer(scope = viewModelScope, intervalMs = 0) { _otaLog.value = it }

    @Volatile
    private var patchEngineState = PatchUiState()
    private var otaJob: Job? = null
    @Volatile
    private var otaProcess: Process? = null
    @Volatile
    private var otaCancelled = false

    private val patchEngine by lazy {
        PatchEngine(
            shell = createRootShell(),
            onLog = { msg -> logBuffer.append(msg) },
            onError = { errMsg ->
                errorBuilder.append(errMsg)
                _uiState.update { state ->
                    state.copy(otaPatch = state.otaPatch.copy(error = errorBuilder.toString()))
                }
            },
            onStateUpdate = { updateBlock ->
                patchEngineState = patchEngineState.updateBlock()
            },
        )
    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val root = rootAvailable()
            val ab = isABDevice()
            val jailbreak = isJailbreakMode()
            _uiState.update {
                it.copy(
                    rootAvailable = root,
                    isAbDevice = ab,
                    jailbreakBlocked = jailbreak,
                    isProbing = false
                )
            }
        }
    }

    fun onOptionSelected(method: InstallMethod) {
        _uiState.update { it.copy(selectedOption = method) }
    }

    fun onFileSelected(uri: Uri) {
        _uiState.update { it.copy(selectedUri = uri) }
    }

    fun startOtaDirectPatch(url: String) {
        otaJob?.cancel()
        otaCancelled = false
        otaJob = viewModelScope.launch(Dispatchers.IO) {
            actionMutex.withLock {
                if (isJailbreakMode()) {
                    _uiState.update { it.copy(jailbreakBlocked = true) }
                    return@withLock
                }
                errorBuilder.clear()
                logBuffer.clear()
                patchEngineState = PatchUiState()
                _uiState.update {
                    it.copy(
                        otaPatch = OtaDirectPatchState(
                            visible = true,
                            isExtracting = true,
                            isPatching = false,
                            isDone = false,
                            progress = null,
                            statusText = "",
                            error = "",
                        )
                    )
                }
                try {
                    patchEngine.prepareEnv()
                    patchEngine.parseKpimg()
                    val ok = patchEngine.extractBootFromOta(
                        url = url,
                        partition = "boot",
                        proxy = null,
                        insecure = false,
                        onProgress = { progress, text ->
                            _uiState.update { state ->
                                state.copy(
                                    otaPatch = state.otaPatch.copy(
                                        progress = progress ?: state.otaPatch.progress,
                                        statusText = text,
                                    )
                                )
                            }
                        },
                        onProcessStarted = { proc -> otaProcess = proc },
                        isCancelled = { otaCancelled },
                    )
                    if (ok && !otaCancelled) {
                        _uiState.update { state ->
                            state.copy(
                                otaPatch = state.otaPatch.copy(
                                    isExtracting = false,
                                    isPatching = true,
                                    progress = null,
                                    statusText = "",
                                )
                            )
                        }
                        patchEngine.parseBootimg(patchEngine.srcBoot.path, "")
                        patchEngine.doPatch(patchEngineState, PatchMode.PATCH_ONLY, useKey = false)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (!otaCancelled) {
                        val msg = e.message ?: e.javaClass.simpleName
                        logBuffer.append("OTA patch error: $msg\n")
                        errorBuilder.append(msg)
                        _uiState.update { state ->
                            state.copy(
                                otaPatch = state.otaPatch.copy(error = errorBuilder.toString())
                            )
                        }
                    }
                } finally {
                    otaProcess = null
                    logBuffer.flush()
                    if (!otaCancelled) {
                        _uiState.update { state ->
                            state.copy(
                                otaPatch = state.otaPatch.copy(
                                    isExtracting = false,
                                    isPatching = false,
                                    isDone = true,
                                    progress = null,
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    fun cancelOtaDirectPatch() {
        otaCancelled = true
        otaProcess?.destroy()
        otaJob?.cancel()
        _uiState.update { it.copy(otaPatch = OtaDirectPatchState()) }
    }

    fun dismissOtaDirectPatch() {
        val current = _uiState.value.otaPatch
        if (current.isExtracting || current.isPatching) return
        _uiState.update { it.copy(otaPatch = OtaDirectPatchState()) }
    }

    override fun onCleared() {
        otaCancelled = true
        otaProcess?.destroy()
        super.onCleared()
    }
}
