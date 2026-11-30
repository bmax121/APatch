package me.bmax.apatch.ui.screen

import android.app.Activity.RESULT_OK
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewModelScope
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.OnlineModuleScreenDestination
import com.ramcosta.composedestinations.generated.destinations.PatchesDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.topjohnwu.superuser.nio.ExtendedFile
import com.topjohnwu.superuser.nio.FileSystemManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import me.bmax.apatch.APApplication
import me.bmax.apatch.Natives
import me.bmax.apatch.R
import me.bmax.apatch.apApp
import me.bmax.apatch.ui.component.APBadge
import me.bmax.apatch.ui.component.APButton
import me.bmax.apatch.ui.component.APButtonVariant
import me.bmax.apatch.ui.component.APCard
import me.bmax.apatch.ui.component.APDialog
import me.bmax.apatch.ui.component.APDivider
import me.bmax.apatch.ui.component.APDropdownMenu
import me.bmax.apatch.ui.component.APDropdownMenuItem
import me.bmax.apatch.ui.component.APFloatingActionButton
import me.bmax.apatch.ui.component.APIcon
import me.bmax.apatch.ui.component.APPullToRefreshBox
import me.bmax.apatch.ui.component.APScaffold
import me.bmax.apatch.ui.component.APSnackbarDuration
import me.bmax.apatch.ui.component.APSnackbarHost
import me.bmax.apatch.ui.component.APSnackbarResult
import me.bmax.apatch.ui.component.APSwitch
import me.bmax.apatch.ui.component.APText
import me.bmax.apatch.ui.component.APTextField
import me.bmax.apatch.ui.component.ConfirmResult
import me.bmax.apatch.ui.component.KPModuleRemoveButton
import me.bmax.apatch.ui.component.LoadingDialogHandle
import me.bmax.apatch.ui.component.ModuleDownloadProgressDialog
import me.bmax.apatch.ui.component.ModuleUpdateButton
import me.bmax.apatch.ui.component.SearchAppBar
import me.bmax.apatch.ui.component.rememberConfirmDialog
import me.bmax.apatch.ui.component.rememberLoadingDialog
import me.bmax.apatch.ui.theme.APatchTheme
import me.bmax.apatch.ui.viewmodel.KPModel
import me.bmax.apatch.ui.viewmodel.KPModuleViewModel
import me.bmax.apatch.ui.viewmodel.PatchesViewModel
import me.bmax.apatch.util.DownloadCancelHandle
import me.bmax.apatch.util.ModuleRepo
import me.bmax.apatch.util.inputStream
import me.bmax.apatch.util.reboot
import me.bmax.apatch.util.rootShellForResult
import me.bmax.apatch.util.safeKpmModuleId
import me.bmax.apatch.util.ui.LocalSnackbarHost
import me.bmax.apatch.util.writeTo
import org.ini4j.Ini
import java.io.IOException
import java.io.StringReader

private const val TAG = "KernelPatchModule"
internal val kpmInstallMutex = Mutex()
private data class UninstallResult(
    val unloaded: Boolean,
    val removed: Boolean,
)
private lateinit var targetKPMToControl: KPModel.KPMInfo

