package me.bmax.apatch.ui.screen

import android.net.Uri
import android.widget.Toast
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
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.InstallScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import me.bmax.apatch.APApplication
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.APBadge
import me.bmax.apatch.ui.component.APButton
import me.bmax.apatch.ui.component.APButtonVariant
import me.bmax.apatch.ui.component.APCard
import me.bmax.apatch.ui.component.APCircularProgress
import me.bmax.apatch.ui.component.APDivider
import me.bmax.apatch.ui.component.APFilterChip
import me.bmax.apatch.ui.component.APIcon
import me.bmax.apatch.ui.component.APPullToRefreshBox
import me.bmax.apatch.ui.component.APScaffold
import me.bmax.apatch.ui.component.APSnackbarDuration
import me.bmax.apatch.ui.component.APSnackbarHost
import me.bmax.apatch.ui.component.APSnackbarResult
import me.bmax.apatch.ui.component.APText
import me.bmax.apatch.ui.component.ConfirmResult
import me.bmax.apatch.ui.component.ModuleDownloadProgressDialog
import me.bmax.apatch.ui.component.SearchAppBar
import me.bmax.apatch.ui.component.rememberConfirmDialog
import me.bmax.apatch.ui.theme.APatchTheme
import me.bmax.apatch.ui.viewmodel.OnlineCategory
import me.bmax.apatch.ui.viewmodel.OnlineModule
import me.bmax.apatch.ui.viewmodel.OnlineModuleViewModel
import me.bmax.apatch.util.DownloadCancelHandle
import me.bmax.apatch.util.ModuleRepo
import me.bmax.apatch.util.reboot
import me.bmax.apatch.util.ui.LocalSnackbarHost

private data class DownloadTask(val title: String, val progress: Int)

private val StarColor = Color(0xFFFFB300)

