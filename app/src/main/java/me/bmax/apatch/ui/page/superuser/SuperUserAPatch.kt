package me.bmax.apatch.ui.page.superuser

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import me.bmax.apatch.R
import me.bmax.apatch.data.AppInfo
import me.bmax.apatch.ui.component.APDivider
import me.bmax.apatch.ui.component.APDropdownMenu
import me.bmax.apatch.ui.component.APDropdownMenuItem
import me.bmax.apatch.ui.component.APIcon
import me.bmax.apatch.ui.component.APIconButton
import me.bmax.apatch.ui.component.APPullToRefreshBox
import me.bmax.apatch.ui.component.APScaffold
import me.bmax.apatch.ui.component.APSurface
import me.bmax.apatch.ui.component.APSwitch
import me.bmax.apatch.ui.component.APText
import me.bmax.apatch.ui.component.AppIconImage
import me.bmax.apatch.ui.component.ScrollToTopOnChange
import me.bmax.apatch.ui.component.SearchAppBar
import me.bmax.apatch.ui.component.labeltext.LabelText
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
        val appCount = uiState.filteredApps.size
        APPullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = { viewModel.fetchAppList() },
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
                )
            ) {
                if (uiState.filteredApps.isNotEmpty()) {
                    itemsIndexed(
                        items = uiState.filteredApps,
                        key = { _, app -> app.packageName + app.uid }
                    ) { index, app ->
                        AppItemAPatch(
                            app = app,
                            shape = segmentedShape(index, appCount),
                            topPadding = if (index == 0) {
                                0.dp
                            } else {
                                4.dp
                            },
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

private fun segmentedShape(index: Int, count: Int): Shape {
    val top = if (index == 0) 16.dp else 5.dp
    val bottom = if (index == count - 1) 16.dp else 5.dp
    return RoundedCornerShape(
        topStart = top,
        topEnd = top,
        bottomStart = bottom,
        bottomEnd = bottom
    )
}

@Composable
private fun AppItemAPatch(
    app: AppInfo,
    shape: Shape,
    topPadding: Dp,
    onToggleSu: (Boolean) -> Unit,
    onToggleExclude: (Boolean) -> Unit
) {
    var isExpanded by remember { mutableStateOf(false) }
    val isAllowed = app.config.allow != 0
    val isExcluded = app.config.exclude == 1

    APSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = topPadding),
        shape = shape,
        color = APatchTheme.colors.surface
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { if (!isAllowed) isExpanded = !isExpanded }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppIconImage(
                    packageInfo = app.packageInfo,
                    label = app.label,
                    modifier = Modifier.size(48.dp)
                )

                Spacer(Modifier.width(12.dp))

                Column(Modifier.weight(1f)) {
                    APText(
                        app.label,
                        style = APatchTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    APText(
                        app.packageName,
                        style = APatchTheme.typography.bodyMedium,
                        color = APatchTheme.colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row {
                        if (isExcluded) {
                            LabelText(
                                label = stringResource(R.string.su_pkg_excluded_label),
                                modifier = Modifier.padding(top = 4.dp),
                                containerColor = APatchTheme.colors.accentSubtle,
                                contentColor = APatchTheme.colors.accent
                            )
                        }
                        if (isAllowed) {
                            LabelText(
                                label = "UID: ${app.config.profile.uid}",
                                modifier = Modifier.padding(top = 4.dp),
                                containerColor = APatchTheme.colors.accentSubtle,
                                contentColor = APatchTheme.colors.accent
                            )
                            LabelText(
                                label = app.config.profile.scontext.ifEmpty { stringResource(R.string.su_selinux_via_hook) },
                                modifier = Modifier.padding(top = 4.dp),
                                containerColor = APatchTheme.colors.surfaceVariant,
                                contentColor = APatchTheme.colors.textPrimary
                            )
                        }
                    }
                }
                APSwitch(
                    checked = isAllowed,
                    onCheckedChange = onToggleSu,
                )
            }

            AnimatedVisibility(visible = isExpanded && !isAllowed) {
                APSurface(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    color = APatchTheme.colors.surfaceVariant,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onToggleExclude(!isExcluded) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            APText(
                                stringResource(R.string.su_pkg_excluded_setting_title),
                                style = APatchTheme.typography.titleMedium
                            )
                            APText(
                                stringResource(R.string.su_pkg_excluded_setting_summary),
                                style = APatchTheme.typography.bodyMedium,
                                color = APatchTheme.colors.textSecondary
                            )
                        }
                        APSwitch(
                            checked = isExcluded,
                            onCheckedChange = onToggleExclude,
                        )
                    }
                }
            }
        }
    }
}
