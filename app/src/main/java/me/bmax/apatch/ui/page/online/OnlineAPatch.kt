package me.bmax.apatch.ui.page.online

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
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.bmax.apatch.APApplication
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.APButton
import me.bmax.apatch.ui.component.APButtonVariant
import me.bmax.apatch.ui.component.APCard
import me.bmax.apatch.ui.component.APCircularProgress
import me.bmax.apatch.ui.component.APIcon
import me.bmax.apatch.ui.component.APPullToRefreshBox
import me.bmax.apatch.ui.component.APScaffold
import me.bmax.apatch.ui.component.APText
import me.bmax.apatch.ui.component.ScrollToTopOnChange
import me.bmax.apatch.ui.component.SearchAppBar
import me.bmax.apatch.ui.component.dialog.ConfirmResult
import me.bmax.apatch.ui.component.dialog.ModuleDownloadProgressHost
import me.bmax.apatch.ui.component.dialog.rememberConfirmDialog
import me.bmax.apatch.ui.navigation.LocalNavigator
import me.bmax.apatch.ui.navigation.MODULE_TYPE
import me.bmax.apatch.ui.theme.apatch.APatchTheme
import me.bmax.apatch.util.DownloadCancelHandle
import me.bmax.apatch.util.ModuleRepo
import me.bmax.apatch.util.reboot

private val StarColor = Color(0xFFFFB300)

@Composable
fun OnlineScreenAPatch(
    kpmOnly: Boolean,
    onBack: () -> Unit,
    viewModel: OnlineViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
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
    val installSuccessText = stringResource(R.string.kpm_install_toast_succ)
    val updateConfirmText = stringResource(R.string.online_update_confirm)
    val installConfirmText = stringResource(R.string.online_install_confirm)

    val state by APApplication.apStateLiveData.observeAsState(APApplication.State.UNKNOWN_STATE)
    val kpatchReady = state != APApplication.State.UNKNOWN_STATE

    LaunchedEffect(Unit) { viewModel.onEnter(kpmOnly) }

    ScrollToTopOnChange(
        listState,
        uiState.search,
        isBusy = { uiState.isRefreshing },
        observedList = { uiState.modules }
    )

    val downloadTask = remember { mutableStateOf<Pair<String, Int>?>(null) }
    var downloadHandle by remember { mutableStateOf<DownloadCancelHandle?>(null) }
    var detailModule by remember { mutableStateOf<OnlineModule?>(null) }

    suspend fun install(module: OnlineModule, doc: ModuleRepo.RepoModuleDoc) {
        if (doc.downloadUrl.isBlank()) return
        val canUpdate = module.installedModule?.let {
            ModuleRepo.isNewerVersion(doc, it.version, it.versionCode)
        } == true
        val name = doc.name.ifBlank { module.id }
        val confirmed = confirmDialog.awaitConfirm(
            title = if (canUpdate) updateText else installText,
            content = if (canUpdate) {
                updateConfirmText.format(name, module.installedVersion, doc.version)
            } else {
                installConfirmText.format(
                    listOf(name, doc.version)
                        .filter { it.isNotBlank() }
                        .joinToString(" ")
                )
            },
            confirm = if (canUpdate) updateText else installText,
            dismiss = cancelText
        )
        if (confirmed != ConfirmResult.Confirmed) return

        val fileName = "${module.id}-${doc.version}.${if (module.kpm) "kpm" else "zip"}"
        val handle = DownloadCancelHandle()
        downloadHandle = handle
        downloadTask.value = module.id to 0
        val file = try {
            ModuleRepo.downloadModuleFile(
                id = module.id,
                kpm = module.kpm,
                fileName = fileName,
                authorUrl = doc.downloadUrl,
                cancel = handle
            ) { percent -> downloadTask.value = module.id to percent }
        } finally {
            downloadTask.value = null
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
            val rc = viewModel.installKpm(Uri.fromFile(file))
            file.delete()
            if (rc == 0) {
                viewModel.refresh()
                val rebootConfirmed = confirmDialog.awaitConfirm(
                    title = rebootText,
                    content = if (canUpdate) {
                        updateSuccessText.format(doc.version)
                    } else {
                        installSuccessText
                    },
                    confirm = rebootText,
                    dismiss = cancelText
                )
                if (rebootConfirmed == ConfirmResult.Confirmed) {
                    withContext(Dispatchers.IO) { reboot() }
                }
            } else {
                Toast.makeText(context, installFailedText.format(rc), Toast.LENGTH_SHORT).show()
            }
        } else {
            navigator.navigateToInstall(Uri.fromFile(file), MODULE_TYPE.APM)
            viewModel.refresh()
        }
    }

    APScaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            SearchAppBar(
                searchText = uiState.search,
                onSearchTextChange = viewModel::onSearchChange,
                onBackClick = onBack,
                searchBarPlaceHolderText = stringResource(R.string.search_modules),
            )
        },
    ) { paddingValues ->
        APPullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.fillMaxSize(),
            topPaddingDp = paddingValues.calculateTopPadding(),
        ) {
            OnlineModuleList(
                state = uiState.listState,
                modules = uiState.modules,
                hasMore = uiState.hasMore,
                isLoadingMore = uiState.isLoadingMore,
                errorMessage = uiState.errorMessage,
                topPadding = paddingValues.calculateTopPadding(),
                bottomPadding = 16.dp,
                listState = listState,
                onOpenDetail = { module -> detailModule = module },
                onLoadMore = viewModel::loadMore,
                onRetry = viewModel::refresh
            )
        }
    }

    detailModule?.let { module ->
        OnlineModuleDetailDialog(
            module = module,
            kpatchReady = kpatchReady,
            cachedDoc = viewModel.cachedDoc(module),
            loadDoc = { viewModel.moduleDocResult(module) },
            onDismiss = { detailModule = null },
            onInstall = { doc ->
                detailModule = null
                scope.launch { install(module, doc) }
            }
        )
    }

    ModuleDownloadProgressHost(downloadTask) { downloadHandle?.cancel() }
}

