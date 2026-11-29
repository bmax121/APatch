package me.bmax.apatch.ui.screen

import android.app.Activity.RESULT_OK
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.util.Patterns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.ExecuteAPMActionScreenDestination
import com.ramcosta.composedestinations.generated.destinations.InstallScreenDestination
import com.ramcosta.composedestinations.generated.destinations.OnlineModuleScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.topjohnwu.superuser.io.SuFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.bmax.apatch.APApplication
import me.bmax.apatch.R
import me.bmax.apatch.apApp
import me.bmax.apatch.ui.WebUIActivity
import me.bmax.apatch.ui.component.APBadge
import me.bmax.apatch.ui.component.APButton
import me.bmax.apatch.ui.component.APButtonVariant
import me.bmax.apatch.ui.component.APCard
import me.bmax.apatch.ui.component.APDivider
import me.bmax.apatch.ui.component.APFloatingActionButton
import me.bmax.apatch.ui.component.APIcon
import me.bmax.apatch.ui.component.APIconButton
import me.bmax.apatch.ui.component.APPullToRefreshBox
import me.bmax.apatch.ui.component.APScaffold
import me.bmax.apatch.ui.component.APSnackbarDuration
import me.bmax.apatch.ui.component.APSnackbarHost
import me.bmax.apatch.ui.component.APSnackbarHostState
import me.bmax.apatch.ui.component.APSnackbarResult
import me.bmax.apatch.ui.component.APSwitch
import me.bmax.apatch.ui.component.APText
import me.bmax.apatch.ui.component.ConfirmResult
import me.bmax.apatch.ui.component.ModuleRemoveButton
import me.bmax.apatch.ui.component.ModuleStateIndicator
import me.bmax.apatch.ui.component.ModuleUndoRemoveButton
import me.bmax.apatch.ui.component.ModuleUpdateButton
import me.bmax.apatch.ui.component.SearchAppBar
import me.bmax.apatch.ui.component.WarningCard
import me.bmax.apatch.ui.component.rememberConfirmDialog
import me.bmax.apatch.ui.component.rememberLoadingDialog
import me.bmax.apatch.ui.theme.APatchTheme
import me.bmax.apatch.ui.viewmodel.APModuleViewModel
import me.bmax.apatch.util.DownloadListener
import me.bmax.apatch.util.download
import me.bmax.apatch.util.hasMagisk
import me.bmax.apatch.util.isJailbreakMode
import me.bmax.apatch.util.reboot
import me.bmax.apatch.util.toggleModule
import me.bmax.apatch.util.ui.LocalSnackbarHost
import me.bmax.apatch.util.undoRemoveModule
import me.bmax.apatch.util.uninstallModule
import okhttp3.Request

