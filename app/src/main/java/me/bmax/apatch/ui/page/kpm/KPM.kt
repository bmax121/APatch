package me.bmax.apatch.ui.page.kpm

import android.app.Activity.RESULT_OK
import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBarScrollBehavior
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.bmax.apatch.APApplication
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.KPModuleRemoveButton
import me.bmax.apatch.ui.component.ModuleDownloadProgressDialog
import me.bmax.apatch.ui.component.ModuleUpdateButton
import me.bmax.apatch.ui.component.ProvideMenuShape
import me.bmax.apatch.ui.component.SearchAppBar
import me.bmax.apatch.ui.component.dialog.ConfirmResult
import me.bmax.apatch.ui.component.dialog.rememberConfirmDialog
import me.bmax.apatch.ui.component.dialog.rememberLoadingDialog
import me.bmax.apatch.ui.component.pinnedScrollBehavior
import me.bmax.apatch.ui.navigation.LocalNavigator
import me.bmax.apatch.ui.navigation.MODULE_TYPE
import me.bmax.apatch.ui.page.patch.PatchMode
import me.bmax.apatch.util.DownloadCancelHandle
import me.bmax.apatch.util.ModuleRepo
import me.bmax.apatch.util.reboot
import me.bmax.apatch.util.ui.LocalSnackbarHost

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KPModuleScreen(
    modifier: Modifier = Modifier,
    isCurrentPage: Boolean = true,
    viewModel: KPModuleViewModel = viewModel()
) {
    val state by APApplication.apStateLiveData.observeAsState(APApplication.State.UNKNOWN_STATE)
    if (state == APApplication.State.UNKNOWN_STATE) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(id = R.string.kpm_kp_not_installed),
                style = MaterialTheme.typography.titleMedium
            )
        }
        return
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackBarHost = LocalSnackbarHost.current
    val scrollBehavior = pinnedScrollBehavior()
    val kpModuleListState = rememberLazyListState()
    val context = LocalContext.current
    val navigator = LocalNavigator.current

    LaunchedEffect(isCurrentPage) {
        if (isCurrentPage) viewModel.loadIfNeeded()
    }

    val loadingDialog = rememberLoadingDialog()
    val selectZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        if (it.resultCode != RESULT_OK) return@rememberLauncherForActivityResult
        val uri = it.data?.data ?: return@rememberLauncherForActivityResult
        navigator.navigateToInstall(uri, MODULE_TYPE.KPM)
    }

    val moduleLoad = stringResource(id = R.string.kpm_load)
    val moduleInstall = stringResource(id = R.string.kpm_install)
    val moduleEmbed = stringResource(id = R.string.kpm_embed)
    val successToastText = stringResource(id = R.string.kpm_load_toast_succ)
    val installSuccessToastText = stringResource(id = R.string.kpm_install_toast_succ)
    val failToastText = stringResource(id = R.string.kpm_load_toast_failed)

    val scope = rememberCoroutineScope()
    val selectKpmLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        if (it.resultCode != RESULT_OK) return@rememberLauncherForActivityResult
        val uri = it.data?.data ?: return@rememberLauncherForActivityResult
        scope.launch {
            val rc = loadingDialog.withLoading { viewModel.loadModule(uri) }
            val toastText = if (rc == 0) successToastText else "$failToastText: $rc"
            Toast.makeText(context, toastText, Toast.LENGTH_SHORT).show()
            viewModel.fetchModuleList()
        }
    }

    val selectInstallKpmLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        if (it.resultCode != RESULT_OK) return@rememberLauncherForActivityResult
        val uri = it.data?.data ?: return@rememberLauncherForActivityResult
        scope.launch {
            val rc = viewModel.installModule(uri)
            Toast.makeText(
                context,
                if (rc == 0) installSuccessToastText else "$failToastText: $rc",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            SearchAppBar(
                searchText = uiState.search,
                onSearchTextChange = viewModel::updateSearch,
                searchBarPlaceHolderText = stringResource(R.string.search_modules)
            )
        },
        snackbarHost = { SnackbarHost(snackBarHost) },
        floatingActionButton = {
            var expanded by remember { mutableStateOf(false) }
            Column {
                FloatingActionButton(
                    onClick = { expanded = !expanded },
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    containerColor = MaterialTheme.colorScheme.primary,
                ) {
                    Icon(painter = painterResource(id = R.drawable.package_import), contentDescription = null)
                }

                ProvideMenuShape(RoundedCornerShape(10.dp)) {
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                    ) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.online_module)) }, onClick = {
                            expanded = false
                            navigator.navigateToOnline(kpmOnly = true)
                        })
                        DropdownMenuItem(text = { Text(moduleEmbed) }, onClick = {
                            expanded = false
                            navigator.navigateToPatches(PatchMode.PATCH_AND_INSTALL)
                        })
                        DropdownMenuItem(text = { Text(moduleInstall) }, onClick = {
                            expanded = false
                            val intent = Intent(Intent.ACTION_GET_CONTENT).apply { type = "*/*" }
                            selectInstallKpmLauncher.launch(intent)
                        })
                        DropdownMenuItem(text = { Text(moduleLoad) }, onClick = {
                            expanded = false
                            val intent = Intent(Intent.ACTION_GET_CONTENT).apply { type = "*/*" }
                            selectKpmLauncher.launch(intent)
                        })
                    }
                }
            }
        }
    ) { innerPadding ->
        KPModuleList(
            viewModel = viewModel,
            modules = uiState.filteredModules,
            modifier = Modifier.padding(innerPadding).fillMaxSize(),
            state = kpModuleListState,
            scrollBehavior = scrollBehavior
        )
    }
}

