package me.bmax.apatch.ui.page.apm

import android.app.Activity.RESULT_OK
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Patterns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBarScrollBehavior
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.bmax.apatch.APApplication
import me.bmax.apatch.R
import me.bmax.apatch.apApp
import me.bmax.apatch.ui.WebUIActivity
import me.bmax.apatch.ui.component.ModuleRemoveButton
import me.bmax.apatch.ui.component.ModuleStateIndicator
import me.bmax.apatch.ui.component.ModuleUndoRemoveButton
import me.bmax.apatch.ui.component.ModuleUpdateButton
import me.bmax.apatch.ui.component.ProvideMenuShape
import me.bmax.apatch.ui.component.SearchAppBar
import me.bmax.apatch.ui.component.WarningCard
import me.bmax.apatch.ui.component.dialog.ConfirmResult
import me.bmax.apatch.ui.component.dialog.rememberConfirmDialog
import me.bmax.apatch.ui.component.dialog.rememberLoadingDialog
import me.bmax.apatch.ui.component.pinnedScrollBehavior
import me.bmax.apatch.ui.navigation.LocalNavigator
import me.bmax.apatch.ui.navigation.MODULE_TYPE
import me.bmax.apatch.util.DownloadListener
import me.bmax.apatch.util.Shortcut
import me.bmax.apatch.util.download
import me.bmax.apatch.util.rebootJailbreakAware
import me.bmax.apatch.util.ui.LocalSnackbarHost
import okhttp3.Request

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun APModuleScreen(
    bottomPadding: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    isCurrentPage: Boolean = true,
    viewModel: APModuleViewModel = viewModel()
) {
    val snackBarHost = LocalSnackbarHost.current
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val state by APApplication.apStateLiveData.observeAsState(APApplication.State.UNKNOWN_STATE)
    if (state != APApplication.State.ANDROIDPATCH_INSTALLED &&
        state != APApplication.State.ANDROIDPATCH_NEED_UPDATE
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(id = R.string.apm_not_installed),
                style = MaterialTheme.typography.titleMedium
            )
        }
        return
    }

    LaunchedEffect(isCurrentPage) {
        if (isCurrentPage) viewModel.loadIfNeeded()
    }

    val webUILauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { viewModel.fetchModuleList() }
    val scrollBehavior = pinnedScrollBehavior()
    val hideInstallButton = uiState.hasMagisk
    val moduleListState = rememberLazyListState()

    // batch install: user can pick several zips at once
    val selectZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        if (it.resultCode == RESULT_OK) {
            val data = it.data
            val uris = buildList {
                data?.clipData?.let { clip ->
                    for (index in 0 until clip.itemCount) clip.getItemAt(index).uri?.let(::add)
                }
                if (isEmpty()) data?.data?.let(::add)
            }
            if (uris.isNotEmpty()) {
                navigator.navigateToInstall(uris, MODULE_TYPE.APM)
                viewModel.markNeedRefresh()
            }
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            SearchAppBar(
                searchText = uiState.search,
                onSearchTextChange = viewModel::onSearchChange,
                searchBarPlaceHolderText = stringResource(R.string.search_modules),
                dropdownContent = {
                    IconButton(onClick = { navigator.navigateToOnline(kpmOnly = false) }) {
                        Icon(
                            imageVector = Icons.Filled.CloudDownload,
                            contentDescription = stringResource(R.string.online_module)
                        )
                    }
                    SortDropdown(viewModel, uiState)
                }
            )
        },
        floatingActionButton = {
            if (hideInstallButton) return@Scaffold
            FloatingActionButton(
                contentColor = MaterialTheme.colorScheme.onPrimary,
                containerColor = MaterialTheme.colorScheme.primary,
                onClick = {
                    val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                        type = "application/zip"
                        putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                    }
                    selectZipLauncher.launch(intent)
                }
            ) {
                Icon(painter = painterResource(id = R.drawable.package_import), contentDescription = null)
            }
        },
        snackbarHost = { SnackbarHost(snackBarHost) }
    ) { innerPadding ->
        if (uiState.hasMagisk) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(R.string.apm_magisk_conflict), textAlign = TextAlign.Center)
            }
        } else {
            ModuleList(
                viewModel = viewModel,
                uiState = uiState,
                modifier = Modifier.padding(innerPadding).fillMaxSize(),
                state = moduleListState,
                onInstallModule = {
                    navigator.navigateToInstall(it, MODULE_TYPE.APM)
                    viewModel.markNeedRefresh()
                },
                onAction = {
                    navigator.navigateToExecuteAction(it)
                    viewModel.markNeedRefresh()
                },
                onClickModule = { id, name, hasWebUi ->
                    if (hasWebUi) {
                        webUILauncher.launch(
                            Intent(context, WebUIActivity::class.java)
                                .setData("apatch://webui/$id".toUri())
                                .putExtra("id", id)
                                .putExtra("name", name)
                        )
                    }
                },
                snackBarHost = snackBarHost,
                scrollBehavior = scrollBehavior
            )
        }
    }
}

