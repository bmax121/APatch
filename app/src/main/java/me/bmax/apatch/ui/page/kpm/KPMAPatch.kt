package me.bmax.apatch.ui.page.kpm

import android.app.Activity.RESULT_OK
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Update
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.bmax.apatch.APApplication
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.APButton
import me.bmax.apatch.ui.component.APButtonVariant
import me.bmax.apatch.ui.component.APDialog
import me.bmax.apatch.ui.component.APDivider
import me.bmax.apatch.ui.component.APDropdownMenu
import me.bmax.apatch.ui.component.APDropdownMenuItem
import me.bmax.apatch.ui.component.APFloatingActionButton
import me.bmax.apatch.ui.component.APIcon
import me.bmax.apatch.ui.component.APIconButton
import me.bmax.apatch.ui.component.APPullToRefreshBox
import me.bmax.apatch.ui.component.APScaffold
import me.bmax.apatch.ui.component.APSurface
import me.bmax.apatch.ui.component.APSwitch
import me.bmax.apatch.ui.component.APText
import me.bmax.apatch.ui.component.APTextField
import me.bmax.apatch.ui.component.ModuleReorder
import me.bmax.apatch.ui.component.ChipLabel
import me.bmax.apatch.ui.component.ScrollToTopOnChange
import me.bmax.apatch.ui.component.SearchAppBar
import me.bmax.apatch.ui.component.dialog.ConfirmResult
import me.bmax.apatch.ui.component.dialog.ModuleDownloadProgressHost
import me.bmax.apatch.ui.component.dialog.rememberConfirmDialog
import me.bmax.apatch.ui.component.dialog.rememberLoadingDialog
import me.bmax.apatch.ui.navigation.LocalNavigator
import me.bmax.apatch.ui.page.patch.PatchMode
import me.bmax.apatch.ui.theme.LocalEnableBlur
import me.bmax.apatch.ui.theme.apatch.APatchTheme
import me.bmax.apatch.util.DownloadCancelHandle
import me.bmax.apatch.util.ModuleRepo
import me.bmax.apatch.util.reboot

