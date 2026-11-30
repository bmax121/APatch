package me.bmax.apatch.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import kotlinx.coroutines.launch
import me.bmax.apatch.R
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
import me.bmax.apatch.ui.component.SearchAppBar
import me.bmax.apatch.ui.component.SwitchItem
import me.bmax.apatch.ui.theme.APatchTheme
import me.bmax.apatch.ui.viewmodel.SuperUserViewModel

@Destination<RootGraph>
@Composable
fun SuperUserScreen() {
    val viewModel = viewModel<SuperUserViewModel>()
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val refresh: () -> Unit = {
        if (!viewModel.isRefreshing) {
            scope.launch {
                viewModel.fetchAppList()
                listState.scrollToItem(0)
            }
        }
    }

    LaunchedEffect(Unit) {
        if (viewModel.appList.isEmpty()) {
            viewModel.fetchAppList()
        }
    }

    APScaffold(
        topBar = {
            SearchAppBar(
                searchText = viewModel.search,
                onSearchTextChange = { viewModel.search = it },
                searchBarPlaceHolderText = stringResource(R.string.search_apps),
                dropdownContent = {
                    var showDropdown by remember { mutableStateOf(false) }

                    Box {
                        APIconButton(
                            onClick = { showDropdown = true },
                            size = 44.dp,
                            shape = RoundedCornerShape(15.dp),
                        ) {
                            APIcon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = stringResource(id = R.string.settings),
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        APDropdownMenu(
                            expanded = showDropdown,
                            onDismissRequest = { showDropdown = false },
                            anchorHeight = 44.dp,
                        ) {
                            APDropdownMenuItem(
                                text = stringResource(R.string.su_refresh),
                                icon = Icons.Rounded.Refresh,
                                onClick = {
                                    showDropdown = false
                                    refresh()
                                },
                            )

                            APDropdownMenuItem(
                                text = if (viewModel.showSystemApps) {
                                    stringResource(R.string.su_hide_system_apps)
                                } else {
                                    stringResource(R.string.su_show_system_apps)
                                },
                                icon = if (viewModel.showSystemApps) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                onClick = {
                                    viewModel.showSystemApps = !viewModel.showSystemApps
                                    showDropdown = false
                                },
                            )
                        }
                    }
                }
            )
        },
    ) { innerPadding ->
        APPullToRefreshBox(
            modifier = Modifier.fillMaxSize().padding(top = innerPadding.calculateTopPadding()),
            onRefresh = refresh,
            isRefreshing = viewModel.isRefreshing,
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = innerPadding.calculateBottomPadding() + 20.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(viewModel.appList, key = { it.packageName + it.uid }) { app ->
                    AppItem(app, viewModel)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppItem(
    app: SuperUserViewModel.AppInfo,
    viewModel: SuperUserViewModel,
) {
    val colors = APatchTheme.colors
    val config = app.config
    var showEditProfile by remember { mutableStateOf(false) }
    val rootGranted = config.allow != 0
    val excluded = config.exclude == 1
    APCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = if (rootGranted) null else ({ showEditProfile = !showEditProfile }),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current).data(app.packageInfo)
                    .crossfade(true).build(),
                contentDescription = null,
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

                if (excluded || rootGranted) {
                    Spacer(Modifier.height(2.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (excluded) {
                            APBadge(
                                text = stringResource(id = R.string.su_pkg_excluded_label),
                                containerColor = colors.warningSubtle,
                                contentColor = colors.warning,
                            )
                        }
                        if (rootGranted) {
                            APBadge(
                                text = "UID ${config.profile.uid} → ${config.profile.toUid}",
                                containerColor = colors.accentSubtle,
                                contentColor = colors.accent,
                            )
                            APBadge(
                                text = if (config.profile.scontext.isNotEmpty()) {
                                    config.profile.scontext
                                } else {
                                    stringResource(id = R.string.su_selinux_via_hook)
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
                checked = rootGranted,
                onCheckedChange = { viewModel.setRootGranted(app, it) },
            )
        }

        AnimatedVisibility(
            visible = showEditProfile && !rootGranted,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Column {
                APDivider(modifier = Modifier.padding(horizontal = 16.dp))
                SwitchItem(
                    icon = Icons.Rounded.Security,
                    title = stringResource(id = R.string.su_pkg_excluded_setting_title),
                    summary = stringResource(id = R.string.su_pkg_excluded_setting_summary),
                    checked = excluded,
                    onCheckedChange = { viewModel.setExcluded(app, it) },
                )
            }
        }
    }
}
