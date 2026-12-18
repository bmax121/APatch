package me.bmax.apatch.ui

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import me.bmax.apatch.ui.component.bottombar.BottomBarDestination
import me.bmax.apatch.ui.component.bottombar.ModuleCounts
import me.bmax.apatch.ui.component.bottombar.rememberAvailablePages
import me.bmax.apatch.ui.navigation.LocalNavigator
import me.bmax.apatch.ui.page.apm.APModuleScreen
import me.bmax.apatch.ui.page.home.HomeScreen
import me.bmax.apatch.ui.page.kpm.KPModuleScreen
import me.bmax.apatch.ui.page.settings.SettingScreen
import me.bmax.apatch.ui.page.superuser.SuperUserScreen
import me.bmax.apatch.util.ui.LocalSnackbarHost
import kotlin.math.abs

val LocalSelectedPage = compositionLocalOf { 0 }
val LocalModuleCounts = compositionLocalOf { ModuleCounts() }

@Composable
fun MainScreen() {
    val navigator = LocalNavigator.current
    val coroutineScope = rememberCoroutineScope()
    val availablePages = rememberAvailablePages()
    val snackBarHostState = LocalSnackbarHost.current

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { availablePages.size })
    val mainPagerState = remember {
        MainPagerState(pagerState = pagerState, coroutineScope = coroutineScope)
    }

    val moduleCounts = remember { ModuleCounts() }
    val settledPage by remember { derivedStateOf { mainPagerState.pagerState.settledPage } }
    val configuration = LocalConfiguration.current
    val portrait = configuration.orientation == Configuration.ORIENTATION_PORTRAIT

    LaunchedEffect(mainPagerState.pagerState) {
        navigator.bindPager { page -> mainPagerState.animateToPage(page) }
    }
    LaunchedEffect(mainPagerState) {
        snapshotFlow { mainPagerState.pagerState.currentPage }.collect { mainPagerState.syncPage() }
    }

    // keep the selected tab on the same page when the visible list changes
    val previousPages = remember { arrayOf(availablePages) }
    LaunchedEffect(availablePages) {
        val prev = previousPages[0]
        if (prev != availablePages) {
            val currentPage = mainPagerState.pagerState.currentPage
            if (currentPage < prev.size) {
                val destination = prev[currentPage]
                val newIndex = availablePages.indexOf(destination)
                if (newIndex != currentPage) {
                    mainPagerState.pagerState.scrollToPage(if (newIndex != -1) newIndex else 0)
                }
            }
            previousPages[0] = availablePages
        }
    }

    val hostContext = LocalContext.current
    BackHandler {
        if (mainPagerState.selectedPage != 0) {
            mainPagerState.animateToPage(0)
        } else {
            (hostContext as? MainActivity)?.finish() ?: navigator.navController.popBackStack()
        }
    }

    CompositionLocalProvider(
        LocalModuleCounts provides moduleCounts,
        LocalSelectedPage provides mainPagerState.selectedPage,
    ) {
        val focusManager = LocalFocusManager.current
        val clearFocusInteraction = remember { MutableInteractionSource() }

        val pagerContent = @Composable { innerPadding: PaddingValues ->
            HorizontalPager(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .clickable(
                        interactionSource = clearFocusInteraction,
                        indication = null,
                    ) { focusManager.clearFocus(force = true) },
                state = mainPagerState.pagerState,
                userScrollEnabled = availablePages.contains(BottomBarDestination.AModule),
            ) { pageIndex ->
                val isCurrentPage = pageIndex == settledPage
                val pageModifier = Modifier.fillMaxSize()

                when (availablePages[pageIndex]) {
                    BottomBarDestination.Home -> HomeScreen(
                        modifier = pageModifier,
                        bottomPadding = 0.dp,
                        isCurrentPage = isCurrentPage
                    )

                    BottomBarDestination.KModule -> KPModuleScreen(
                        modifier = pageModifier,
                        isCurrentPage = isCurrentPage
                    )

                    BottomBarDestination.SuperUser -> SuperUserScreen(
                        modifier = pageModifier,
                        bottomPadding = 0.dp,
                        isCurrentPage = isCurrentPage
                    )

                    BottomBarDestination.AModule -> APModuleScreen(
                        modifier = pageModifier,
                        bottomPadding = 0.dp,
                        isCurrentPage = isCurrentPage
                    )

                    BottomBarDestination.Settings -> SettingScreen(
                        modifier = pageModifier,
                        bottomPadding = 0.dp,
                        isCurrentPage = isCurrentPage
                    )
                }
            }
        }

        if (portrait) {
            Scaffold(
                bottomBar = {
                    BottomBar(
                        destinations = availablePages,
                        selectedPage = mainPagerState.selectedPage,
                        onSelectPage = mainPagerState::animateToPage,
                    )
                },
                snackbarHost = { SnackbarHost(snackBarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
            ) { innerPadding ->
                pagerContent(innerPadding)
            }
        } else {
            Scaffold(
                snackbarHost = { SnackbarHost(snackBarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
            ) { innerPadding ->
                Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    SideBar(
                        destinations = availablePages,
                        selectedPage = mainPagerState.selectedPage,
                        onSelectPage = mainPagerState::animateToPage,
                    )
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        pagerContent(PaddingValues(0.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomBar(
    destinations: List<BottomBarDestination>,
    selectedPage: Int,
    onSelectPage: (Int) -> Unit,
) {
    NavigationBar {
        destinations.forEachIndexed { index, destination ->
            val selected = selectedPage == index
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectPage(index) },
                icon = {
                    Icon(
                        imageVector = if (selected) destination.iconSelected else destination.iconNotSelected,
                        contentDescription = stringResource(destination.label)
                    )
                },
                label = { Text(stringResource(destination.label), maxLines = 1, softWrap = false) },
                alwaysShowLabel = false
            )
        }
    }
}

@Composable
private fun SideBar(
    destinations: List<BottomBarDestination>,
    selectedPage: Int,
    onSelectPage: (Int) -> Unit,
) {
    NavigationRail(containerColor = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxHeight(),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(
                8.dp,
                androidx.compose.ui.Alignment.CenterVertically
            )
        ) {
            destinations.forEachIndexed { index, destination ->
                val selected = selectedPage == index
                NavigationRailItem(
                    selected = selected,
                    onClick = { onSelectPage(index) },
                    icon = {
                        Icon(
                            imageVector = if (selected) destination.iconSelected else destination.iconNotSelected,
                            contentDescription = stringResource(destination.label)
                        )
                    },
                    label = { Text(stringResource(destination.label)) },
                    alwaysShowLabel = false
                )
            }
        }
    }
}

@Stable
class MainPagerState(
    val pagerState: PagerState,
    private val coroutineScope: CoroutineScope,
) {
    var selectedPage by mutableIntStateOf(pagerState.currentPage)
        private set

    var isNavigating by mutableStateOf(false)
        private set

    private var navJob: Job? = null

    fun animateToPage(targetIndex: Int) {
        if (targetIndex == selectedPage) return
        navJob?.cancel()
        selectedPage = targetIndex
        isNavigating = true

        navJob = coroutineScope.launch {
            val myJob = coroutineContext.job
            try {
                pagerState.scroll(MutatePriority.UserInput) {
                    val distance = abs(targetIndex - pagerState.currentPage).coerceAtLeast(2)
                    val duration = 100 * distance + 100
                    val layoutInfo = pagerState.layoutInfo
                    val pageSize = layoutInfo.pageSize + layoutInfo.pageSpacing
                    val currentDistanceInPages =
                        targetIndex - pagerState.currentPage - pagerState.currentPageOffsetFraction
                    val scrollPixels = currentDistanceInPages * pageSize

                    var previousValue = 0f
                    animate(
                        initialValue = 0f,
                        targetValue = scrollPixels,
                        animationSpec = tween(easing = EaseInOut, durationMillis = duration),
                    ) { currentValue, _ ->
                        previousValue += scrollBy(currentValue - previousValue)
                    }
                }
                if (pagerState.currentPage != targetIndex) {
                    pagerState.scrollToPage(targetIndex)
                }
            } finally {
                if (navJob == myJob) {
                    isNavigating = false
                    if (pagerState.currentPage != targetIndex) {
                        selectedPage = pagerState.currentPage
                    }
                }
            }
        }
    }

    fun syncPage() {
        if (!isNavigating && selectedPage != pagerState.currentPage) {
            selectedPage = pagerState.currentPage
        }
    }
}