@Composable
private fun KPMControlDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var controlParam by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(id = R.string.kpm_control_dialog_title)) },
        text = {
            Column {
                Text(
                    text = stringResource(id = R.string.kpm_control_dialog_content),
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = controlParam,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    onValueChange = { controlParam = it },
                    label = { Text(stringResource(id = R.string.kpm_control_paramters)) },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(controlParam) },
                enabled = controlParam.isNotBlank()
            ) {
                Text(stringResource(id = android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(id = android.R.string.cancel))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KPModuleList(
    viewModel: KPModuleViewModel,
    modules: List<KPModel.KPMInfo>,
    modifier: Modifier = Modifier,
    state: LazyListState,
    scrollBehavior: SearchBarScrollBehavior
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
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
    val scope = rememberCoroutineScope()

    if (uiState.showControlDialog && uiState.controlTarget != null) {
        val target = uiState.controlTarget!!
        KPMControlDialog(
            onDismiss = { viewModel.closeControlDialog() },
            onConfirm = { param ->
                viewModel.closeControlDialog()
                scope.launch {
                    val result = loadingDialog.withLoading { viewModel.controlModule(target.name, param) }
                    if (result != null) {
                        val prefix = if (result.rc >= 0) okStringRes else failedStringRes
                        Toast.makeText(context, "$prefix\n$outMsgStringRes: ${result.outMsg}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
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
        loadingDialog.withLoading { viewModel.uninstallModule(module) }
    }

    suspend fun onModuleUpdate(module: KPModel.KPMInfo) {
        val update = uiState.updates[module.moduleId] ?: return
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

        val rc = viewModel.installModule(Uri.fromFile(file))
        file.delete()
        if (rc != 0) {
            Toast.makeText(context, updateFailed.format(rc), Toast.LENGTH_SHORT).show()
            return
        }

        viewModel.fetchModuleList()
        val result = snackBarHost.showSnackbar(
            message = updateSuccess.format(update.version),
            actionLabel = rebootText,
            duration = SnackbarDuration.Long
        )
        if (result == SnackbarResult.ActionPerformed) {
            withContext(Dispatchers.IO) { reboot() }
        }
    }

    PullToRefreshBox(
        modifier = modifier,
        onRefresh = { viewModel.fetchModuleList() },
        isRefreshing = uiState.isRefreshing
    ) {
        val list = modules
        LazyColumn(
            modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
            state = state,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = remember {
                PaddingValues(start = 16.dp, top = 11.dp, end = 16.dp, bottom = 16.dp + 16.dp + 56.dp)
            },
        ) {
            if (list.isEmpty()) {
                item {
                    Box(Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                        if (!uiState.isRefreshing) {
                            Text(stringResource(R.string.kpm_apm_empty), textAlign = TextAlign.Center)
                        }
                    }
                }
            } else {
                items(list, key = { it.moduleId.ifBlank { it.name } }) { module ->
                    KPModuleItem(
                        module = module,
                        update = uiState.updates[module.moduleId],
                        onUninstall = { scope.launch { onModuleUninstall(module) } },
                        onControl = { viewModel.openControlDialog(module) },
                        onUpdate = { scope.launch { onModuleUpdate(module) } },
                        onToggle = { enabled ->
                            scope.launch {
                                loadingDialog.withLoading {
                                    withContext(Dispatchers.IO) {
                                        viewModel.setModuleDisabled(module, enabled)
                                    }
                                }
                                viewModel.fetchModuleList()
                            }
                        },
                    )
                    Spacer(Modifier.height(1.dp))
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
) {
    val moduleAuthor = stringResource(id = R.string.kpm_author)
    val moduleArgs = stringResource(id = R.string.kpm_args)

    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shape = RoundedCornerShape(20.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = module.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (module.loadSource == "embedded") {
                            Text(
                                stringResource(R.string.kpm_embedded),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else if (module.installed) {
                            Text(
                                if (module.disabled) stringResource(R.string.kpm_disabled) else stringResource(R.string.kpm_installed),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Text(
                            text = "${module.version}, $moduleAuthor ${module.author}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (update != null) {
                            Text(
                                text = stringResource(R.string.kpm_update_available, update.version),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "$moduleArgs: ${module.args}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (module.installed && module.loadSource != "embedded") {
                        Switch(checked = !module.disabled, onCheckedChange = onToggle)
                    }
                }

                Text(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    text = module.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )

                HorizontalDivider(
                    thickness = 1.5.dp,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.padding(top = 8.dp)
                )

                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(modifier = Modifier.weight(1f))
                    if (update != null) {
                        ModuleUpdateButton(onClick = { onUpdate(module) })
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                    FilledTonalButton(
                        onClick = { onControl(module) },
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Icon(
                            modifier = Modifier.size(20.dp),
                            painter = painterResource(id = R.drawable.settings),
                            contentDescription = stringResource(id = R.string.kpm_control)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    KPModuleRemoveButton(enabled = true, onClick = { onUninstall(module) })
                }
            }
        }
    }
}
