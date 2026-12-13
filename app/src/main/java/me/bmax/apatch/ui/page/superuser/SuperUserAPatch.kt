package me.bmax.apatch.ui.page.superuser

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import me.bmax.apatch.R
import me.bmax.apatch.data.AppInfo
import me.bmax.apatch.ui.component.APBadge
import me.bmax.apatch.ui.component.APCard
import me.bmax.apatch.ui.component.APDivider
import me.bmax.apatch.ui.component.APDropdownMenu
import me.bmax.apatch.ui.component.APDropdownMenuItem
import me.bmax.apatch.ui.component.APIcon
import me.bmax.apatch.ui.component.APIconButton
import me.bmax.apatch.ui.component.APPullToRefreshBox
import me.bmax.apatch.ui.component.APScaffold
import me.bmax.apatch.ui.component.APSwitch
import me.bmax.apatch.ui.component.APText
import me.bmax.apatch.ui.component.AppIconImage
import me.bmax.apatch.ui.component.ScrollToTopOnChange
import me.bmax.apatch.ui.component.SwitchItem
import me.bmax.apatch.ui.component.SearchAppBar
import me.bmax.apatch.ui.theme.LocalEnableBlur
import me.bmax.apatch.ui.theme.apatch.APatchTheme

@Composable
fun SuperUserScreenAPatch(
    modifier: Modifier = Modifier,
    isCurrentPage: Boolean = true,
    viewModel: SuperUserViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()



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


    APScaffold(
        modifier = modifier,
        topBar = {
            SearchAppBar(
                searchText = uiState.search,
                onSearchTextChange = viewModel::updateSearch,
                dropdownContent = { SortDropdown(viewModel) },
                searchBarPlaceHolderText = stringResource(R.string.search_apps),
            )
        },
    ) { paddingValues ->
        APPullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = {
                viewModel.fetchAppList()
                listState.requestScrollToItem(0)
            },
            modifier = Modifier.fillMaxSize(),
            topPaddingDp = paddingValues.calculateTopPadding(),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize(),
                contentPadding = PaddingValues(
                    top = paddingValues.calculateTopPadding() + 16.dp,
                    bottom = paddingValues.calculateBottomPadding() + 24.dp,
                    start = 16.dp,
                    end = 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (uiState.filteredApps.isNotEmpty()) {
                    items(
                        items = uiState.filteredApps,
                        key = { it.orderKey }
                    ) { app ->
                        AppItemAPatch(
                            app = app,
                            showUserId = uiState.showUserId,
                            onToggleSu = { granted ->
                                viewModel.toggleSu(app, granted)
                            },
                            onToggleExclude = { excluded ->
                                viewModel.toggleExclude(app, excluded)
                            }
                        )
                    }
                } else if (uiState.error != null) {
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
            }
        }
    }
}

@Composable
private fun SortDropdown(
    viewModel: SuperUserViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var expanded by remember { mutableStateOf(false) }
    Box {
        APIconButton(onClick = { expanded = true }) {
            APIcon(
                Icons.AutoMirrored.Filled.Sort,
                stringResource(R.string.apm_sort)
            )
        }
        APDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            APDropdownMenuItem(
                text = stringResource(R.string.su_show_system_apps),
                icon = if (uiState.showSystemApps) Icons.Filled.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                onClick = {
                    viewModel.toggleSystemApps()
                    expanded = false
                },
            )
            APDivider()
            SortBy.entries.forEach { sortBy ->
                APDropdownMenuItem(
                    text = stringResource(when (sortBy) {
                        SortBy.NAME -> R.string.su_sort_name
                        SortBy.PACKAGE_NAME -> R.string.su_sort_package
                        SortBy.INSTALL_TIME -> R.string.su_sort_install_time
                    }),
                    icon = if (uiState.sortBy == sortBy) Icons.Filled.RadioButtonChecked else Icons.Outlined.RadioButtonUnchecked,
                    onClick = {
                        viewModel.updateSort(sortBy)
                        expanded = false
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppItemAPatch(
    app: AppInfo,
    showUserId: Boolean,
    onToggleSu: (Boolean) -> Unit,
    onToggleExclude: (Boolean) -> Unit
) {
    val colors = APatchTheme.colors
    var isExpanded by remember { mutableStateOf(false) }
    val isAllowed = app.config.allow != 0
    val isExcluded = app.config.exclude == 1

    APCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = if (isAllowed) null else ({ isExpanded = !isExpanded }),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIconImage(
                packageInfo = app.packageInfo,
                label = app.label,
                modifier = Modifier.size(44.dp),
            )

            Spacer(Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                APText(
                    text = app.label,
                    style = APatchTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                APText(
                    text = app.packageName,
                    style = APatchTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                if (showUserId) {
                    val identity = stringResource(R.string.su_user_uid, app.userId, app.uid)
                    APText(
                        text = if (isAllowed) "$identity → ${app.config.profile.toUid}" else identity,
                        style = APatchTheme.typography.bodySmall,
                        color = if (isAllowed) colors.accent else colors.textSecondary,
                    )
                }

                if (isExcluded || isAllowed) {
                    Spacer(Modifier.height(2.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (isExcluded) {
                            APBadge(
                                text = stringResource(R.string.su_pkg_excluded_label),
                                containerColor = colors.warningSubtle,
                                contentColor = colors.warning,
                            )
                        }
                        if (isAllowed && !showUserId) {
                            APBadge(
                                text = "UID ${app.config.profile.uid} → ${app.config.profile.toUid}",
                                containerColor = colors.accentSubtle,
                                contentColor = colors.accent,
                            )
                        }
                        if (isAllowed) {
                            APBadge(
                                text = app.config.profile.scontext.ifEmpty {
                                    stringResource(R.string.su_selinux_via_hook)
                                },
                                containerColor = colors.surfaceVariant,
                                contentColor = colors.textSecondary,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.width(12.dp))

            APSwitch(
                checked = isAllowed,
                onCheckedChange = onToggleSu,
            )
        }

        AnimatedVisibility(
            visible = isExpanded && !isAllowed,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Column {
                APDivider(modifier = Modifier.padding(horizontal = 16.dp))
                SwitchItem(
                    icon = Icons.Rounded.Security,
                    title = stringResource(R.string.su_pkg_excluded_setting_title),
                    summary = stringResource(R.string.su_pkg_excluded_setting_summary),
                    checked = isExcluded,
                    onCheckedChange = onToggleExclude,
                )
            }
        }
    }
}