@Composable
fun KPModuleScreenAPatch(
    modifier: Modifier = Modifier,
    isCurrentPage: Boolean = true,
    viewModel: KPModuleViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val confirmDialog = rememberConfirmDialog()
    val loadingDialog = rememberLoadingDialog()

    val kpModuleListState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    var fabVisible by remember { mutableStateOf(true) }

    val latestFilteredModules = rememberUpdatedState(uiState.filteredModules)
    ScrollToTopOnChange(
        kpModuleListState,
        uiState.search,
        isBusy = { uiState.isRefreshing },
        observedList = { latestFilteredModules.value }
    )

    val navigator = LocalNavigator.current

    // Load lazily on first visit; the pager pre-composes all pages, so this
    // avoids scanning KPM modules at startup before the page is ever shown.
    LaunchedEffect(isCurrentPage) {
        if (isCurrentPage) viewModel.loadIfNeeded()
    }

    val latestIsCurrentPage by rememberUpdatedState(isCurrentPage)
    LifecycleResumeEffect(Unit) {
        if (latestIsCurrentPage) viewModel.loadIfNeeded()
        onPauseOrDispose { }
    }

    val moduleStr = stringResource(id = R.string.kpm)
    val moduleUninstallConfirm = stringResource(id = R.string.kpm_unload_confirm)
    val unloadText = stringResource(R.string.kpm_unload)
    val cancelText = stringResource(android.R.string.cancel)
    val successToastText = stringResource(id = R.string.kpm_load_toast_succ)
    val failToastText = stringResource(id = R.string.kpm_load_toast_failed)
    val installSuccessText = stringResource(R.string.kpm_install_toast_succ)
    val updateTitleText = stringResource(R.string.kpm_update_confirm_title)
    val updateConfirmText = stringResource(R.string.kpm_update_confirm)
    val updateText = stringResource(R.string.kpm_update)
    val updateSuccessText = stringResource(R.string.kpm_update_succ)
    val downloadFailedText = stringResource(R.string.online_download_failed)
    val downloadCancelledText = stringResource(R.string.online_download_cancelled)
    val installFailedText = stringResource(R.string.online_install_failed)
    val rebootText = stringResource(R.string.reboot)
    val controlMsgText = stringResource(R.string.kpm_control_outMsg)
    val controlOkText = stringResource(R.string.kpm_control_ok)
    val controlFailText = stringResource(R.string.kpm_control_failed)

    val updateTask = remember { mutableStateOf<Pair<String, Int>?>(null) }
    var updateHandle by remember { mutableStateOf<DownloadCancelHandle?>(null) }

    suspend fun onModuleInstall(uri: Uri) {
        val rc = viewModel.installModule(uri)
        val text = if (rc == 0) installSuccessText else "$failToastText: $rc"
        Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
    }

    suspend fun onModuleControl(module: KPModel.KPMInfo, param: String) {
        val result = loadingDialog.withLoading {
            viewModel.controlModule(module.name, param)
        }
        val text = if (result.rc >= 0) {
            "$controlOkText\n$controlMsgText: ${result.outMsg}"
        } else {
            "$controlFailText\n$controlMsgText: ${result.outMsg}"
        }
        Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
    }

    suspend fun onModuleUpdate(module: KPModel.KPMInfo) {
        val update = uiState.updates[module.moduleId] ?: return
        val confirmed = confirmDialog.awaitConfirm(
            title = updateTitleText,
            content = updateConfirmText.format(module.name, update.version),
            confirm = updateText,
            dismiss = cancelText
        )
        if (confirmed != ConfirmResult.Confirmed) return

        updateTask.value = module.name to 0
        val handle = DownloadCancelHandle()
        updateHandle = handle
        val file = try {
            ModuleRepo.downloadModuleFile(
                id = module.moduleId,
                kpm = true,
                fileName = "${module.moduleId}-${update.version}.kpm",
                authorUrl = update.authorUrl,
                cancel = handle
            ) { percent -> updateTask.value = module.name to percent }
        } finally {
            updateTask.value = null
            updateHandle = null
        }
        if (handle.isCancelled) {
            Toast.makeText(context, downloadCancelledText, Toast.LENGTH_SHORT).show()
            return
        }
        if (file == null) {
            Toast.makeText(context, downloadFailedText, Toast.LENGTH_SHORT).show()
            return
        }

        val rc = viewModel.installModule(Uri.fromFile(file))
        file.delete()
        if (rc != 0) {
            Toast.makeText(context, installFailedText.format(rc), Toast.LENGTH_SHORT).show()
            return
        }

        val rebootConfirmed = confirmDialog.awaitConfirm(
            title = rebootText,
            content = updateSuccessText.format(update.version),
            confirm = rebootText,
            dismiss = cancelText
        )
        if (rebootConfirmed == ConfirmResult.Confirmed) {
            withContext(Dispatchers.IO) { reboot() }
        }
    }

    val state by APApplication.apStateLiveData.observeAsState(APApplication.State.UNKNOWN_STATE)
    if (state == APApplication.State.UNKNOWN_STATE) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            APText(
                text = stringResource(id = R.string.kpm_kp_not_installed),
                style = APatchTheme.typography.bodyMedium
            )
        }
        return
    }

    LaunchedEffect(kpModuleListState) {
        var lastIndex = 0
        var lastOffset = 0
        snapshotFlow {
            kpModuleListState.firstVisibleItemIndex to
                kpModuleListState.firstVisibleItemScrollOffset
        }.collect { (index, offset) ->
            val scrollingDown = index > lastIndex || (index == lastIndex && offset > lastOffset)
            fabVisible = !scrollingDown
            lastIndex = index
            lastOffset = offset
        }
    }

    APScaffold(
        modifier = modifier,
        topBar = {
            SearchAppBar(
                searchText = uiState.search,
                onSearchTextChange = viewModel::updateSearch,
                dropdownContent = {
                    APIconButton(onClick = { navigator.navigateToOnline(kpmOnly = true) }) {
                        APIcon(Icons.Outlined.Cloud, stringResource(R.string.online_module))
                    }
                },
                searchBarPlaceHolderText = stringResource(R.string.search_modules),
            )
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = fabVisible,
                enter = scaleIn(
                    initialScale = 0.6f,
                    animationSpec = spring(dampingRatio = 0.75f, stiffness = 420f)
                ) + fadeIn(animationSpec = tween(120)),
                exit = scaleOut(
                    targetScale = 0.9f,
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                ) + fadeOut(
                    animationSpec = tween(durationMillis = 280, easing = LinearOutSlowInEasing)
                )
            ) {
                KPMFloatingActionButtonAPatch(
                    onLoadModule = { uri ->
                        scope.launch {
                            val rc = viewModel.loadModule(uri)
                            val toastText = if (rc == 0) successToastText else "$failToastText: $rc"
                            Toast.makeText(context, toastText, Toast.LENGTH_SHORT).show()
                        }
                    },
                    onInstallModule = { uri ->
                        scope.launch { onModuleInstall(uri) }
                    },
                    onNavigateToPatches = {
                        navigator.navigateToPatches(PatchMode.PATCH_AND_INSTALL)
                    }
                )
            }
        }
    ) { paddingValues ->
        val updates = uiState.updates
        APPullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = { viewModel.fetchModuleList() },
            modifier = Modifier.fillMaxSize(),
            topPaddingDp = paddingValues.calculateTopPadding(),
        ) {
            val reorder = remember(kpModuleListState) { ModuleReorder(kpModuleListState) }
            val ids = uiState.filteredModules.map(KPModel.KPMInfo::displayOrderId)
            LazyColumn(
                modifier = with(reorder) {
                    Modifier.fillMaxSize().dragModules(ids, viewModel::moveModule)
                },
                state = kpModuleListState,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(
                    top = paddingValues.calculateTopPadding() + 12.dp,
                    bottom = paddingValues.calculateBottomPadding() + 16.dp,
                    start = 16.dp,
                    end = 16.dp
                )
            ) {
                when {
                    uiState.filteredModules.isEmpty() && uiState.error != null -> {
                        item {
                            Box(
                                modifier = Modifier.fillParentMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                APText(
                                    stringResource(R.string.list_load_failed),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    uiState.filteredModules.isEmpty() && !uiState.hasLoaded -> {
                        item {
                            Box(
                                modifier = Modifier.fillParentMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!uiState.isRefreshing) {
                                    APText(
                                        stringResource(R.string.loading),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    uiState.filteredModules.isEmpty() -> {
                        item {
                            Box(
                                modifier = Modifier.fillParentMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!uiState.isRefreshing) {
                                    APText(
                                        stringResource(R.string.kpm_apm_empty),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        items(
                            reorder.arranged(uiState.filteredModules, KPModel.KPMInfo::displayOrderId),
                            key = KPModel.KPMInfo::displayOrderId,
                        ) { module ->
                            val id = module.displayOrderId
                            KPModuleItemAPatch(
                                modifier = if (reorder.isDragging(id)) reorder.itemModifier(id) else Modifier.animateItem(),
                                module = module,
                                update = updates[module.moduleId],
                                onUninstall = {
                                    scope.launch {
                                        val result = confirmDialog.awaitConfirm(
                                            title = moduleStr,
                                            content = moduleUninstallConfirm.format(module.name),
                                            confirm = unloadText,
                                            dismiss = cancelText
                                        )
                                        if (result == ConfirmResult.Confirmed) {
                                            viewModel.uninstallModule(module)
                                        }
                                    }
                                },
                                onControl = { viewModel.openControlDialog(module) },
                                onUpdate = { scope.launch { onModuleUpdate(module) } },
                                onToggle = { enabled ->
                                    scope.launch { viewModel.setModuleDisabled(module, enabled) }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
    if (uiState.showControlDialog && uiState.controlTarget != null) {
        val target = uiState.controlTarget!!
        KPMControlDialogAPatch(
            onDismiss = { viewModel.closeControlDialog() },
            onConfirm = { param ->
                scope.launch { onModuleControl(target, param) }
            }
        )
    }
    ModuleDownloadProgressHost(updateTask) { updateHandle?.cancel() }
}

@Composable
private fun KPMFloatingActionButtonAPatch(
    onLoadModule: (Uri) -> Unit,
    onInstallModule: (Uri) -> Unit,
    onNavigateToPatches: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val selectKpmLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        if (it.resultCode != RESULT_OK) return@rememberLauncherForActivityResult
        it.data?.data?.let { uri -> onLoadModule(uri) }
    }

    val selectInstallLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        if (it.resultCode != RESULT_OK) return@rememberLauncherForActivityResult
        it.data?.data?.let { uri -> onInstallModule(uri) }
    }

    val moduleLoad = stringResource(id = R.string.kpm_load)
    val moduleInstall = stringResource(id = R.string.kpm_install)
    val moduleEmbed = stringResource(id = R.string.kpm_embed)

    Column {
        APFloatingActionButton(
            onClick = { expanded = !expanded },
            tonal = true,
        ) {
            APIcon(
                imageVector = Icons.Filled.Add,
                contentDescription = stringResource(R.string.kpm_install),
            )
        }

        APDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, openAbove = true) {
            APDropdownMenuItem(
                text = moduleEmbed,
                onClick = {
                    expanded = false
                    onNavigateToPatches()
                },
            )
            APDropdownMenuItem(
                text = moduleInstall,
                onClick = {
                    expanded = false
                    selectInstallLauncher.launch(Intent(Intent.ACTION_GET_CONTENT).apply { type = "*/*" })
                },
            )
            APDropdownMenuItem(
                text = moduleLoad,
                onClick = {
                    expanded = false
                    selectKpmLauncher.launch(Intent(Intent.ACTION_GET_CONTENT).apply { type = "*/*" })
                },
            )
        }
    }
}

@Composable
private fun KPMControlDialogAPatch(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var controlParam by remember { mutableStateOf("") }
    var enable by remember { mutableStateOf(false) }

    APDialog(onDismissRequest = onDismiss) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                APText(
                    text = stringResource(R.string.kpm_control_dialog_title),
                    style = APatchTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))
                APText(
                    text = stringResource(R.string.kpm_control_dialog_content),
                    style = APatchTheme.typography.bodyMedium,
                    color = APatchTheme.colors.textSecondary
                )
                Spacer(Modifier.height(16.dp))
                APTextField(
                    value = controlParam,
                    onValueChange = {
                        controlParam = it
                        enable = controlParam.isNotBlank()
                    },
                    label = stringResource(R.string.kpm_control_paramters),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    APButton(
                        onClick = onDismiss
                    ) {
                        APText(stringResource(android.R.string.cancel))
                    }
                    Spacer(Modifier.width(8.dp))
                    APButton(
                        onClick = {
                            onDismiss()
                            onConfirm(controlParam)
                        },
                        enabled = enable
                    ) {
                        APText(stringResource(android.R.string.ok))
                    }
                }
            }
    }
}

@Composable
private fun KPModuleItemAPatch(
    modifier: Modifier,
    module: KPModel.KPMInfo,
    update: KPModel.KpmUpdateInfo?,
    onUninstall: (KPModel.KPMInfo) -> Unit,
    onControl: (KPModel.KPMInfo) -> Unit,
    onUpdate: (KPModel.KPMInfo) -> Unit,
    onToggle: (Boolean) -> Unit,
) {
    val moduleVersion = stringResource(id = R.string.kpm_version)
    val moduleAuthor = stringResource(id = R.string.kpm_author)
    val moduleArgs = stringResource(id = R.string.kpm_args)

    APSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = APatchTheme.colors.surface
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        APText(
                            text = module.name,
                            fontSize = APatchTheme.typography.titleMedium.fontSize,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = APatchTheme.typography.bodySmall.lineHeight,
                            modifier = Modifier.weight(1f, false)
                        )
                        when {
                            module.loadSource == "embedded" -> {
                                Spacer(Modifier.width(6.dp))
                                ChipLabel(stringResource(R.string.kpm_embed))
                            }

                            module.installed && module.disabled -> {
                                Spacer(Modifier.width(6.dp))
                                ChipLabel(stringResource(R.string.kpm_disabled))
                            }

                            module.installed -> {
                                Spacer(Modifier.width(6.dp))
                                ChipLabel(stringResource(R.string.kpm_installed))
                            }
                        }
                    }
                }
                if (module.installed && module.loadSource != "embedded") {
                    APSwitch(
                        checked = !module.disabled,
                        onCheckedChange = onToggle
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            APText(
                text = "$moduleVersion: ${module.version}",
                fontSize = APatchTheme.typography.bodySmall.fontSize,
                lineHeight = APatchTheme.typography.bodySmall.lineHeight,
                color = APatchTheme.colors.textSecondary
            )
            APText(
                text = "$moduleAuthor: ${module.author}",
                fontSize = APatchTheme.typography.bodySmall.fontSize,
                lineHeight = APatchTheme.typography.bodySmall.lineHeight,
                color = APatchTheme.colors.textSecondary
            )
            if (module.args.isNotBlank()) {
                APText(
                    text = "$moduleArgs: ${module.args}",
                    fontSize = APatchTheme.typography.bodySmall.fontSize,
                    lineHeight = APatchTheme.typography.bodySmall.lineHeight,
                    color = APatchTheme.colors.textSecondary
                )
            }
            if (update != null) {
                APText(
                    text = stringResource(R.string.kpm_update_available, update.version),
                    fontSize = APatchTheme.typography.labelSmall.fontSize,
                    color = APatchTheme.colors.accent
                )
            }

            Spacer(Modifier.height(12.dp))

            APText(
                text = module.description,
                fontSize = APatchTheme.typography.bodySmall.fontSize,
                lineHeight = APatchTheme.typography.bodySmall.lineHeight,
                overflow = TextOverflow.Ellipsis,
                maxLines = 4,
                color = APatchTheme.colors.textSecondary
            )

            Spacer(Modifier.height(16.dp))

            APDivider(thickness = Dp.Hairline)

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (update != null) {
                    ModuleActionButtonAPatch(
                        icon = Icons.Filled.Update,
                        text = stringResource(R.string.kpm_update),
                        onClick = { onUpdate(module) }
                    )
                    Spacer(Modifier.width(8.dp))
                }
                ModuleActionButtonAPatch(
                    icon = Icons.Filled.Settings,
                    text = stringResource(R.string.kpm_control),
                    onClick = { onControl(module) }
                )
                if (module.loadSource != "embedded") {
                    Spacer(Modifier.width(8.dp))
                    ModuleActionButtonAPatch(
                        icon = Icons.Filled.Delete,
                        text = stringResource(R.string.kpm_unload),
                        onClick = { onUninstall(module) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ModuleActionButtonAPatch(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit,
) {
    APButton(
        variant = APButtonVariant.Tonal,
        modifier = Modifier.defaultMinSize(minWidth = 52.dp, minHeight = 32.dp),
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
    ) {
        APIcon(
            modifier = Modifier.size(20.dp),
            imageVector = icon,
            contentDescription = null
        )
        Spacer(Modifier.width(4.dp))
        APText(
            text = text,
            fontSize = 13.sp,
            fontWeight = FontWeight(500)
        )
    }
}