@Destination<RootGraph>
@Composable
fun OnlineModuleScreen(navigator: DestinationsNavigator, kpmOnly: Boolean) {
    val viewModel = viewModel<OnlineModuleViewModel>()
    val snackBarHost = LocalSnackbarHost.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val confirmDialog = rememberConfirmDialog()

    val installText = stringResource(R.string.online_install)
    val updateText = stringResource(R.string.online_update)
    val cancelText = stringResource(android.R.string.cancel)
    val rebootText = stringResource(R.string.reboot)
    val downloadFailedText = stringResource(R.string.online_download_failed)
    val downloadCancelledText = stringResource(R.string.online_download_cancelled)
    val installFailedText = stringResource(R.string.online_install_failed)
    val updateSuccessText = stringResource(R.string.kpm_update_succ)
    val updateConfirmText = stringResource(R.string.online_update_confirm)
    val installConfirmText = stringResource(R.string.online_install_confirm)
    val kpmUnavailableText = stringResource(R.string.kpm_kp_not_installed)

    val state by APApplication.apStateLiveData.observeAsState(APApplication.State.UNKNOWN_STATE)
    val kpatchReady = state != APApplication.State.UNKNOWN_STATE

    LaunchedEffect(Unit) { viewModel.onEnter(kpmOnly) }

    var downloadTask by remember { mutableStateOf<DownloadTask?>(null) }
    var downloadHandle by remember { mutableStateOf<DownloadCancelHandle?>(null) }

    suspend fun install(module: OnlineModule) {
        if (!module.canInstall) return
        val confirmResult = confirmDialog.awaitConfirm(
            title = if (module.installed) updateText else installText,
            content = if (module.installed) {
                updateConfirmText.format(module.title, module.installedVersion, module.version)
            } else {
                installConfirmText.format(
                    listOf(module.title, module.version).filter { it.isNotBlank() }.joinToString(" ")
                )
            },
            confirm = if (module.installed) updateText else installText,
            dismiss = cancelText,
        )
        if (confirmResult != ConfirmResult.Confirmed) return

        val fileName = "${module.id}-${module.version}.${if (module.kpm) "kpm" else "zip"}"
        val handle = DownloadCancelHandle()
        downloadHandle = handle
        downloadTask = DownloadTask(module.title, 0)
        val file = try {
            ModuleRepo.downloadModuleFile(
                id = module.id,
                kpm = module.kpm,
                fileName = fileName,
                authorUrl = module.downloadUrl,
                cancel = handle,
            ) { percent -> downloadTask = DownloadTask(module.title, percent) }
        } finally {
            downloadTask = null
            downloadHandle = null
        }
        if (handle.isCancelled) {
            Toast.makeText(context, downloadCancelledText, Toast.LENGTH_SHORT).show()
            return
        }
        if (file == null) {
            Toast.makeText(context, downloadFailedText, Toast.LENGTH_SHORT).show()
            return
        }

        if (module.kpm) {
            val rc = kpmInstallMutex.withLock { installKpm(Uri.fromFile(file)) }
            file.delete()
            if (rc == 0) {
                viewModel.refresh()
                val result = snackBarHost.showSnackbar(
                    message = updateSuccessText.format(module.version),
                    actionLabel = rebootText,
                    duration = APSnackbarDuration.Long,
                )
                if (result == APSnackbarResult.ActionPerformed) {
                    withContext(Dispatchers.IO) { reboot() }
                }
            } else {
                Toast.makeText(context, installFailedText.format(rc), Toast.LENGTH_SHORT).show()
            }
        } else {
            navigator.navigate(InstallScreenDestination(Uri.fromFile(file), MODULE_TYPE.APM))
            viewModel.refresh()
        }
    }

    APScaffold(
        topBar = {
            Column {
                SearchAppBar(
                    searchText = viewModel.search,
                    onSearchTextChange = { viewModel.onSearchChange(it) },
                    onBackClick = { navigator.popBackStack() },
                    searchBarPlaceHolderText = stringResource(R.string.search_modules)
                )
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OnlineCategory.entries.forEach { category ->
                        APFilterChip(
                            selected = viewModel.category == category,
                            onClick = { viewModel.onCategoryChange(category) },
                            label = stringResource(category.labelRes),
                        )
                    }
                }
            }
        },
        snackbarHost = { APSnackbarHost(snackBarHost) }
    ) { innerPadding ->
        APPullToRefreshBox(
            modifier = Modifier.fillMaxSize(),
            topPaddingDp = innerPadding.calculateTopPadding(),
            onRefresh = { viewModel.refresh() },
            isRefreshing = viewModel.isRefreshing,
        ) {
            OnlineModuleList(
                modules = viewModel.modules,
                hasMore = viewModel.hasMore,
                isLoadingMore = viewModel.isLoadingMore,
                errorMessage = viewModel.errorMessage,
                kpatchReady = kpatchReady,
                kpmUnavailableText = kpmUnavailableText,
                installLabel = installText,
                updateLabel = updateText,
                contentPadding = innerPadding,
                listState = listState,
                onInstall = { module -> scope.launch { install(module) } },
                onLoadMore = { viewModel.loadMore() },
            )
        }
    }

    downloadTask?.let { task ->
        ModuleDownloadProgressDialog(
            title = task.title,
            progress = task.progress,
            onCancel = { downloadHandle?.cancel() },
        )
    }
}

private val OnlineCategory.labelRes: Int
    get() = when (this) {
        OnlineCategory.ALL -> R.string.online_filter_all
        OnlineCategory.SYSTEM -> R.string.online_filter_system
        OnlineCategory.KPM -> R.string.online_filter_kpm
    }