@Destination<RootGraph>
@Composable
fun APModuleScreen(navigator: DestinationsNavigator) {
    val snackBarHost = LocalSnackbarHost.current
    val context = LocalContext.current
    val colors = APatchTheme.colors

    val state by APApplication.apStateLiveData.observeAsState(APApplication.State.UNKNOWN_STATE)
    if (state != APApplication.State.ANDROIDPATCH_INSTALLED && state != APApplication.State.ANDROIDPATCH_NEED_UPDATE) {
        APScaffold {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                APText(
                    text = stringResource(id = R.string.apm_not_installed),
                    style = APatchTheme.typography.titleMedium,
                    color = colors.textSecondary,
                )
            }
        }
        return
    }

    val viewModel = viewModel<APModuleViewModel>()

    LaunchedEffect(Unit) {
        if (viewModel.moduleList.isEmpty() || viewModel.isNeedRefresh) {
            viewModel.fetchModuleList()
        }
    }
    val webUILauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { viewModel.fetchModuleList() }

    val hasMagisk = hasMagisk()
    val hideInstallButton = hasMagisk

    val moduleListState = rememberLazyListState()

    APScaffold(
        topBar = {
            SearchAppBar(
                searchText = viewModel.search,
                onSearchTextChange = { viewModel.search = it },
                searchBarPlaceHolderText = stringResource(R.string.search_modules),
                dropdownContent = {
                    APIconButton(
                        onClick = {
                            navigator.navigate(OnlineModuleScreenDestination(kpmOnly = false))
                        },
                        size = 44.dp,
                        shape = RoundedCornerShape(15.dp),
                    ) {
                        APIcon(
                            imageVector = Icons.Rounded.CloudDownload,
                            contentDescription = stringResource(R.string.online_module),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            if (hideInstallButton) return@APScaffold
            val selectZipLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) {
                if (it.resultCode != RESULT_OK) {
                    return@rememberLauncherForActivityResult
                }
                val data = it.data ?: return@rememberLauncherForActivityResult
                val uri = data.data ?: return@rememberLauncherForActivityResult

                Log.i("ModuleScreen", "select zip result: $uri")

                navigator.navigate(InstallScreenDestination(uri, MODULE_TYPE.APM))
                viewModel.markNeedRefresh()
            }

            APFloatingActionButton(
                onClick = {
                    val intent = Intent(Intent.ACTION_GET_CONTENT)
                    intent.type = "application/zip"
                    selectZipLauncher.launch(intent)
                }
            ) {
                APIcon(
                    painter = painterResource(id = R.drawable.package_import),
                    contentDescription = stringResource(R.string.apm_install),
                    modifier = Modifier.size(22.dp),
                )
            }
        },
        snackbarHost = { APSnackbarHost(snackBarHost) }
    ) { innerPadding ->
        when {
            hasMagisk -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    APText(
                        text = stringResource(R.string.apm_magisk_conflict),
                        style = APatchTheme.typography.titleMedium,
                        color = colors.danger,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            else -> {
                ModuleList(
                    navigator = navigator,
                    viewModel = viewModel,
                    modules = viewModel.moduleList,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = innerPadding,
                    state = moduleListState,
                    onInstallModule = {
                        navigator.navigate(InstallScreenDestination(it, MODULE_TYPE.APM))
                    },
                    onClickModule = { id, name, hasWebUi ->
                        if (hasWebUi) {
                            webUILauncher.launch(
                                Intent(
                                    context, WebUIActivity::class.java
                                ).setData("apatch://webui/$id".toUri()).putExtra("id", id)
                                    .putExtra("name", name)
                            )
                        }
                    },
                    snackBarHost = snackBarHost,
                )
            }
        }
    }
}

private fun getMetaModuleWarningText(
    viewModel: APModuleViewModel,
    context: Context
): String? {
    val needsMountModule = viewModel.moduleList.any { module ->
        val moduleDir = "/data/adb/modules/${module.id}"
        val hasSystem = SuFile.open("$moduleDir/system").isDirectory
        val isSkipped = SuFile.open("$moduleDir/skip_mount").isFile
        hasSystem && !isSkipped
    }

    if (!needsMountModule) return null

    val metaDir = "/data/adb/metamodule"
    val metaProp = SuFile.open("$metaDir/module.prop").isFile
    val metaRemoved = SuFile.open("$metaDir/remove").isFile
    val metaDisabled = SuFile.open("$metaDir/disable").isFile

    return when {
        !metaProp -> context.getString(R.string.no_meta_module_installed)
        metaRemoved -> context.getString(R.string.meta_module_removed)
        metaDisabled -> context.getString(R.string.meta_module_disabled)
        else -> null
    }
}

@Composable
private fun MetaModuleWarningCard(text: String) {
    var show by rememberSaveable { mutableStateOf(true) }

    AnimatedVisibility(
        visible = show,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        WarningCard(
            message = text,
            onClose = { show = false }
        )
    }
}

@Composable
private fun ModuleList(
    navigator: DestinationsNavigator,
    viewModel: APModuleViewModel,
    modules: List<APModuleViewModel.ModuleInfo>,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues,
    state: LazyListState,
    onInstallModule: (Uri) -> Unit,
    onClickModule: (id: String, name: String, hasWebUi: Boolean) -> Unit,
    snackBarHost: APSnackbarHostState,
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
    val metaModuleUninstallConfirm = stringResource(R.string.metamodule_uninstall_confirm)
    val updateText = stringResource(R.string.apm_update)
    val changelogText = stringResource(R.string.apm_changelog)
    val downloadingText = stringResource(R.string.apm_downloading)
    val startDownloadingText = stringResource(R.string.apm_start_downloading)

    val context = LocalContext.current
    val loadingDialog = rememberLoadingDialog()
    val confirmDialog = rememberConfirmDialog()
    val colors = APatchTheme.colors

    suspend fun onModuleUpdate(
        module: APModuleViewModel.ModuleInfo,
        changelogUrl: String,
        downloadUrl: String,
        fileName: String
    ) {
        val changelog = loadingDialog.withLoading {
            withContext(Dispatchers.IO) {
                runCatching {
                    if (Patterns.WEB_URL.matcher(changelogUrl).matches()) {
                        apApp.okhttpClient.newCall(
                            Request.Builder().url(changelogUrl).build()
                        ).execute().use { it.body?.string().orEmpty() }
                    } else {
                        changelogUrl
                    }
                }.getOrDefault("")
            }
        }

        if (changelog.isNotEmpty()) {
            val confirmResult = confirmDialog.awaitConfirm(
                changelogText,
                content = changelog,
                markdown = true,
                confirm = updateText,
            )

            if (confirmResult != ConfirmResult.Confirmed) {
                return
            }
        }

        withContext(Dispatchers.Main) {
            Toast.makeText(
                context, startDownloadingText.format(module.name), Toast.LENGTH_SHORT
            ).show()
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

    suspend fun onModuleUninstall(module: APModuleViewModel.ModuleInfo) {
        val formatter = if (module.metamodule) metaModuleUninstallConfirm else moduleUninstallConfirm
        val confirmResult = confirmDialog.awaitConfirm(
            moduleStr,
            content = formatter.format(module.name),
            confirm = uninstall,
            dismiss = cancel
        )
        if (confirmResult != ConfirmResult.Confirmed) {
            return
        }

        val success = loadingDialog.withLoading {
            withContext(Dispatchers.IO) {
                uninstallModule(module.id)
            }
        }

        if (success) {
            viewModel.fetchModuleList()
        }
        val message = if (success) {
            successUninstall.format(module.name)
        } else {
            failedUninstall.format(module.name)
        }
        val actionLabel = if (success) reboot else null
        val result = snackBarHost.showSnackbar(
            message = message, actionLabel = actionLabel, duration = APSnackbarDuration.Long
        )
        if (result == APSnackbarResult.ActionPerformed) {
            reboot()
        }
    }

    suspend fun onUndoModuleUninstall(module: APModuleViewModel.ModuleInfo) {
        val success = loadingDialog.withLoading {
            withContext(Dispatchers.IO) {
                undoRemoveModule(module.id)
            }
        }

        if (success) {
            viewModel.fetchModuleList()
        }
        val message = if (success) {
            successUndoUninstall.format(module.name)
        } else {
            failedUndoUninstall.format(module.name)
        }
        val actionLabel = if (success) reboot else null
        val result = snackBarHost.showSnackbar(
            message = message, actionLabel = actionLabel, duration = APSnackbarDuration.Long
        )
        if (result == APSnackbarResult.ActionPerformed) {
            reboot()
        }
    }

    APPullToRefreshBox(
        modifier = modifier,
        topPaddingDp = contentPadding.calculateTopPadding(),
        onRefresh = { viewModel.fetchModuleList() },
        isRefreshing = viewModel.isRefreshing
    ) {
        val metaModuleWarningText by produceState<String?>(initialValue = null, viewModel.moduleList) {
            value = withContext(Dispatchers.IO) {
                getMetaModuleWarningText(viewModel, context)
            }
        }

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
            if (metaModuleWarningText != null) {
                item {
                    MetaModuleWarningCard(metaModuleWarningText!!)
                }
            }

            when {
                modules.isEmpty() -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillParentMaxWidth()
                                .height(360.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            APText(
                                text = stringResource(R.string.apm_empty),
                                style = APatchTheme.typography.bodyLarge,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                else -> {
                    items(modules) { module ->
                        var isChecked by rememberSaveable(module) { mutableStateOf(module.enabled) }
                        val scope = rememberCoroutineScope()
                        val updateInfo = module.updateInfo

                        ModuleItem(
                            navigator = navigator,
                            module = module,
                            isChecked = isChecked,
                            updateUrl = updateInfo?.zipUrl ?: "",
                            onUninstall = { scope.launch { onModuleUninstall(module) } },
                            onUndoUninstall = { scope.launch { onUndoModuleUninstall(module) } },
                            onCheckChanged = {
                                scope.launch {
                                    val success = loadingDialog.withLoading {
                                        withContext(Dispatchers.IO) {
                                            toggleModule(module.id, !isChecked)
                                        }
                                    }
                                    if (success) {
                                        isChecked = it
                                        viewModel.fetchModuleList()

                                        if (!withContext(Dispatchers.IO) { isJailbreakMode() }) {
                                            val result = snackBarHost.showSnackbar(
                                                message = rebootToApply,
                                                actionLabel = reboot,
                                                duration = APSnackbarDuration.Long
                                            )
                                            if (result == APSnackbarResult.ActionPerformed) {
                                                reboot()
                                            }
                                        }
                                    } else {
                                        val message = if (isChecked) failedDisable else failedEnable
                                        snackBarHost.showSnackbar(message.format(module.name))
                                    }
                                }
                            },
                            onUpdate = {
                                scope.launch {
                                    updateInfo?.let { info ->
                                        onModuleUpdate(
                                            module,
                                            info.changelog,
                                            info.zipUrl,
                                            "${module.name}-${info.version}.zip"
                                        )
                                    }
                                }
                            },
                            onClick = { onClickModule(it.id, it.name, it.hasWebUi) }
                        )
                    }
                }
            }
        }

        DownloadListener(context, onInstallModule)
    }
}

@Composable
private fun ModuleItem(
    navigator: DestinationsNavigator,
    module: APModuleViewModel.ModuleInfo,
    isChecked: Boolean,
    updateUrl: String,
    onUninstall: (APModuleViewModel.ModuleInfo) -> Unit,
    onUndoUninstall: (APModuleViewModel.ModuleInfo) -> Unit,
    onCheckChanged: (Boolean) -> Unit,
    onUpdate: (APModuleViewModel.ModuleInfo) -> Unit,
    onClick: (APModuleViewModel.ModuleInfo) -> Unit,
    modifier: Modifier = Modifier,
    alpha: Float = 1f,
) {
    val colors = APatchTheme.colors
    val decoration = if (!module.remove) TextDecoration.None else TextDecoration.LineThrough
    val moduleAuthor = stringResource(id = R.string.apm_author)
    val viewModel = viewModel<APModuleViewModel>()

    APCard(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        borderColor = when {
            module.remove -> colors.danger.copy(alpha = 0.35f)
            updateUrl.isNotEmpty() -> colors.accentBorder
            else -> colors.border
        },
        onClick = if (module.hasWebUi) {
            { onClick(module) }
        } else null,
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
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
                        verticalArrangement = Arrangement.spacedBy(4.dp),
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
                                textDecoration = decoration,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (module.metamodule) {
                                APBadge(
                                    text = "META",
                                    containerColor = colors.warningSubtle,
                                    contentColor = colors.warning,
                                )
                            }
                        }

                        APText(
                            text = "${module.version} · $moduleAuthor ${module.author}",
                            style = APatchTheme.typography.bodySmall,
                            textDecoration = decoration,
                            color = colors.textSecondary,
                        )
                    }

                    Spacer(Modifier.width(12.dp))

                    APSwitch(
                        enabled = !module.update,
                        checked = isChecked,
                        onCheckedChange = onCheckChanged,
                    )
                }

                if (module.description.isNotBlank()) {
                    APText(
                        modifier = Modifier
                            .alpha(alpha)
                            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                        text = module.description,
                        style = APatchTheme.typography.bodySmall,
                        textDecoration = decoration,
                        color = colors.textSecondary,
                    )
                }

                APDivider(modifier = Modifier.padding(horizontal = 16.dp))

                Row(
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (updateUrl.isNotEmpty()) {
                        ModuleUpdateButton(onClick = { onUpdate(module) })
                    }

                    if (module.hasWebUi) {
                        APButton(
                            onClick = { onClick(module) },
                            variant = APButtonVariant.Tonal,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(10.dp),
                        ) {
                            APIcon(
                                modifier = Modifier.size(19.dp),
                                painter = painterResource(id = R.drawable.webui),
                                contentDescription = stringResource(id = R.string.apm_webui_open)
                            )
                        }
                    }

                    if (module.hasActionScript) {
                        APButton(
                            onClick = {
                                navigator.navigate(ExecuteAPMActionScreenDestination(module.id))
                                viewModel.markNeedRefresh()
                            },
                            variant = APButtonVariant.Tonal,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(10.dp),
                        ) {
                            APIcon(
                                modifier = Modifier.size(19.dp),
                                painter = painterResource(id = R.drawable.play_circle),
                                contentDescription = stringResource(id = R.string.apm_action)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    if (!module.remove) {
                        ModuleRemoveButton(
                            enabled = true,
                            onClick = { onUninstall(module) }
                        )
                    } else {
                        ModuleUndoRemoveButton(
                            enabled = true,
                            onClick = { onUndoUninstall(module) }
                        )
                    }
                }
            }

            if (module.remove) {
                ModuleStateIndicator(R.drawable.trash, color = colors.danger)
            }
            if (module.update) {
                ModuleStateIndicator(R.drawable.device_mobile_down, color = colors.accent)
            }
        }
    }
}
