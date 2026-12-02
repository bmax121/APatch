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
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.alpha
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.HorizontalSplit
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.Cloud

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
import me.bmax.apatch.ui.component.ModuleCardAPatch
import me.bmax.apatch.ui.theme.apatch.APatchTheme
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.bmax.apatch.APApplication
import me.bmax.apatch.R
import me.bmax.apatch.apApp
import me.bmax.apatch.ui.LocalSnackbarHost
import me.bmax.apatch.ui.WebUIActivity
import me.bmax.apatch.ui.component.ScrollToTopOnChange
import me.bmax.apatch.ui.component.snackbar.AppSnackbarHostState
import me.bmax.apatch.ui.component.dialog.ConfirmResult
import me.bmax.apatch.ui.component.labeltext.LabelText
import me.bmax.apatch.ui.component.dialog.rememberConfirmDialog
import me.bmax.apatch.ui.component.dialog.rememberLoadingDialog
import me.bmax.apatch.ui.component.SearchAppBar
import me.bmax.apatch.ui.navigation.LocalNavigator
import me.bmax.apatch.ui.navigation.MODULE_TYPE
import me.bmax.apatch.ui.navigation.Navigator
import me.bmax.apatch.util.DownloadListener
import me.bmax.apatch.util.Shortcut
import me.bmax.apatch.util.download
import me.bmax.apatch.util.isJailbreakMode
import me.bmax.apatch.util.reboot
import me.bmax.apatch.util.rebootJailbreakAware
import okhttp3.Request
import top.yukonga.miuix.kmp.basic.SnackbarDuration

@Composable
fun APModuleScreenAPatch(
    modifier: Modifier = Modifier,
    isCurrentPage: Boolean = true,
    viewModel: APModuleViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val snackBarHostState = LocalSnackbarHost.current
    val state by APApplication.apStateLiveData.observeAsState(APApplication.State.UNKNOWN_STATE)

    if (state != APApplication.State.ANDROIDPATCH_INSTALLED && state != APApplication.State.ANDROIDPATCH_NEED_UPDATE) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            APText(
                text = stringResource(id = R.string.apm_not_installed),
                style = APatchTheme.typography.bodyMedium
            )
        }
        return
    }

    val webUILauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            viewModel.fetchModuleList()
        }

    val hasMagisk = uiState.hasMagisk
    val moduleListState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    var fabVisible by remember { mutableStateOf(true) }

    val latestFilteredModules = rememberUpdatedState(uiState.filteredModules)
    ScrollToTopOnChange(
        moduleListState,
        uiState.search,
        uiState.sortEnabledFirst,
        uiState.sortActionFirst,
        uiState.sortWebFirst,
        isBusy = { uiState.isRefreshing },
        observedList = { latestFilteredModules.value }
    )

    LaunchedEffect(isCurrentPage, uiState.isNeedRefresh) {
        if (isCurrentPage) viewModel.loadIfNeeded()
    }

    val latestIsCurrentPage by rememberUpdatedState(isCurrentPage)
    LifecycleResumeEffect(Unit) {
        if (latestIsCurrentPage) viewModel.loadIfNeeded()
        onPauseOrDispose { }
    }

    LaunchedEffect(moduleListState) {
        var lastIndex = 0
        var lastOffset = 0
        snapshotFlow {
            moduleListState.firstVisibleItemIndex to
                moduleListState.firstVisibleItemScrollOffset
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
                onSearchTextChange = viewModel::onSearchChange,
                dropdownContent = {
                    APIconButton(onClick = { navigator.navigateToOnline(kpmOnly = false) }) {
                        APIcon(Icons.Outlined.Cloud, stringResource(R.string.online_module))
                    }
                    SortDropdown(viewModel)
                },
                searchBarPlaceHolderText = stringResource(R.string.search_modules),
            )
        },
        floatingActionButton = {
            if (!hasMagisk) {
                val selectZipLauncher =
                    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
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
                    APFloatingActionButton(
                        tonal = true,
                        onClick = {
                            val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                                type = "application/zip"
                                putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                            }
                            selectZipLauncher.launch(intent)
                        }
                    ) {
                        APIcon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.apm_install),
                            tint = APatchTheme.colors.accent,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        APPullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = { viewModel.fetchModuleList() },
            modifier = Modifier.fillMaxSize(),
            topPaddingDp = paddingValues.calculateTopPadding(),
        ) {
            when {
                hasMagisk -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = paddingValues.calculateTopPadding()),
                        contentAlignment = Alignment.Center
                    ) {
                        APText(
                            stringResource(R.string.apm_magisk_conflict),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                else -> {
                    ModuleListAPatch(
                        navigator = navigator,
                        viewModel = viewModel,
                        state = moduleListState,
                        topPadding = paddingValues.calculateTopPadding(),
                        bottomPadding = paddingValues.calculateBottomPadding(),
                        onInstallModule = {
                            navigator.navigateToInstall(it, MODULE_TYPE.APM)
                            viewModel.markNeedRefresh()
                        },
                        onClickModule = { id, name, hasWebUi ->
                            if (hasWebUi) {
                                webUILauncher.launch(
                                    Intent(context, WebUIActivity::class.java)
                                        .setData("apatch://webui/$id".toUri())
                                        .putExtra("id", id).putExtra("name", name)
                                )
                            }
                        },
                        context = context,
                        snackBarHost = snackBarHostState
                    )
                }
            }
        }
    }
}