@Composable
private fun OnlineModuleList(
    modules: List<OnlineModule>,
    hasMore: Boolean,
    isLoadingMore: Boolean,
    errorMessage: String,
    kpatchReady: Boolean,
    kpmUnavailableText: String,
    installLabel: String,
    updateLabel: String,
    contentPadding: PaddingValues,
    listState: LazyListState,
    onInstall: (OnlineModule) -> Unit,
    onLoadMore: () -> Unit,
) {
    val colors = APatchTheme.colors
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(
            start = 16.dp,
            top = contentPadding.calculateTopPadding() + 4.dp,
            end = 16.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        ),
    ) {
        when {
            modules.isEmpty() -> item {
                Box(
                    modifier = Modifier
                        .fillParentMaxWidth()
                        .height(360.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (errorMessage.isNotBlank()) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            APText(
                                text = stringResource(R.string.online_load_failed),
                                style = APatchTheme.typography.titleMedium,
                                color = colors.danger,
                                textAlign = TextAlign.Center,
                            )
                            APText(
                                text = errorMessage,
                                style = APatchTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else {
                        APText(
                            text = stringResource(R.string.online_empty),
                            style = APatchTheme.typography.bodyLarge,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            else -> items(modules, key = { "${it.kpm}:${it.id}" }) { module ->
                OnlineModuleItem(
                    module = module,
                    installLabel = installLabel,
                    updateLabel = updateLabel,
                    enabled = !module.kpm || kpatchReady,
                    disabledHint = kpmUnavailableText,
                    onInstall = { onInstall(module) },
                )
            }
        }

        if (hasMore) {
            item {
                LaunchedEffect(modules.size, hasMore) { onLoadMore() }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isLoadingMore) {
                        APCircularProgress(size = 26.dp, strokeWidth = 2.6.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineModuleItem(
    module: OnlineModule,
    installLabel: String,
    updateLabel: String,
    enabled: Boolean,
    disabledHint: String,
    onInstall: () -> Unit,
) {
    val colors = APatchTheme.colors
    APCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        borderColor = if (module.updateAvailable) colors.accentBorder else colors.border,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    APText(
                        text = module.title,
                        style = APatchTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (module.kpm) {
                        APBadge(
                            text = stringResource(R.string.online_filter_kpm),
                            containerColor = colors.warningSubtle,
                            contentColor = colors.warning,
                        )
                    }
                }

                val meta = listOfNotNull(
                    module.version.takeIf { it.isNotBlank() },
                    module.author.takeIf { it.isNotBlank() },
                ).joinToString(" · ")

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (meta.isNotBlank()) {
                        APText(
                            text = meta,
                            style = APatchTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                    if (module.stars > 0) {
                        val stars = ModuleRepo.formatStars(module.stars)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            APIcon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = stringResource(R.string.online_stars, stars),
                                modifier = Modifier.size(14.dp),
                                tint = StarColor,
                            )
                            Spacer(Modifier.width(3.dp))
                            APText(
                                text = stars,
                                style = APatchTheme.typography.labelMedium,
                                color = colors.textSecondary,
                            )
                        }
                    }
                }

                when {
                    module.installed && module.updateAvailable -> APBadge(
                        text = stringResource(R.string.online_update_available, module.version),
                        containerColor = colors.accentSubtle,
                        contentColor = colors.accent,
                    )

                    module.installed -> APBadge(
                        text = if (module.installedVersion.isBlank()) {
                            stringResource(R.string.online_installed)
                        } else {
                            stringResource(R.string.online_installed_version, module.installedVersion)
                        },
                        containerColor = colors.successSubtle,
                        contentColor = colors.success,
                    )
                }

                if (module.kpm && !enabled) {
                    APText(
                        text = disabledHint,
                        style = APatchTheme.typography.labelMedium,
                        color = colors.danger,
                    )
                }
            }

            if (module.summary.isNotBlank()) {
                APText(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    text = module.summary,
                    style = APatchTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (module.canInstall && !(module.installed && !module.updateAvailable)) {
                APDivider(modifier = Modifier.padding(horizontal = 16.dp))
                Row(
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                ) {
                    APButton(
                        onClick = onInstall,
                        enabled = enabled,
                        variant = if (module.updateAvailable) APButtonVariant.Primary else APButtonVariant.Tonal,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                    ) {
                        APIcon(
                            modifier = Modifier.size(18.dp),
                            painter = painterResource(
                                if (module.updateAvailable) R.drawable.device_mobile_down
                                else R.drawable.package_import
                            ),
                            contentDescription = null,
                        )
                        Spacer(Modifier.width(7.dp))
                        APText(
                            text = if (module.updateAvailable) updateLabel else installLabel,
                            style = APatchTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}
