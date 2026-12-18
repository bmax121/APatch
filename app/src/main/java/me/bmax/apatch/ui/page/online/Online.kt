package me.bmax.apatch.ui.page.online

import android.net.Uri
import android.widget.Toast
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
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBarScrollBehavior
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.bmax.apatch.APApplication
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.ModuleDownloadProgressDialog
import me.bmax.apatch.ui.component.SearchAppBar
import me.bmax.apatch.ui.component.dialog.ConfirmResult
import me.bmax.apatch.ui.component.dialog.rememberConfirmDialog
import me.bmax.apatch.ui.component.pinnedScrollBehavior
import me.bmax.apatch.ui.navigation.LocalNavigator
import me.bmax.apatch.ui.navigation.MODULE_TYPE
import me.bmax.apatch.util.DownloadCancelHandle
import me.bmax.apatch.util.ModuleRepo
import me.bmax.apatch.util.reboot
import me.bmax.apatch.util.ui.LocalSnackbarHost

private val StarColor = Color(0xFFFFB300)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnlineScreen(
    kpmOnly: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnlineViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackBarHost = LocalSnackbarHost.current
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val scrollBehavior = pinnedScrollBehavior()
    val listState = rememberLazyListState()
    val confirmDialog = rememberConfirmDialog()

    val installText = stringResource(R.string.online_install)
    val updateText = stringResource(R.string.online_update)
    val cancelText = stringResource(android.R.string.cancel)
    val rebootText = stringResource(R.string.reboot)
    val downloadFailedText = stringResource(R.string.online_download_failed)
    val downloadCancelledText = stringResource(R.string.online_download_cancelled)
    val installFailedText = stringResource(R.string.online_install_failed)
    val installSuccessText = stringResource(R.string.kpm_install_toast_succ)
    val updateSuccessText = stringResource(R.string.kpm_update_succ)
    val updateConfirmText = stringResource(R.string.online_update_confirm)
    val installConfirmText = stringResource(R.string.online_install_confirm)

    val state by APApplication.apStateLiveData.observeAsState(APApplication.State.UNKNOWN_STATE)
    val kpatchReady = state != APApplication.State.UNKNOWN_STATE

    LaunchedEffect(Unit) { viewModel.onEnter(kpmOnly) }

    var downloadTask by remember { mutableStateOf<Pair<String, Int>?>(null) }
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
                    listOf(name, doc.version).filter { it.isNotBlank() }.joinToString(" ")
                )
            },
            confirm = if (canUpdate) updateText else installText,
            dismiss = cancelText
        )
        if (confirmed != ConfirmResult.Confirmed) return

        val fileName = "${module.id}-${doc.version}.${if (module.kpm) "kpm" else "zip"}"
        val handle = DownloadCancelHandle()
        downloadHandle = handle
        downloadTask = module.id to 0
        val file = try {
            ModuleRepo.downloadModuleFile(
                id = module.id,
                kpm = module.kpm,
                fileName = fileName,
                authorUrl = doc.downloadUrl,
                cancel = handle
            ) { percent -> downloadTask = module.id to percent }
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
            val rc = viewModel.installKpm(Uri.fromFile(file))
            file.delete()
            if (rc == 0) {
                viewModel.refresh()
                val rebootConfirmed = confirmDialog.awaitConfirm(
                    title = rebootText,
                    content = if (canUpdate) updateSuccessText.format(doc.version) else installSuccessText,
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

    Scaffold(
        modifier = modifier,
        topBar = {
            SearchAppBar(
                searchText = uiState.search,
                onSearchTextChange = viewModel::onSearchChange,
                onBackClick = onBack,
                searchBarPlaceHolderText = stringResource(R.string.search_modules)
            )
        },
        snackbarHost = { SnackbarHost(snackBarHost) }
    ) { innerPadding ->
        PullToRefreshBox(
            modifier = Modifier.padding(innerPadding).fillMaxSize(),
            onRefresh = { viewModel.refresh() },
            isRefreshing = uiState.isRefreshing,
        ) {
            OnlineModuleList(
                listState = uiState.listState,
                modules = uiState.modules,
                hasMore = uiState.hasMore,
                isLoadingMore = uiState.isLoadingMore,
                errorMessage = uiState.errorMessage,
                list = listState,
                scrollBehavior = scrollBehavior,
                onOpenDetail = { detailModule = it },
                onLoadMore = { viewModel.loadMore() },
                onRetry = { viewModel.refresh() }
            )
        }
    }

    val selected = detailModule
    if (selected != null) {
        OnlineModuleDetailDialog(
            module = selected,
            kpatchReady = kpatchReady,
            cachedDoc = viewModel.cachedDoc(selected),
            loadDoc = { viewModel.moduleDocResult(selected) },
            onDismiss = { detailModule = null },
            onInstall = { doc ->
                detailModule = null
                scope.launch { install(selected, doc) }
            }
        )
    }

    downloadTask?.let { (name, progress) ->
        ModuleDownloadProgressDialog(
            title = name,
            progress = progress,
            onCancel = { downloadHandle?.cancel() },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OnlineModuleList(
    listState: OnlineListState,
    modules: List<OnlineModule>,
    hasMore: Boolean,
    isLoadingMore: Boolean,
    errorMessage: String,
    list: LazyListState,
    scrollBehavior: SearchBarScrollBehavior,
    onOpenDetail: (OnlineModule) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        state = list,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(start = 16.dp, top = 11.dp, end = 16.dp, bottom = 24.dp),
    ) {
        when (listState) {
            OnlineListState.LOADING -> item {
                Box(Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(36.dp))
                }
            }

            OnlineListState.ERROR -> item {
                Box(Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(stringResource(R.string.online_load_failed), textAlign = TextAlign.Center)
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline,
                            textAlign = TextAlign.Center,
                        )
                        TextButton(onClick = onRetry) {
                            Text(stringResource(R.string.online_retry))
                        }
                    }
                }
            }

            OnlineListState.EMPTY -> item {
                Box(Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.online_empty), textAlign = TextAlign.Center)
                }
            }

            OnlineListState.CONTENT -> items(modules, key = { "${it.kpm}:${it.id}" }) { module ->
                OnlineModuleItem(module = module, onOpen = { onOpenDetail(module) })
            }
        }

        if (listState == OnlineListState.CONTENT && hasMore) {
            item {
                LaunchedEffect(modules.size, hasMore) { onLoadMore() }
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isLoadingMore) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineModuleItem(module: OnlineModule, onOpen: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable { onOpen() },
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shape = RoundedCornerShape(20.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.tertiary,
                            ) {
                                Text(
                                    text = if (module.kpm) "KPM" else "APM",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                    color = MaterialTheme.colorScheme.onTertiary,
                                )
                            }
                            if (module.installed) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                ) {
                                    Text(
                                        text = if (module.installedVersion.isBlank()) {
                                            stringResource(R.string.online_installed)
                                        } else {
                                            stringResource(R.string.online_installed_version, module.installedVersion)
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                }
                            }
                        }

                        Text(
                            text = module.id,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (module.stars > 0) {
                        val stars = ModuleRepo.formatStars(module.stars)
                        Spacer(Modifier.width(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = stringResource(R.string.online_stars, stars),
                                modifier = Modifier.size(14.dp),
                                tint = StarColor,
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = stars,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                if (module.author.isNotBlank()) {
                    Text(
                        text = module.author,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (module.summary.isNotBlank()) {
                    Text(
                        text = module.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
