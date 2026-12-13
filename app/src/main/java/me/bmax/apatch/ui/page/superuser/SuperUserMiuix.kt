package me.bmax.apatch.ui.page.superuser

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import me.bmax.apatch.R
import me.bmax.apatch.data.AppInfo
import me.bmax.apatch.ui.component.AppIconImage
import me.bmax.apatch.ui.component.ScrollToTopOnChange
import me.bmax.apatch.ui.component.labeltext.LabelText
import me.bmax.apatch.ui.component.searchbar.AppSearchBar
import me.bmax.apatch.ui.theme.blurEffect
import me.bmax.apatch.ui.theme.getAppBarColor
import me.bmax.apatch.ui.theme.rememberBlurBackdrop
import me.bmax.apatch.ui.theme.withBackdrop
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Sort
import top.yukonga.miuix.kmp.menu.OverlayIconDropdownMenu
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.utils.overScrollVertical

@Composable
fun SuperUserScreenMiuix(
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
    isCurrentPage: Boolean = true,
    viewModel: SuperUserViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val scrollBehavior = MiuixScrollBehavior()
    val backdrop = rememberBlurBackdrop()
    val listState = rememberLazyListState()

    val latestAppList = rememberUpdatedState(uiState.filteredApps)
    ScrollToTopOnChange(
        listState,
        uiState.sortBy,
        uiState.showSystemApps,
        uiState.search,
        isBusy = { uiState.isRefreshing },
        observedList = { latestAppList.value }
    )

    LaunchedEffect(isCurrentPage) {
        if (isCurrentPage) viewModel.loadIfNeeded()
    }

    val latestIsCurrentPage by rememberUpdatedState(isCurrentPage)
    LifecycleResumeEffect(Unit) {
        if (latestIsCurrentPage) viewModel.loadIfNeeded()
        onPauseOrDispose { }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            SuperTopBar(
                viewModel = viewModel,
                backdrop = backdrop,
                scrollBehavior = scrollBehavior
            )
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            PullToRefresh(
                modifier = Modifier.fillMaxSize(),
                isRefreshing = uiState.isRefreshing,
                refreshTexts = listOf(
                    stringResource(R.string.refresh_pulling),
                    stringResource(R.string.refresh_release),
                    stringResource(R.string.refresh_refresh),
                    stringResource(R.string.refresh_complete)
                ),
                onRefresh = {
                viewModel.fetchAppList()
                listState.requestScrollToItem(0)
            },
                contentPadding = innerPadding
            ) {
                val appList = uiState.filteredApps
                val showError = appList.isEmpty() && uiState.error != null
                if (appList.isNotEmpty() || showError) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .withBackdrop(backdrop)
                            .overScrollVertical()
                            .nestedScroll(scrollBehavior.nestedScrollConnection),
                        contentPadding = PaddingValues(
                            top = innerPadding.calculateTopPadding() + 8.dp,
                            bottom = bottomPadding + 16.dp,
                            start = innerPadding.calculateStartPadding(LocalLayoutDirection.current),
                            end = innerPadding.calculateEndPadding(LocalLayoutDirection.current)
                        )
                    ) {
                        if (showError) {
                            item {
                                Box(
                                    modifier = Modifier.fillParentMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(stringResource(R.string.list_load_failed))
                                }
                            }
                        } else {
                            items(
                                items = appList,
                                key = { it.orderKey }
                            ) { app ->
                                AppItem(
                                    app = app,
                                    showUserId = uiState.showUserId,
                                    onToggleSu = { granted -> viewModel.toggleSu(app, granted) },
                                    onToggleExclude = { excluded ->
                                        viewModel.toggleExclude(app, excluded)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SuperTopBar(
    viewModel: SuperUserViewModel,
    backdrop: LayerBackdrop?,
    scrollBehavior: ScrollBehavior
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val showSystemLabel = stringResource(R.string.su_show_system_apps)
    val sortNameLabel = stringResource(R.string.su_sort_name)
    val sortPackageLabel = stringResource(R.string.su_sort_package)
    val sortInstallLabel = stringResource(R.string.su_sort_install_time)

    TopAppBar(
        modifier = Modifier.blurEffect(backdrop),
        color = backdrop.getAppBarColor(),
        title = stringResource(R.string.su_title),
        actions = {
            val entries = remember(uiState.showSystemApps, uiState.sortBy) {
                listOf(
                    DropdownEntry(
                        items = listOf(
                            DropdownItem(
                                text = showSystemLabel,
                                selected = uiState.showSystemApps,
                                onClick = { viewModel.toggleSystemApps() }
                            )
                        )
                    ),
                    DropdownEntry(
                        items = SortBy.entries.map { sortBy ->
                            val label = when (sortBy) {
                                SortBy.NAME -> sortNameLabel
                                SortBy.PACKAGE_NAME -> sortPackageLabel
                                SortBy.INSTALL_TIME -> sortInstallLabel
                            }
                            DropdownItem(
                                text = label,
                                selected = uiState.sortBy == sortBy,
                                onClick = { viewModel.updateSort(sortBy) }
                            )
                        }
                    )
                )
            }

            OverlayIconDropdownMenu(entries = entries, collapseOnSelection = true) {
                Icon(
                    imageVector = MiuixIcons.Sort,
                    contentDescription = stringResource(R.string.apm_sort)
                )
            }
        },
        scrollBehavior = scrollBehavior
    ) {
        AppSearchBar(
            query = uiState.search,
            onQueryChange = { viewModel.updateSearch(it) },
            placeholder = stringResource(R.string.search_apps),
        )
    }
}

@Composable
private fun AppItem(
    app: AppInfo,
    showUserId: Boolean,
    onToggleSu: (Boolean) -> Unit,
    onToggleExclude: (Boolean) -> Unit
) {
    var isExpanded by remember { mutableStateOf(false) }

    val isAllowed = app.config.allow != 0
    val isExcluded = app.config.exclude == 1

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { if (!isAllowed) isExpanded = !isExpanded }
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIconImage(
                    packageInfo = app.packageInfo,
                    label = app.label,
                    modifier = Modifier.size(48.dp)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 10.dp)
                ) {
                    Text(
                        text = app.label,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface,
                        maxLines = 1
                    )
                    Text(
                        text = app.packageName,
                        style = MiuixTheme.textStyles.body2,
                        color = colorScheme.onSurfaceVariantActions,
                        maxLines = 1
                    )

                    if (showUserId) {
                        Text(
                            text = stringResource(R.string.su_user_uid, app.userId, app.uid),
                            style = MiuixTheme.textStyles.body2,
                            color = colorScheme.onSurfaceVariantSummary
                        )
                    }

                    Row {
                        if (isExcluded) {
                            LabelText(
                                label = stringResource(R.string.su_pkg_excluded_label),
                                modifier = Modifier.padding(top = 4.dp),
                                containerColor = colorScheme.tertiaryContainer,
                                contentColor = colorScheme.onTertiaryContainer
                            )
                        }
                        if (isAllowed && !showUserId) {
                            LabelText(
                                label = "UID: ${app.config.profile.uid}",
                                modifier = Modifier.padding(top = 4.dp),
                                containerColor = colorScheme.tertiaryContainer,
                                contentColor = colorScheme.onTertiaryContainer
                            )
                        }
                        if (isAllowed) {
                            val scontext = app.config.profile.scontext.ifEmpty {
                                stringResource(R.string.su_selinux_via_hook)
                            }
                            LabelText(
                                label = scontext,
                                modifier = Modifier.padding(top = 4.dp),
                                containerColor = colorScheme.secondaryContainer,
                                contentColor = colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                Switch(
                    checked = app.config.allow != 0,
                    onCheckedChange = { onToggleSu(it) }
                )
            }

            AnimatedVisibility(visible = isExpanded && !isAllowed) {
                Column {
                    Box(modifier = Modifier.size(8.dp))
                    SwitchPreference(
                        modifier = Modifier.fillMaxWidth(),
                        title = stringResource(R.string.su_pkg_excluded_setting_title),
                        summary = stringResource(R.string.su_pkg_excluded_setting_summary),
                        checked = isExcluded,
                        onCheckedChange = { onToggleExclude(it) }
                    )
                }
            }
        }
    }
}