@Composable
private fun SortDropdown(viewModel: APModuleViewModel, uiState: APMUiState) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(imageVector = Icons.Filled.Sort, contentDescription = stringResource(R.string.apm_sort))
            ProvideMenuShape(RoundedCornerShape(10.dp)) {
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    SortOption(
                        text = stringResource(R.string.apm_sort_enabled_first),
                        checked = uiState.sortEnabledFirst,
                        onClick = { viewModel.toggleSortEnabledFirst() }
                    )
                    SortOption(
                        text = stringResource(R.string.apm_sort_web_first),
                        checked = uiState.sortWebFirst,
                        onClick = { viewModel.toggleSortWebFirst() }
                    )
                    SortOption(
                        text = stringResource(R.string.apm_sort_action_first),
                        checked = uiState.sortActionFirst,
                        onClick = { viewModel.toggleSortActionFirst() }
                    )
                }
            }
        }
    }
}

@Composable
private fun SortOption(text: String, checked: Boolean, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(text) },
        leadingIcon = {
            androidx.compose.material3.Checkbox(checked = checked, onCheckedChange = null)
        },
        onClick = onClick
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModuleList(
    viewModel: APModuleViewModel,
    uiState: APMUiState,
    modifier: Modifier = Modifier,
    state: LazyListState,
    onInstallModule: (Uri) -> Unit,
    onAction: (String) -> Unit,
    onClickModule: (id: String, name: String, hasWebUi: Boolean) -> Unit,
    snackBarHost: SnackbarHostState,
    scrollBehavior: SearchBarScrollBehavior
) {
    val failedEnable = stringResource(R.string.apm_failed_to_enable)
    val failedDisable = stringResource(R.string.apm_failed_to_disable)
    val failedUninstall = stringResource(R.string.apm_uninstall_failed)
    val failedUndoUninstall = stringResource(R.string.apm_module_undo_uninstall_failed)
    val successUninstall = stringResource(R.string.apm_uninstall_success)
    val successUndoUninstall = stringResource(R.string.apm_module_undo_uninstall_success)
    val reboot = stringResource(id = R.string.reboot)
    val rebootToApply = stringResource(id = R.string.apm_reboot_to_apply)
    val moduleStr = stringResource(id = R.string.apm)
    val uninstall = stringResource(id = R.string.apm_remove)
    val cancel = stringResource(id = android.R.string.cancel)
    val moduleUninstallConfirm = stringResource(id = R.string.apm_uninstall_confirm)
    val metaModuleUninstallConfirm = stringResource(id = R.string.metamodule_uninstall_confirm)
    val updateText = stringResource(R.string.apm_update)
    val changelogText = stringResource(R.string.apm_changelog)
    val changelogFailed = stringResource(R.string.apm_changelog_failed)
    val downloadingText = stringResource(R.string.apm_downloading)
    val startDownloadingText = stringResource(R.string.apm_start_downloading)

    val context = LocalContext.current
    val loadingDialog = rememberLoadingDialog()
    val confirmDialog = rememberConfirmDialog()

    var isWarningManuallyClosed by rememberSaveable { mutableStateOf(false) }

    // shortcut dialog state
    var shortcutModule by remember { mutableStateOf<ModuleInfo?>(null) }
    var shortcutName by remember { mutableStateOf("") }
    var shortcutIconUri by remember { mutableStateOf<String?>(null) }
    var shortcutType by remember { mutableStateOf(ShortcutType.Action) }
    var shortcutPreview by remember { mutableStateOf<ImageBitmap?>(null) }

    val pickShortcutIconLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri -> shortcutIconUri = uri?.toString() }

    LaunchedEffect(shortcutIconUri) {
        val uriStr = shortcutIconUri
        shortcutPreview = if (uriStr.isNullOrBlank()) null else withContext(Dispatchers.IO) {
            Shortcut.loadShortcutBitmap(context, uriStr)?.asImageBitmap()
        }
    }

    fun openShortcutDialog(module: ModuleInfo) {
        shortcutModule = module
        shortcutName = module.name
        shortcutIconUri = null
        shortcutType = if (module.hasActionScript) ShortcutType.Action else ShortcutType.WebUI
        val defaultIcon = when (shortcutType) {
            ShortcutType.Action -> Shortcut.moduleIconUri(module.id, module.actionIconPath)
            ShortcutType.WebUI -> Shortcut.moduleIconUri(module.id, module.webUiIconPath)
        }
        shortcutIconUri = defaultIcon
    }

    fun hasShortcut(moduleId: String, type: ShortcutType): Boolean = when (type) {
        ShortcutType.Action -> Shortcut.hasModuleActionShortcut(context, moduleId)
        ShortcutType.WebUI -> Shortcut.hasModuleWebUiShortcut(context, moduleId)
    }

    suspend fun onModuleUpdate(
        module: ModuleInfo,
        changelogUrl: String,
        downloadUrl: String,
        fileName: String
    ) {
        val changelog = loadingDialog.withLoading {
            withContext(Dispatchers.IO) {
                runCatching {
                    if (Patterns.WEB_URL.matcher(changelogUrl).matches()) {
                        apApp.okhttpClient.newCall(Request.Builder().url(changelogUrl).build())
                            .execute().use { it.body.string() }
                    } else {
                        changelogUrl
                    }
                }.getOrDefault("")
            }
        }

        val confirmResult = confirmDialog.awaitConfirm(
            title = changelogText,
            content = changelog.ifEmpty { changelogFailed },
            markdown = true,
            confirm = updateText,
        )
        if (confirmResult != ConfirmResult.Confirmed) return

        withContext(Dispatchers.Main) {
            Toast.makeText(context, startDownloadingText.format(module.name), Toast.LENGTH_SHORT).show()
        }
        val downloading = downloadingText.format(module.name)
        withContext(Dispatchers.IO) {
            download(
                context,
                downloadUrl,
                fileName,
                downloading,
                onDownloaded = onInstallModule,
                onDownloading = {
                    launch(Dispatchers.Main) {
                        Toast.makeText(context, downloading, Toast.LENGTH_SHORT).show()
                    }
                })
        }
    }

    suspend fun onModuleUninstall(module: ModuleInfo) {
        val formatter = if (module.metamodule) metaModuleUninstallConfirm else moduleUninstallConfirm
        val confirmResult = confirmDialog.awaitConfirm(
            moduleStr,
            content = formatter.format(module.name),
            confirm = uninstall,
            dismiss = cancel
        )
        if (confirmResult != ConfirmResult.Confirmed) return

        val success = loadingDialog.withLoading {
            withContext(Dispatchers.IO) {
                Shortcut.deleteModuleActionShortcut(context, module.id)
                Shortcut.deleteModuleWebUiShortcut(context, module.id)
                viewModel.uninstallModule(module.id)
            }
        }
        if (success) viewModel.fetchModuleList()

        val message = if (success) successUninstall.format(module.name) else failedUninstall.format(module.name)
        val result = snackBarHost.showSnackbar(
            message = message,
            actionLabel = if (success) reboot else null,
            duration = SnackbarDuration.Long
        )
        if (result == SnackbarResult.ActionPerformed) rebootJailbreakAware()
    }

    suspend fun onModuleUndoUninstall(module: ModuleInfo) {
        val success = loadingDialog.withLoading {
            withContext(Dispatchers.IO) { viewModel.undoUninstallModule(module.id) }
        }
        if (success) viewModel.fetchModuleList()

        val message = if (success) successUndoUninstall.format(module.name) else failedUndoUninstall.format(module.name)
        val result = snackBarHost.showSnackbar(
            message = message,
            actionLabel = if (success) reboot else null,
            duration = SnackbarDuration.Long
        )
        if (result == SnackbarResult.ActionPerformed) rebootJailbreakAware()
    }

    PullToRefreshBox(
        modifier = modifier,
        onRefresh = { viewModel.fetchModuleList() },
        isRefreshing = uiState.isRefreshing
    ) {
        val modules = uiState.filteredModules
        LazyColumn(
            modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
            state = state,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(start = 16.dp, top = 11.dp, end = 16.dp, bottom = 16.dp + 16.dp + 56.dp),
        ) {
            val warning = uiState.metaModuleWarning
            if (warning != null && !isWarningManuallyClosed) {
                item(key = "meta_module_warning") {
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        WarningCard(message = warning, onClose = { isWarningManuallyClosed = true })
                    }
                }
            }

            if (uiState.search.isNotEmpty()) {
                item(key = "search_count") {
                    Text(
                        text = stringResource(R.string.apm_search_count, modules.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }

            when {
                modules.isEmpty() && uiState.error != null -> item {
                    Box(Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.list_load_failed), textAlign = TextAlign.Center)
                    }
                }

                modules.isEmpty() && !uiState.hasLoaded -> item {
                    Box(Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                        if (!uiState.isRefreshing) {
                            Text(stringResource(R.string.loading), textAlign = TextAlign.Center)
                        }
                    }
                }

                modules.isEmpty() -> item {
                    Box(Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                        if (!uiState.isRefreshing) {
                            Text(stringResource(R.string.apm_empty), textAlign = TextAlign.Center)
                        }
                    }
                }

                else -> items(modules, key = { it.id }) { module ->
                    val scope = rememberCoroutineScope()
                    val update = uiState.updateResults[module.id]
                    val updateUrl = update?.first.orEmpty()
                    val updateVersion = update?.second.orEmpty()
                    val updateChangelog = update?.third.orEmpty()

                    ModuleItem(
                        module = module,
                        isChecked = module.enabled,
                        updateUrl = updateUrl,
                        onUninstall = { scope.launch { onModuleUninstall(module) } },
                        onUndoUninstall = { scope.launch { onModuleUndoUninstall(module) } },
                        onCheckChanged = { enabled ->
                            scope.launch {
                                val success = loadingDialog.withLoading {
                                    withContext(Dispatchers.IO) { viewModel.toggleModule(module.id, enabled) }
                                }
                                if (success) {
                                    viewModel.fetchModuleList()
                                    val result = snackBarHost.showSnackbar(
                                        message = rebootToApply,
                                        actionLabel = reboot,
                                        duration = SnackbarDuration.Long
                                    )
                                    if (result == SnackbarResult.ActionPerformed) rebootJailbreakAware()
                                } else {
                                    val message = if (enabled) failedEnable else failedDisable
                                    snackBarHost.showSnackbar(message.format(module.name))
                                }
                            }
                        },
                        onUpdate = {
                            scope.launch {
                                onModuleUpdate(
                                    module,
                                    updateChangelog,
                                    updateUrl,
                                    "${module.name}-$updateVersion.zip"
                                )
                            }
                        },
                        onAction = { onAction(module.id) },
                        onClick = { onClickModule(module.id, module.name, module.hasWebUi) },
                        onLongClick = { openShortcutDialog(module) }
                    )
                    Spacer(Modifier.height(1.dp))
                }
            }
        }

        DownloadListener(context, onInstallModule)
    }

    // shortcut dialog, opened by long press on a module
    val sm = shortcutModule
    if (sm != null) {
        val canPickType = sm.hasActionScript && sm.hasWebUi
        AlertDialog(
            onDismissRequest = { shortcutModule = null },
            title = { Text(stringResource(R.string.apm_shortcut_title)) },
            text = {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            val preview = shortcutPreview
                            if (preview != null) {
                                Image(
                                    bitmap = preview,
                                    modifier = Modifier.fillMaxSize(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_launcher_foreground),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        OutlinedTextField(
                            value = shortcutName,
                            onValueChange = { shortcutName = it },
                            label = { Text(stringResource(R.string.apm_shortcut_name_label)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (canPickType) {
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(ShortcutType.Action, ShortcutType.WebUI).forEach { type ->
                                FilledTonalButton(
                                    onClick = {
                                        shortcutType = type
                                        shortcutIconUri = Shortcut.moduleIconUri(
                                            sm.id,
                                            if (type == ShortcutType.Action) sm.actionIconPath else sm.webUiIconPath
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = if (type == ShortcutType.Action) "Action" else "WebUI",
                                        fontWeight = if (shortcutType == type) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { pickShortcutIconLauncher.launch("image/*") }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Photo, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.apm_shortcut_icon_pick))
                    }

                    if (hasShortcut(sm.id, shortcutType)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                when (shortcutType) {
                                    ShortcutType.Action -> Shortcut.deleteModuleActionShortcut(context, sm.id)
                                    ShortcutType.WebUI -> Shortcut.deleteModuleWebUiShortcut(context, sm.id)
                                }
                                shortcutModule = null
                            }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.apm_shortcut_delete), color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = shortcutName.isNotBlank(),
                    onClick = {
                        when (shortcutType) {
                            ShortcutType.Action -> Shortcut.createModuleActionShortcut(
                                context = context,
                                moduleId = sm.id,
                                name = shortcutName,
                                iconUri = shortcutIconUri
                            )
                            ShortcutType.WebUI -> Shortcut.createModuleWebUiShortcut(
                                context = context,
                                moduleId = sm.id,
                                name = shortcutName,
                                iconUri = shortcutIconUri
                            )
                        }
                        shortcutModule = null
                    }
                ) {
                    Text(stringResource(R.string.apm_shortcut_title))
                }
            },
            dismissButton = {
                TextButton(onClick = { shortcutModule = null }) {
                    Text(cancel)
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ModuleItem(
    module: ModuleInfo,
    isChecked: Boolean,
    updateUrl: String,
    onUninstall: () -> Unit,
    onUndoUninstall: () -> Unit,
    onCheckChanged: (Boolean) -> Unit,
    onUpdate: () -> Unit,
    onAction: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val decoration = if (!module.remove) TextDecoration.None else TextDecoration.LineThrough
    val moduleAuthor = stringResource(id = R.string.apm_author)
    val hasCardActions = module.hasActionScript || module.hasWebUi
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shape = RoundedCornerShape(20.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = if (hasCardActions) onLongClick else null
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        SubcomposeLayout { constraints ->
                            val spacingPx = 6.dp.roundToPx()
                            var nameTextLayout: TextLayoutResult? = null
                            val metaPlaceable = if (module.metamodule) {
                                subcompose("meta") {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = MaterialTheme.colorScheme.tertiary
                                    ) {
                                        Text(
                                            text = "META",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                            color = MaterialTheme.colorScheme.onTertiary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }.first().measure(Constraints(0, constraints.maxWidth, 0, constraints.maxHeight))
                            } else null

                            val reserved = (metaPlaceable?.width ?: 0) + if (metaPlaceable != null) spacingPx else 0
                            val nameMax = (constraints.maxWidth - reserved).coerceAtLeast(0)
                            val namePlaceable = subcompose("name") {
                                Text(
                                    text = module.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 2,
                                    textDecoration = decoration,
                                    overflow = TextOverflow.Ellipsis,
                                    onTextLayout = { nameTextLayout = it }
                                )
                            }.first().measure(Constraints(constraints.minWidth, nameMax, constraints.minHeight, constraints.maxHeight))

                            val width = (namePlaceable.width + reserved).coerceIn(constraints.minWidth, constraints.maxWidth)
                            val height = maxOf(namePlaceable.height, metaPlaceable?.height ?: 0)
                            layout(width, height) {
                                namePlaceable.placeRelative(0, 0)
                                val endX = nameTextLayout?.let { layoutRes ->
                                    val last = (layoutRes.lineCount - 1).coerceAtLeast(0)
                                    layoutRes.getLineRight(last).toInt()
                                } ?: namePlaceable.width
                                metaPlaceable?.placeRelative(endX + spacingPx, (height - metaPlaceable.height) / 2)
                            }
                        }

                        Text(
                            text = "${module.version}, $moduleAuthor ${module.author}",
                            style = MaterialTheme.typography.bodySmall,
                            textDecoration = decoration,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Switch(
                        enabled = !module.update && !module.remove,
                        checked = isChecked,
                        onCheckedChange = onCheckChanged
                    )
                }

                Text(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    text = module.description,
                    style = MaterialTheme.typography.bodySmall,
                    textDecoration = decoration,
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
                    if (updateUrl.isNotEmpty()) {
                        ModuleUpdateButton(onClick = onUpdate)
                        Spacer(modifier = Modifier.width(12.dp))
                    }

                    if (module.hasWebUi) {
                        FilledTonalButton(
                            onClick = onClick,
                            enabled = !module.remove && module.enabled,
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Icon(
                                modifier = Modifier.size(20.dp),
                                painter = painterResource(id = R.drawable.webui),
                                contentDescription = stringResource(id = R.string.apm_webui_open)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                    }

                    if (module.hasActionScript) {
                        FilledTonalButton(
                            onClick = onAction,
                            enabled = !module.remove && module.enabled,
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Icon(
                                modifier = Modifier.size(20.dp),
                                painter = painterResource(id = R.drawable.play_circle),
                                contentDescription = stringResource(id = R.string.apm_action)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    if (!module.remove) {
                        ModuleRemoveButton(enabled = true, onClick = onUninstall)
                    } else {
                        ModuleUndoRemoveButton(enabled = true, onClick = onUndoUninstall)
                    }
                }
            }

            if (module.remove) ModuleStateIndicator(R.drawable.trash)
            if (module.update) ModuleStateIndicator(R.drawable.device_mobile_down)
        }
    }
}