@Destination<RootGraph>
@Composable
fun KPModuleScreen(navigator: DestinationsNavigator) {
    val colors = APatchTheme.colors
    val state by APApplication.apStateLiveData.observeAsState(APApplication.State.UNKNOWN_STATE)
    if (state == APApplication.State.UNKNOWN_STATE) {
        APScaffold {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                APText(
                    text = stringResource(id = R.string.kpm_kp_not_installed),
                    style = APatchTheme.typography.titleMedium,
                    color = colors.textSecondary,
                )
            }
        }
        return
    }

    val viewModel = viewModel<KPModuleViewModel>()
    val snackBarHost = LocalSnackbarHost.current
    val kpModuleListState = rememberLazyListState()

    LaunchedEffect(Unit) {
        if (viewModel.moduleList.isEmpty() || viewModel.isNeedRefresh) {
            viewModel.fetchModuleList()
        } else {
            viewModel.refreshOnlineUpdates()
        }
    }

    APScaffold(
        topBar = {
            SearchAppBar(
                searchText = viewModel.search,
                onSearchTextChange = { viewModel.search = it },
                searchBarPlaceHolderText = stringResource(R.string.search_modules)
            )
        },
        snackbarHost = { APSnackbarHost(snackBarHost) },
        floatingActionButton = {
            val scope = rememberCoroutineScope()
            val context = LocalContext.current

            val moduleOnline = stringResource(id = R.string.online_module)
            val moduleLoad = stringResource(id = R.string.kpm_load)
            val moduleInstall = stringResource(id = R.string.kpm_install)
            val moduleEmbed = stringResource(id = R.string.kpm_embed)
            val successToastText = stringResource(id = R.string.kpm_load_toast_succ)
            val installSuccessToastText = stringResource(id = R.string.kpm_install_toast_succ)
            val failToastText = stringResource(id = R.string.kpm_load_toast_failed)
            val loadingDialog = rememberLoadingDialog()

            val selectKpmLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) {
                if (it.resultCode != RESULT_OK) return@rememberLauncherForActivityResult
                val uri = it.data?.data ?: return@rememberLauncherForActivityResult

                scope.launch {
                    val rc = loadModule(loadingDialog, uri, "")
                    val toastText = if (rc == 0) successToastText else "$failToastText: $rc"
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, toastText, Toast.LENGTH_SHORT).show()
                    }
                    viewModel.markNeedRefresh()
                    viewModel.fetchModuleList()
                }
            }

            val selectInstallKpmLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) {
                if (it.resultCode != RESULT_OK) return@rememberLauncherForActivityResult
                val uri = it.data?.data ?: return@rememberLauncherForActivityResult
                scope.launch {
                    val rc = kpmInstallMutex.withLock { installKpm(uri) }
                    Toast.makeText(
                        context,
                        if (rc == 0) installSuccessToastText else "$failToastText: $rc",
                        Toast.LENGTH_SHORT
                    ).show()
                    viewModel.markNeedRefresh()
                }
            }

            var expanded by remember { mutableStateOf(false) }
            val density = LocalDensity.current
            var anchorHeight by remember { mutableStateOf(48.dp) }

            Box {
                APFloatingActionButton(
                    modifier = Modifier.onSizeChanged { anchorHeight = with(density) { it.height.toDp() } },
                    tonal = true,
                    onClick = { expanded = !expanded }
                ) {
                    APIcon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.kpm_add_kpm),
                        tint = colors.accent,
                        modifier = Modifier.size(24.dp),
                    )
                }

                APDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    anchorHeight = anchorHeight,
                    openAbove = true,
                ) {
                    APDropdownMenuItem(
                        text = moduleOnline,
                        icon = Icons.Rounded.CloudDownload,
                        onClick = {
                            expanded = false
                            navigator.navigate(OnlineModuleScreenDestination(kpmOnly = true))
                        }
                    )
                    APDropdownMenuItem(
                        text = moduleEmbed,
                        icon = Icons.Rounded.Memory,
                        onClick = {
                            expanded = false
                            navigator.navigate(PatchesDestination(PatchesViewModel.PatchMode.PATCH_AND_INSTALL))
                        }
                    )
                    APDropdownMenuItem(
                        text = moduleInstall,
                        icon = Icons.Rounded.SaveAlt,
                        onClick = {
                            expanded = false
                            val intent = Intent(Intent.ACTION_GET_CONTENT).apply { type = "*/*" }
                            selectInstallKpmLauncher.launch(intent)
                        }
                    )
                    APDropdownMenuItem(
                        text = moduleLoad,
                        icon = Icons.Rounded.FileOpen,
                        onClick = {
                            expanded = false
                            val intent = Intent(Intent.ACTION_GET_CONTENT).apply { type = "*/*" }
                            selectKpmLauncher.launch(intent)
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        KPModuleList(
            viewModel = viewModel,
            modules = viewModel.moduleList,
            modifier = Modifier.fillMaxSize(),
            contentPadding = innerPadding,
            state = kpModuleListState,
        )
    }
}

suspend fun loadModule(loadingDialog: LoadingDialogHandle, uri: Uri, args: String): Int {
    val rc = loadingDialog.withLoading {
        withContext(Dispatchers.IO) {
            run {
                val kpmDir: ExtendedFile = FileSystemManager.getLocal().getFile(apApp.cacheDir.path, "kpm")
                kpmDir.deleteRecursively()
                kpmDir.mkdirs()
                val rand = (1..4).map { ('a'..'z').random() }.joinToString("")
                val kpm = kpmDir.getChildFile("${rand}.kpm")
                Log.d(TAG, "save tmp kpm: ${kpm.path}")
                var rc = -1
                try {
                    uri.inputStream().buffered().writeTo(kpm)
                    rc = Natives.loadKernelPatchModule(kpm.path, args).toInt()
                } catch (e: IOException) {
                    Log.e(TAG, "Copy kpm error: $e")
                }
                Log.d(TAG, "load ${kpm.path} rc: $rc")
                rc
            }
        }
    }
    return rc
}

suspend fun installKpm(uri: Uri): Int = withContext(Dispatchers.IO) {
    val tempDir: ExtendedFile =
        FileSystemManager.getLocal().getFile(apApp.cacheDir.path, "kpm-install")
    tempDir.deleteRecursively()
    tempDir.mkdirs()
    val rand = (1..4).map { ('a'..'z').random() }.joinToString("")
    val temp = tempDir.getChildFile("$rand.kpm")
    try {
        Log.d(TAG, "save temporary KPM: ${temp.path}")
        uri.inputStream().buffered().writeTo(temp)
        val infoResult = rootShellForResult(
            "${APApplication.APATCH_FOLDER}bin/kptools -l -M '${temp.path}'"
        )
        if (!infoResult.isSuccess) return@withContext -2
        val section = Ini(StringReader(infoResult.out.joinToString("\n")))["kpm"] ?: return@withContext -3
        val name = section["name"]?.toString()?.trim().orEmpty()
        if (name.isEmpty()) return@withContext -4
        val id = safeKpmModuleId(name)
        val dir = "${APApplication.KPMS_DIR}$id"
        val destination = "$dir/$id.kpm"
        val result = rootShellForResult(
            "mkdir -p '$dir' && cp -f '${temp.path}' '$destination'"
        )
        if (!result.isSuccess) return@withContext -5

        Log.i(TAG, "install KPM $name to $destination; reboot required")
        0
    } catch (e: Exception) {
        Log.e(TAG, "install KPM failed", e)
        -1
    } finally {
        tempDir.deleteRecursively()
    }
}

@Composable
fun KPMControlDialog(showDialog: MutableState<Boolean>, onConfirm: (String) -> Unit) {
    val colors = APatchTheme.colors
    var controlParam by remember { mutableStateOf("") }
    var enable by remember { mutableStateOf(false) }

    APDialog(onDismissRequest = { showDialog.value = false }) {
        APText(
            text = stringResource(id = R.string.kpm_control_dialog_title),
            style = APatchTheme.typography.titleLarge,
            color = colors.textPrimary,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        APText(
            text = stringResource(id = R.string.kpm_control_dialog_content),
            style = APatchTheme.typography.bodyMedium,
            color = colors.textSecondary,
            modifier = Modifier.padding(bottom = 14.dp),
        )

        APTextField(
            value = controlParam,
            onValueChange = {
                controlParam = it
                enable = controlParam.isNotBlank()
            },
            label = stringResource(id = R.string.kpm_control_paramters),
        )

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
        ) {
            APButton(
                onClick = { showDialog.value = false },
                variant = APButtonVariant.Secondary,
            ) {
                APText(stringResource(id = android.R.string.cancel), style = APatchTheme.typography.labelLarge)
            }
            APButton(
                onClick = {
                    showDialog.value = false
                    onConfirm(controlParam)
                },
                enabled = enable,
                variant = APButtonVariant.Primary,
            ) {
                APText(stringResource(id = android.R.string.ok), style = APatchTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun KPModuleList(
    viewModel: KPModuleViewModel,
    modules: List<KPModel.KPMInfo>,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues,
    state: LazyListState,
) {
    val colors = APatchTheme.colors
    val moduleStr = stringResource(id = R.string.kpm)
    val moduleUninstallConfirm = stringResource(id = R.string.kpm_unload_confirm)
    val embeddedUnloadInvalid = stringResource(id = R.string.kpm_embedded_unload_invalid)
    val uninstall = stringResource(id = R.string.kpm_unload)
    val cancel = stringResource(id = android.R.string.cancel)
    val context = LocalContext.current
    val outMsgStringRes = stringResource(id = R.string.kpm_control_outMsg)
    val okStringRes = stringResource(id = R.string.kpm_control_ok)
    val failedStringRes = stringResource(id = R.string.kpm_control_failed)

    val confirmDialog = rememberConfirmDialog()
    val loadingDialog = rememberLoadingDialog()
    val snackBarHost = LocalSnackbarHost.current

    val updateTitle = stringResource(id = R.string.kpm_update_confirm_title)
    val updateConfirm = stringResource(id = R.string.kpm_update_confirm)
    val updateText = stringResource(id = R.string.kpm_update)
    val updateSuccess = stringResource(id = R.string.kpm_update_succ)
    val updateFailed = stringResource(id = R.string.online_install_failed)
    val downloadFailed = stringResource(id = R.string.online_download_failed)
    val downloadCancelled = stringResource(id = R.string.online_download_cancelled)
    val rebootText = stringResource(id = R.string.reboot)

    var updateTask by remember { mutableStateOf<Pair<String, Int>?>(null) }
    var updateHandle by remember { mutableStateOf<DownloadCancelHandle?>(null) }

    suspend fun onModuleControl(module: KPModel.KPMInfo, param: String) {
        lateinit var controlResult: Natives.KPMCtlRes
        loadingDialog.withLoading {
            withContext(Dispatchers.IO) {
                controlResult = Natives.kernelPatchModuleControl(module.name, param)
            }
        }

        if (controlResult.rc >= 0) {
            Toast.makeText(
                context,
                "$okStringRes\n${outMsgStringRes}: ${controlResult.outMsg}",
                Toast.LENGTH_SHORT
            ).show()
        } else {
            Toast.makeText(
                context,
                "$failedStringRes\n${outMsgStringRes}: ${controlResult.outMsg}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val showKPMControlDialog = remember { mutableStateOf(false) }
    if (showKPMControlDialog.value) {
        KPMControlDialog(showDialog = showKPMControlDialog, onConfirm = { param ->
            viewModel.viewModelScope.launch { onModuleControl(targetKPMToControl, param) }
        })
    }

    suspend fun onModuleUninstall(module: KPModel.KPMInfo) {
        val confirmResult = confirmDialog.awaitConfirm(
            moduleStr,
            content = if (module.loadSource == "embedded") {
                embeddedUnloadInvalid
            } else {
                moduleUninstallConfirm.format(module.name)
            },
            confirm = uninstall,
            dismiss = cancel
        )
        if (confirmResult != ConfirmResult.Confirmed) return

        val result = loadingDialog.withLoading {
            withContext(Dispatchers.IO) {
                val unloaded = module.loadSource.isBlank() || Natives.unloadKernelPatchModule(module.name) == 0L
                val removed = if (module.installed && module.loadSource != "embedded") {
                    val id = safeKpmModuleId(module.moduleId.ifBlank { module.name })
                    val dir = "${APApplication.KPMS_DIR}$id"
                    rootShellForResult("rm -rf '$dir' && test ! -e '$dir'").isSuccess
                } else true
                UninstallResult(unloaded, removed)
            }
        }

        if (result.removed) {
            viewModel.fetchModuleList()
        }
    }

    suspend fun onModuleUpdate(module: KPModel.KPMInfo) {
        val update = viewModel.updates[module.moduleId] ?: return
        val confirmResult = confirmDialog.awaitConfirm(
            updateTitle,
            content = updateConfirm.format(module.name, update.version),
            confirm = updateText,
            dismiss = cancel
        )
        if (confirmResult != ConfirmResult.Confirmed) return

        updateTask = module.name to 0
        val handle = DownloadCancelHandle()
        updateHandle = handle
        val file = try {
            ModuleRepo.downloadModuleFile(
                id = module.moduleId,
                kpm = true,
                fileName = "${module.moduleId}-${update.version}.kpm",
                authorUrl = update.authorUrl,
                cancel = handle,
            ) { percent -> updateTask = module.name to percent }
        } finally {
            updateTask = null
            updateHandle = null
        }
        if (handle.isCancelled) {
            Toast.makeText(context, downloadCancelled, Toast.LENGTH_SHORT).show()
            return
        }
        if (file == null) {
            Toast.makeText(context, downloadFailed, Toast.LENGTH_SHORT).show()
            return
        }

        val rc = kpmInstallMutex.withLock { installKpm(Uri.fromFile(file)) }
        file.delete()
        if (rc != 0) {
            Toast.makeText(context, updateFailed.format(rc), Toast.LENGTH_SHORT).show()
            return
        }

        viewModel.markNeedRefresh()
        viewModel.fetchModuleList()
        val result = snackBarHost.showSnackbar(
            message = updateSuccess.format(update.version),
            actionLabel = rebootText,
            duration = APSnackbarDuration.Long
        )
        if (result == APSnackbarResult.ActionPerformed) {
            withContext(Dispatchers.IO) { reboot() }
        }
    }

    APPullToRefreshBox(
        modifier = modifier,
        topPaddingDp = contentPadding.calculateTopPadding(),
        onRefresh = { viewModel.fetchModuleList() },
        isRefreshing = viewModel.isRefreshing
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = state,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                top = contentPadding.calculateTopPadding() + 4.dp,
                end = 16.dp,
                bottom = contentPadding.calculateBottomPadding() + 88.dp,
            ),
        ) {
            when {
                modules.isEmpty() -> {
                    item {
                        Box(
                            modifier = Modifier.fillParentMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            APText(
                                text = stringResource(R.string.kpm_apm_empty),
                                style = APatchTheme.typography.bodyLarge,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                else -> {
                    items(modules) { module ->
                        val scope = rememberCoroutineScope()
                        KPModuleItem(
                            module = module,
                            update = viewModel.updates[module.moduleId],
                            onUninstall = { scope.launch { onModuleUninstall(module) } },
                            onControl = {
                                targetKPMToControl = module
                                showKPMControlDialog.value = true
                            },
                            onUpdate = { scope.launch { onModuleUpdate(module) } },
                            onToggle = { enabled ->
                                scope.launch {
                                    withContext(Dispatchers.IO) {
                                        val id = safeKpmModuleId(module.moduleId.ifBlank { module.name })
                                        if (enabled) {
                                            rootShellForResult("rm -f '${APApplication.KPMS_DIR}$id/disable'")
                                        } else {
                                            rootShellForResult("touch '${APApplication.KPMS_DIR}$id/disable'")
                                        }
                                    }
                                    viewModel.updateModuleDisabled(module.moduleId, !enabled)
                                    viewModel.markNeedRefresh()
                                    viewModel.fetchModuleList()
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    updateTask?.let { (name, progress) ->
        ModuleDownloadProgressDialog(
            title = name,
            progress = progress,
            onCancel = { updateHandle?.cancel() },
        )
    }
}

@Composable
private fun KPModuleItem(
    module: KPModel.KPMInfo,
    update: KPModel.KpmUpdateInfo?,
    onUninstall: (KPModel.KPMInfo) -> Unit,
    onControl: (KPModel.KPMInfo) -> Unit,
    onUpdate: (KPModel.KPMInfo) -> Unit,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    alpha: Float = 1f,
) {
    val colors = APatchTheme.colors
    val moduleAuthor = stringResource(id = R.string.kpm_author)
    val moduleArgs = stringResource(id = R.string.kpm_args)

    APCard(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        borderColor = if (update != null) colors.accentBorder else colors.border,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .alpha(alpha)
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        APText(
                            text = module.name,
                            style = APatchTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )

                        if (module.loadSource == "embedded") {
                            APBadge(
                                text = stringResource(R.string.kpm_embedded),
                                containerColor = colors.accentSubtle,
                                contentColor = colors.accent,
                            )
                        } else if (module.installed) {
                            APBadge(
                                text = if (module.disabled) stringResource(R.string.kpm_disabled) else stringResource(R.string.kpm_installed),
                                containerColor = if (module.disabled) colors.warningSubtle else colors.successSubtle,
                                contentColor = if (module.disabled) colors.warning else colors.success,
                            )
                        }
                    }

                    APText(
                        text = "${module.version} · $moduleAuthor ${module.author}",
                        style = APatchTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )

                    if (update != null) {
                        APBadge(
                            text = stringResource(R.string.kpm_update_available, update.version),
                            containerColor = colors.accentSubtle,
                            contentColor = colors.accent,
                        )
                    }

                    if (module.args.isNotBlank()) {
                        APText(
                            text = "$moduleArgs: ${module.args}",
                            style = APatchTheme.typography.mono,
                            color = colors.textSecondary,
                        )
                    }
                }

                if (module.installed && module.loadSource != "embedded") {
                    APSwitch(
                        checked = !module.disabled,
                        onCheckedChange = onToggle,
                    )
                }
            }

            if (module.description.isNotBlank()) {
                APText(
                    modifier = Modifier
                        .alpha(alpha)
                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    text = module.description,
                    style = APatchTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }

            APDivider(modifier = Modifier.padding(horizontal = 16.dp))

            Row(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
            ) {
                if (update != null) {
                    ModuleUpdateButton(onClick = { onUpdate(module) })
                }

                APButton(
                    onClick = { onControl(module) },
                    variant = APButtonVariant.Tonal,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(10.dp),
                ) {
                    APIcon(
                        modifier = Modifier.size(19.dp),
                        painter = painterResource(id = R.drawable.settings),
                        contentDescription = stringResource(id = R.string.kpm_control),
                    )
                }

                KPModuleRemoveButton(
                    enabled = true,
                    onClick = { onUninstall(module) },
                )
            }
        }
    }
}