@Composable
private fun OnlineModuleList(
    state: OnlineListState,
    modules: List<OnlineModule>,
    hasMore: Boolean,
    isLoadingMore: Boolean,
    errorMessage: String,
    topPadding: Dp,
    bottomPadding: Dp,
    listState: LazyListState,
    onOpenDetail: (OnlineModule) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize(),
        state = listState,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(
            top = topPadding + 16.dp,
            bottom = bottomPadding + 16.dp,
            start = 16.dp,
            end = 16.dp
        )
    ) {
        when (state) {
            OnlineListState.LOADING -> item {
                Box(modifier = Modifier.fillParentMaxSize())
            }

            OnlineListState.ERROR -> item {
                Box(
                    modifier = Modifier.fillParentMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        APText(
                            text = stringResource(R.string.online_load_failed),
                            textAlign = TextAlign.Center
                        )
                        APText(
                            text = errorMessage,
                            style = APatchTheme.typography.labelSmall,
                            color = APatchTheme.colors.borderStrong,
                            textAlign = TextAlign.Center
                        )
                        APButton(onClick = onRetry, variant = APButtonVariant.Ghost) {
                            APText(stringResource(R.string.online_retry))
                        }
                    }
                }
            }

            OnlineListState.EMPTY -> item {
                Box(
                    modifier = Modifier.fillParentMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    APText(
                        text = stringResource(R.string.online_empty),
                        textAlign = TextAlign.Center
                    )
                }
            }

            OnlineListState.CONTENT -> items(
                modules,
                key = { "${it.kpm}:${it.id}" }
            ) { module ->
                OnlineModuleItem(
                    module = module,
                    onOpen = { onOpenDetail(module) }
                )
            }
        }

        if (state == OnlineListState.CONTENT && hasMore) {
            item {
                LaunchedEffect(modules.size, hasMore) { onLoadMore() }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isLoadingMore) {
                        APCircularProgress(modifier = Modifier.size(28.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineModuleItem(
    module: OnlineModule,
    onOpen: () -> Unit
) {
    APCard(
        onClick = onOpen,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        containerColor = APatchTheme.colors.surface
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.fillMaxWidth(0.8f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        APText(
                            text = module.id,
                            fontSize = APatchTheme.typography.titleMedium.fontSize,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = APatchTheme.typography.bodySmall.lineHeight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, false)
                        )
                    }

                    if (module.author.isNotBlank()) {
                        APText(
                            text = module.author,
                            fontSize = APatchTheme.typography.bodySmall.fontSize,
                            lineHeight = APatchTheme.typography.bodySmall.lineHeight,
                            color = APatchTheme.colors.textSecondary
                        )
                    }

                    if (module.installed) {
                        APText(
                            text = if (module.installedVersion.isBlank()) {
                                stringResource(R.string.online_installed)
                            } else {
                                stringResource(
                                    R.string.online_installed_version,
                                    module.installedVersion
                                )
                            },
                            fontSize = APatchTheme.typography.labelSmall.fontSize,
                            color = APatchTheme.colors.accent
                        )
                    }
                }

                if (module.stars > 0) {
                    val stars = ModuleRepo.formatStars(module.stars)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        APIcon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = stringResource(R.string.online_stars, stars),
                            modifier = Modifier.size(13.dp),
                            tint = StarColor
                        )
                        Spacer(Modifier.width(3.dp))
                        APText(
                            text = stars,
                            fontSize = APatchTheme.typography.labelSmall.fontSize,
                            color = APatchTheme.colors.textSecondary
                        )
                    }
                }
            }

            if (module.summary.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                APText(
                    text = module.summary,
                    fontSize = APatchTheme.typography.bodySmall.fontSize,
                    lineHeight = APatchTheme.typography.bodySmall.lineHeight,
                    color = APatchTheme.colors.textSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