@Composable
private fun SortDropdown(
    viewModel: APModuleViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var expanded by remember { mutableStateOf(false) }
    Box {
        APIconButton(onClick = { expanded = true }) {
            APIcon(Icons.AutoMirrored.Filled.Sort, stringResource(R.string.apm_sort))
        }
        APDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            SortOption(
                text = stringResource(R.string.apm_sort_enabled_first),
                checked = uiState.sortEnabledFirst,
                onClick = { viewModel.toggleSortEnabledFirst() },
            )
            SortOption(
                text = stringResource(R.string.apm_sort_web_first),
                checked = uiState.sortWebFirst,
                onClick = { viewModel.toggleSortWebFirst() },
            )
            SortOption(
                text = stringResource(R.string.apm_sort_action_first),
                checked = uiState.sortActionFirst,
                onClick = { viewModel.toggleSortActionFirst() },
            )
        }
    }
}

@Composable
private fun SortOption(text: String, checked: Boolean, onClick: () -> Unit) {
    APDropdownMenuItem(
        text = text,
        icon = if (checked) Icons.Filled.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
        onClick = onClick,
    )
}

@Composable
private fun ModuleListAPatch(
    navigator: Navigator,
    viewModel: APModuleViewModel,
    state: LazyListState,
    topPadding: Dp,
    bottomPadding: Dp,
    onInstallModule: (Uri) -> Unit,
    onClickModule: (id: String, name: String, hasWebUi: Boolean) -> Unit,
    context: Context,
    snackBarHost: AppSnackbarHostState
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
    val uninstall = stringResource(id = R.string.apm_uinstall)
    val cancel = stringResource(id = android.R.string.cancel)
    val moduleUninstallConfirm = stringResource(id = R.string.apm_uninstall_confirm)
    val metaModuleUninstallConfirm = stringResource(R.string.metamodule_uninstall_confirm)
    val updateText = stringResource(R.string.apm_update)
    val changelogText = stringResource(R.string.apm_changelog)
    val downloadingText = stringResource(R.string.apm_downloading)
    val startDownloadingText = stringResource(R.string.apm_start_downloading)
    val changelogFailed = stringResource(R.string.apm_changelog_failed)

    val loadingDialog = rememberLoadingDialog()
    val confirmDialog = rememberConfirmDialog()

    var shortcutModuleId by rememberSaveable { mutableStateOf<String?>(null) }
    var shortcutName by rememberSaveable { mutableStateOf("") }
    var shortcutIconUri by rememberSaveable { mutableStateOf<String?>(null) }
    var defaultShortcutIconUri by rememberSaveable { mutableStateOf<String?>(null) }
    var defaultActionShortcutIconUri by rememberSaveable { mutableStateOf<String?>(null) }
    var defaultWebUiShortcutIconUri by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedShortcutType by rememberSaveable { mutableStateOf<ShortcutType?>(null) }
    val showShortcutDialog = remember { mutableStateOf(false) }
    var currentModuleHasAction by remember { mutableStateOf(false) }
    var currentModuleHasWebUi by remember { mutableStateOf(false) }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val filteredModules = uiState.filteredModules
    val updateResults = uiState.updateResults

    fun openShortcutDialogForType(type: ShortcutType) {
        selectedShortcutType = type
        val defaultIcon = when (type) {
            ShortcutType.Action -> defaultActionShortcutIconUri ?: defaultWebUiShortcutIconUri
            ShortcutType.WebUI -> defaultWebUiShortcutIconUri ?: defaultActionShortcutIconUri
        }
        defaultShortcutIconUri = defaultIcon
        shortcutIconUri = defaultIcon
        showShortcutDialog.value = true
    }

    fun hasModuleShortcut(context: Context, moduleId: String, type: ShortcutType): Boolean {
        return when (type) {
            ShortcutType.Action -> Shortcut.hasModuleActionShortcut(context, moduleId)
            ShortcutType.WebUI -> Shortcut.hasModuleWebUiShortcut(context, moduleId)
        }
    }

    fun deleteModuleShortcut(context: Context, moduleId: String, type: ShortcutType) {
        when (type) {
            ShortcutType.Action -> Shortcut.deleteModuleActionShortcut(context, moduleId)
            ShortcutType.WebUI -> Shortcut.deleteModuleWebUiShortcut(context, moduleId)
        }
    }

    fun createModuleShortcut(
        context: Context,
        moduleId: String,
        name: String,
        iconUri: String?,
        type: ShortcutType
    ) {
        when (type) {
            ShortcutType.Action -> {
                Shortcut.createModuleActionShortcut(
                    context = context,
                    moduleId = moduleId,
                    name = name,
                    iconUri = iconUri
                )
            }

            ShortcutType.WebUI -> {
                Shortcut.createModuleWebUiShortcut(
                    context = context,
                    moduleId = moduleId,
                    name = name,
                    iconUri = iconUri
                )
            }
        }
    }

    val pickShortcutIconLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        shortcutIconUri = uri?.toString()
    }

    val shortcutPreviewIcon = remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(shortcutIconUri) {
        val uriStr = shortcutIconUri
        if (uriStr.isNullOrBlank()) {
            shortcutPreviewIcon.value = null
            return@LaunchedEffect
        }
        val bitmap = withContext(Dispatchers.IO) {
            Shortcut.loadShortcutBitmap(context, uriStr)
        }
        shortcutPreviewIcon.value = bitmap?.asImageBitmap()
    }

    var hasExistingShortcut by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(shortcutModuleId, selectedShortcutType, showShortcutDialog.value) {
        val moduleId = shortcutModuleId
        val type = selectedShortcutType
        if (!showShortcutDialog.value || moduleId.isNullOrBlank() || type == null) {
            hasExistingShortcut = false
            return@LaunchedEffect
        }
        val exists = withContext(Dispatchers.IO) {
            hasModuleShortcut(context, moduleId, type)
        }
        hasExistingShortcut = exists
    }

    if (showShortcutDialog.value) {
        APDialog(onDismissRequest = { showShortcutDialog.value = false }) {
            APText(
                text = stringResource(R.string.apm_shortcut_title),
                style = APatchTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 16.dp),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(APatchTheme.colors.surfaceVariant),
                ) {
                    val preview = shortcutPreviewIcon.value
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

                APTextField(
                    value = shortcutName,
                    onValueChange = { shortcutName = it },
                    label = stringResource(R.string.apm_shortcut_name_label),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            if (currentModuleHasAction && currentModuleHasWebUi) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(ShortcutType.Action, ShortcutType.WebUI).forEach { type ->
                        APButton(
                            onClick = {
                                if (selectedShortcutType != type) openShortcutDialogForType(type)
                            },
                            variant = if (selectedShortcutType == type) {
                                APButtonVariant.Primary
                            } else {
                                APButtonVariant.Secondary
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            APText(if (type == ShortcutType.Action) "Action" else "WebUI")
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { pickShortcutIconLauncher.launch("image/*") }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    APIcon(
                        imageVector = Icons.Filled.Photo,
                        contentDescription = null,
                        tint = APatchTheme.colors.accent,
                    )
                    Spacer(Modifier.width(8.dp))
                    APText(
                        text = stringResource(R.string.apm_shortcut_icon_pick),
                        style = APatchTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (shortcutIconUri != defaultShortcutIconUri) {
                    APIconButton(onClick = { shortcutIconUri = defaultShortcutIconUri }) {
                        APIcon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = null,
                            tint = APatchTheme.colors.textSecondary,
                        )
                    }
                }
            }

            if (hasExistingShortcut) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            val moduleId = shortcutModuleId
                            val type = selectedShortcutType
                            if (!moduleId.isNullOrBlank() && type != null) {
                                deleteModuleShortcut(context, moduleId, type)
                            }
                            showShortcutDialog.value = false
                        }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    APIcon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = null,
                        tint = APatchTheme.colors.danger,
                    )
                    Spacer(Modifier.width(8.dp))
                    APText(
                        text = stringResource(R.string.apm_shortcut_delete),
                        style = APatchTheme.typography.bodyMedium,
                        color = APatchTheme.colors.danger,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
            ) {
                APButton(
                    variant = APButtonVariant.Secondary,
                    onClick = { showShortcutDialog.value = false },
                ) {
                    APText(cancel, style = APatchTheme.typography.labelLarge)
                }
                APButton(
                    variant = APButtonVariant.Primary,
                    onClick = {
                        val moduleId = shortcutModuleId
                        val type = selectedShortcutType
                        if (!moduleId.isNullOrBlank() && shortcutName.isNotBlank() && type != null) {
                            createModuleShortcut(
                                context = context,
                                moduleId = moduleId,
                                name = shortcutName,
                                iconUri = shortcutIconUri,
                                type = type
                            )
                        }
                        showShortcutDialog.value = false
                    },
                ) {
                    APText(
                        text = if (hasExistingShortcut) {
                            stringResource(id = R.string.apm_update)
                        } else {
                            stringResource(id = android.R.string.ok)
                        },
                        style = APatchTheme.typography.labelLarge,
                    )
                }
            }
        }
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
                        apApp.okhttpClient
                            .newCall(
                                Request.Builder().url(changelogUrl).build()
                            )
                            .execute()
                            .use { it.body.string() }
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

        if (confirmResult != ConfirmResult.Confirmed) {
            return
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

    suspend fun onModuleUninstall(module: ModuleInfo) {
        val formatter =
            if (module.metamodule) metaModuleUninstallConfirm else moduleUninstallConfirm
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
                Shortcut.deleteModuleActionShortcut(context, module.id)
                Shortcut.deleteModuleWebUiShortcut(context, module.id)
                viewModel.uninstallModule(module.id)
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

        val actionLabel = if (success) {
            reboot
        } else {
            null
        }

        val result = snackBarHost.showSnackbar(
            message = message, actionLabel = actionLabel, duration = SnackbarDuration.Long
        )
        if (result) {
            rebootJailbreakAware()
        }
    }

    suspend fun onModuleUndoUninstall(module: ModuleInfo) {
        val success = loadingDialog.withLoading {
            withContext(Dispatchers.IO) {
                viewModel.undoUninstallModule(module.id)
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

        val actionLabel = if (success) {
            reboot
        } else {
            null
        }

        val result = snackBarHost.showSnackbar(
            message = message, actionLabel = actionLabel, duration = SnackbarDuration.Long
        )
        if (result) {
            rebootJailbreakAware()
        }
    }

    fun onModuleAddShortcut(module: ModuleInfo) {
        shortcutModuleId = module.id
        shortcutName = module.name
        shortcutIconUri = null
        defaultShortcutIconUri = null

        currentModuleHasAction = module.hasActionScript
        currentModuleHasWebUi = module.hasWebUi

        defaultActionShortcutIconUri = Shortcut.moduleIconUri(module.id, module.actionIconPath)
        defaultWebUiShortcutIconUri = Shortcut.moduleIconUri(module.id, module.webUiIconPath)

        if (module.hasActionScript && module.hasWebUi) {
            openShortcutDialogForType(ShortcutType.Action)
        } else if (module.hasActionScript) {
            openShortcutDialogForType(ShortcutType.Action)
        } else if (module.hasWebUi) {
            openShortcutDialogForType(ShortcutType.WebUI)
        }
    }

    var isWarningManuallyClosed by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = state,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(
            top = topPadding + 8.dp,
            bottom = bottomPadding + 16.dp,
            start = 16.dp,
            end = 16.dp
        )
    ) {
        item(key = "meta_module_warning") {
            AnimatedVisibility(
                visible = uiState.metaModuleWarning != null && !isWarningManuallyClosed,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    MetaModuleWarningCardAPatch(
                        text = uiState.metaModuleWarning ?: "",
                        onClosed = { isWarningManuallyClosed = true }
                    )
                }
            }
        }

        if (uiState.search.isNotEmpty()) {
            item(key = "search_count") {
                APText(
                    text = stringResource(R.string.apm_search_count, filteredModules.size),
                    fontSize = 13.sp,
                    color = APatchTheme.colors.textSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }

        when {
            filteredModules.isEmpty() && uiState.error != null -> {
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

            filteredModules.isEmpty() && !uiState.hasLoaded -> {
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

            filteredModules.isEmpty() -> {
                item {
                    Box(
                        modifier = Modifier.fillParentMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!uiState.isRefreshing) {
                            APText(
                                stringResource(R.string.apm_empty),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            else -> {
                items(
                    items = filteredModules,
                    key = { it.id }
                ) { module ->
                    val scope = rememberCoroutineScope()
                    val updatedModule =
                        updateResults[module.id] ?: Triple("", "", "")

                    ModuleItemAPatch(
                        modifier = Modifier.animateItem(),
                        navigator = navigator,
                        module = module,
                        viewModel = viewModel,
                        updateUrl = updatedModule.first,
                        onUninstall = {
                            scope.launch { onModuleUninstall(module) }
                        },
                        onUndoUninstall = {
                            scope.launch { onModuleUndoUninstall(module) }
                        },
                        onCheckChanged = {
                            scope.launch {
                                val success = loadingDialog.withLoading {
                                    withContext(Dispatchers.IO) {
                                        viewModel.toggleModule(module.id, !module.enabled)
                                    }
                                }

                                if (success) {
                                    viewModel.fetchModuleList()

                                    // In jailbreak mode a full reboot would unload the
                                    // runtime-loaded module, so apply without the prompt.
                                    val isJailbreak = withContext(Dispatchers.IO) {
                                        isJailbreakMode()
                                    }
                                    if (!isJailbreak) {
                                        val result = snackBarHost.showSnackbar(
                                            message = rebootToApply,
                                            actionLabel = reboot,
                                            duration = SnackbarDuration.Long
                                        )

                                        if (result) {
                                            reboot()
                                        }
                                    }
                                } else {
                                    val message =
                                        if (module.enabled) failedDisable else failedEnable
                                    snackBarHost.showSnackbar(message.format(module.name))
                                }
                            }
                        },
                        onUpdate = {
                            scope.launch {
                                onModuleUpdate(
                                    module,
                                    updatedModule.third,
                                    updatedModule.first,
                                    "${module.name}-${updatedModule.second}.zip"
                                )
                            }
                        },
                        onClick = {
                            onClickModule(module.id, module.name, module.hasWebUi)
                        },
                        onModuleAddShortcut = ::onModuleAddShortcut
                    )
                }
            }
        }
    }
    DownloadListener(context, onInstallModule)
}

@Composable
private fun MetaModuleWarningCardAPatch(
    text: String,
    onClosed: () -> Unit
) {
    APSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = APatchTheme.colors.dangerSubtle,
        contentColor = APatchTheme.colors.danger
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            APIcon(
                imageVector = Icons.Filled.Error,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(12.dp))
            APText(
                text = text,
                style = APatchTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            APIconButton(onClick = onClosed) {
                APIcon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun ModuleItemAPatch(
    modifier: Modifier,
    navigator: Navigator,
    module: ModuleInfo,
    viewModel: APModuleViewModel,
    updateUrl: String,
    onUninstall: (ModuleInfo) -> Unit,
    onUndoUninstall: (ModuleInfo) -> Unit,
    onCheckChanged: (Boolean) -> Unit,
    onUpdate: (ModuleInfo) -> Unit,
    onClick: (ModuleInfo) -> Unit,
    onModuleAddShortcut: ((ModuleInfo) -> Unit)?,
) {
    val decoration = if (!module.remove) TextDecoration.None else TextDecoration.LineThrough
    val moduleVersion = stringResource(id = R.string.apm_version)
    val moduleAuthor = stringResource(id = R.string.apm_author)
    val hasCardActions = module.hasActionScript || module.hasWebUi
    val onCardClick = { if (module.hasWebUi) onClick(module) }
    val onCardLongClick = onModuleAddShortcut?.takeIf { hasCardActions }?.let { callback ->
        { callback(module) }
    }

    ModuleCardAPatch(
        modifier = modifier,
        onClick = onCardClick.takeIf { hasCardActions },
        onLongClick = onCardLongClick,
    ) {
        Box {
            Column(
                modifier = Modifier
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(0.8f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        APText(
                            text = module.name,
                            fontSize = APatchTheme.typography.titleMedium.fontSize,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = APatchTheme.typography.bodySmall.lineHeight,
                            textDecoration = decoration,
                            modifier = Modifier.weight(1f, false)
                        )
                        if (module.metamodule) {
                            LabelText(
                                label = "META",
                                containerColor = APatchTheme.colors.accent,
                            )
                        }
                    }

                    APText(
                        text = "$moduleVersion: ${module.version}",
                        fontSize = APatchTheme.typography.bodySmall.fontSize,
                        lineHeight = APatchTheme.typography.bodySmall.lineHeight,
                        textDecoration = decoration,
                    )

                    APText(
                        text = "$moduleAuthor: ${module.author}",
                        fontSize = APatchTheme.typography.bodySmall.fontSize,
                        lineHeight = APatchTheme.typography.bodySmall.lineHeight,
                        textDecoration = decoration,
                    )
                }

                APSwitch(
                    enabled = !module.update && !module.remove,
                    checked = module.enabled,
                    onCheckedChange = onCheckChanged,
                )
            }

            Spacer(Modifier.height(12.dp))

            APText(
                text = module.description,
                fontSize = APatchTheme.typography.bodySmall.fontSize,
                lineHeight = APatchTheme.typography.bodySmall.lineHeight,
                overflow = TextOverflow.Ellipsis,
                maxLines = 4,
                textDecoration = decoration,
            )

            Spacer(Modifier.height(16.dp))

            APDivider(thickness = Dp.Hairline)

            Spacer(Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val hideText = module.hasWebUi && module.hasActionScript

                if (module.hasActionScript) {
                    ModuleActionButton(
                        icon = Icons.Filled.PlayArrow,
                        text = stringResource(R.string.apm_action),
                        showText = !hideText,
                        enabled = !module.remove && module.enabled,
                        onClick = {
                            navigator.navigateToExecuteAction(module.id)
                            viewModel.markNeedRefresh()
                        }
                    )
                }

                if (module.hasWebUi) {
                    ModuleActionButton(
                        icon = Icons.Filled.HorizontalSplit,
                        text = stringResource(R.string.apm_webui_open),
                        showText = !hideText,
                        enabled = !module.remove && module.enabled,
                        onClick = { onClick(module) }
                    )
                }

                Spacer(modifier = Modifier.weight(1f, true))

                if (updateUrl.isNotEmpty()) {
                    ModuleActionButton(
                        icon = Icons.Filled.Download,
                        text = stringResource(R.string.apm_update),
                        showText = true,
                        filled = true,
                        enabled = !module.remove,
                        onClick = { onUpdate(module) }
                    )
                }

                if (!module.remove) {
                    ModuleActionButton(
                        icon = Icons.Filled.Delete,
                        text = stringResource(R.string.apm_uinstall),
                        showText = true,
                        onClick = { onUninstall(module) }
                    )
                } else {
                    ModuleActionButton(
                        icon = Icons.AutoMirrored.Filled.Undo,
                        text = stringResource(R.string.apm_undo),
                        showText = true,
                        onClick = { onUndoUninstall(module) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
        }

            if (module.update) {
                APIcon(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(150.dp)
                        .alpha(0.1f),
                    imageVector = Icons.Filled.Download,
                    contentDescription = null,
                    tint = APatchTheme.colors.borderStrong
                )
            }
        }
    }
}

@Composable
private fun ModuleActionButton(
    icon: ImageVector,
    text: String,
    showText: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    filled: Boolean = false,
) {
    val content: @Composable () -> Unit = {
        APIcon(
            modifier = Modifier.size(20.dp),
            imageVector = icon,
            contentDescription = null
        )
        if (showText) {
            Spacer(Modifier.width(4.dp))
            APText(
                text = text,
                fontSize = 13.sp,
                fontWeight = FontWeight(500)
            )
        }
    }
    APButton(
        modifier = modifier.defaultMinSize(minWidth = 52.dp, minHeight = 32.dp),
        enabled = enabled,
        onClick = onClick,
        variant = if (filled) APButtonVariant.Primary else APButtonVariant.Tonal,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
    ) {
        content()
    }
}
