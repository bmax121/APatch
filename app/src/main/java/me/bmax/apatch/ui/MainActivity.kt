package me.bmax.apatch.ui

import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil3.ImageLoader
import coil3.SingletonImageLoader
import com.ramcosta.composedestinations.DestinationsNavHost
import com.ramcosta.composedestinations.animations.NavHostAnimatedDestinationStyle
import com.ramcosta.composedestinations.generated.NavGraphs
import com.ramcosta.composedestinations.generated.destinations.HomeScreenDestination
import com.ramcosta.composedestinations.rememberNavHostEngine
import com.ramcosta.composedestinations.utils.rememberDestinationsNavigator
import kotlinx.coroutines.delay
import me.bmax.apatch.APApplication
import me.bmax.apatch.ui.component.APIcon
import me.bmax.apatch.ui.component.APSnackbarHostState
import me.bmax.apatch.ui.component.APText
import me.bmax.apatch.ui.screen.BottomBarDestination
import me.bmax.apatch.ui.theme.APatchTheme
import me.bmax.apatch.ui.viewmodel.SuperUserViewModel
import me.bmax.apatch.util.ui.LocalAPBottomBarPadding
import me.bmax.apatch.util.ui.LocalAPBottomBarVisible
import me.bmax.apatch.util.ui.LocalSnackbarHost
import kotlin.math.abs

class MainActivity : AppCompatActivity() {

    private var isLoading = true

    override fun onCreate(savedInstanceState: Bundle?) {

        installSplashScreen().setKeepOnScreenCondition { isLoading }

        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        super.onCreate(savedInstanceState)

        setContent {
            APatchTheme {
                val colors = APatchTheme.colors
                val navController = rememberNavController()
                val snackBarHostState = remember { APSnackbarHostState() }
                val bottomBarRoutes = remember {
                    BottomBarDestination.entries.map { it.direction.route }.toSet()
                }
                val state by APApplication.apStateLiveData.observeAsState(APApplication.State.UNKNOWN_STATE)
                val kPatchReady = state != APApplication.State.UNKNOWN_STATE
                val aPatchReady = state == APApplication.State.ANDROIDPATCH_INSTALLED
                val visibleDestinations = remember(state) {
                    BottomBarDestination.entries.filter { destination ->
                        !(destination.kPatchRequired && !kPatchReady) && !(destination.aPatchRequired && !aPatchReady)
                    }.toSet()
                }

                val currentBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = currentBackStackEntry?.destination?.route
                val isMainPage = currentRoute == null || currentRoute in bottomBarRoutes
                var dockVisible by remember(currentRoute) { mutableStateOf(true) }
                var touching by remember(currentRoute) { mutableStateOf(false) }
                var resumed by remember { mutableStateOf(false) }
                LifecycleResumeEffect(currentRoute) {
                    dockVisible = true
                    resumed = true
                    onPauseOrDispose { resumed = false }
                }
                val showBottomBar = isMainPage && dockVisible
                LaunchedEffect(currentRoute, showBottomBar, resumed, touching) {
                    if (showBottomBar && resumed && !touching) {
                        delay(5_000)
                        dockVisible = false
                    }
                }
                val navigator = navController.rememberDestinationsNavigator()

                val defaultTransitions = object : NavHostAnimatedDestinationStyle() {
                    override val enterTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition =
                        {
                            if (targetState.destination.route !in bottomBarRoutes) {
                                slideInHorizontally(tween(260)) { it / 3 } + fadeIn(tween(220))
                            } else {
                                fadeIn(animationSpec = tween(220))
                            }
                        }

                    override val exitTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition =
                        {
                            if (initialState.destination.route in bottomBarRoutes && targetState.destination.route !in bottomBarRoutes) {
                                slideOutHorizontally(tween(260)) { -it / 6 } + fadeOut(tween(180))
                            } else {
                                fadeOut(animationSpec = tween(200))
                            }
                        }

                    override val popEnterTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition =
                        {
                            if (targetState.destination.route in bottomBarRoutes) {
                                slideInHorizontally(tween(240)) { -it / 6 } + fadeIn(tween(200))
                            } else {
                                fadeIn(animationSpec = tween(220))
                            }
                        }

                    override val popExitTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition =
                        {
                            if (initialState.destination.route !in bottomBarRoutes) {
                                scaleOut(targetScale = 0.94f, animationSpec = tween(220)) + fadeOut(tween(180))
                            } else {
                                fadeOut(animationSpec = tween(200))
                            }
                        }
                }

                LaunchedEffect(Unit) {
                    if (SuperUserViewModel.apps.isEmpty()) {
                        SuperUserViewModel().fetchAppList()
                    }
                }

                val density = LocalDensity.current
                var dockHeight by remember { mutableStateOf(0.dp) }
                CompositionLocalProvider(
                    LocalSnackbarHost provides snackBarHostState,
                    LocalAPBottomBarPadding provides if (isMainPage) dockHeight else 0.dp,
                    LocalAPBottomBarVisible provides showBottomBar,
                ) {
                    val navigationInsets = WindowInsets.navigationBars.union(WindowInsets.displayCutout)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colors.background)
                            .windowInsetsPadding(navigationInsets.only(WindowInsetsSides.Horizontal))
                            .pointerInput(currentRoute) {
                                if (!isMainPage) return@pointerInput
                                val threshold = 24.dp.toPx()
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                    touching = true
                                    try {
                                        var origin = down.position
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            val pointer = event.changes.firstOrNull { it.id == down.id } ?: break
                                            if (!pointer.pressed) break
                                            val delta = pointer.position - origin
                                            if (abs(delta.y) >= threshold && abs(delta.y) > abs(delta.x)) {
                                                dockVisible = delta.y > 0
                                                origin = pointer.position
                                            }
                                        }
                                    } finally {
                                        touching = false
                                    }
                                }
                            },
                    ) {
                        val selectedRoute = currentRoute ?: HomeScreenDestination.route
                        val onDestinationClick: (BottomBarDestination) -> Unit = { destination ->
                            if (selectedRoute == destination.direction.route) {
                                navigator.popBackStack(destination.direction, false)
                            }
                            navigator.navigate(destination.direction) {
                                popUpTo(NavGraphs.root) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }

                        DestinationsNavHost(
                            modifier = Modifier.fillMaxSize(),
                            navGraph = NavGraphs.root,
                            navController = navController,
                            engine = rememberNavHostEngine(navHostContentAlignment = Alignment.TopCenter),
                            defaultTransitions = defaultTransitions,
                        )

                        AnimatedVisibility(
                            visible = showBottomBar,
                            modifier = Modifier.align(Alignment.BottomCenter)
                                .windowInsetsPadding(navigationInsets.only(WindowInsetsSides.Bottom)),
                            enter = slideInVertically(tween(250)) { it } + fadeIn(tween(210)),
                            exit = slideOutVertically(tween(210)) { it } + fadeOut(tween(170)),
                        ) {
                            val dockInset = 6.dp
                            val dockRadius = 24.dp
                            val dockShape = RoundedCornerShape(dockRadius)
                            val itemShape = RoundedCornerShape(dockRadius - dockInset)
                            val showAllLabels = visibleDestinations.size == 2
                            val dockWidth by animateDpAsState(
                                if (showAllLabels) 196.dp else 364.dp,
                                animationSpec = tween(250, easing = FastOutSlowInEasing),
                                label = "dockWidth",
                            )
                            Row(
                                modifier = Modifier
                                    .onSizeChanged { dockHeight = with(density) { it.height.toDp() } }
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                                    .widthIn(max = dockWidth)
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                                    .shadow(6.dp, dockShape, ambientColor = colors.scrim, spotColor = colors.scrim)
                                    .clip(dockShape)
                                    .background(colors.surfaceDock)
                                    .border(1.dp, colors.border, dockShape)
                                    .padding(dockInset)
                                    .selectableGroup(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                visibleDestinations.forEach { destination ->
                                    DockNavigationItem(
                                        destination,
                                        selected = selectedRoute == destination.direction.route,
                                        showAllLabels = showAllLabels,
                                        shape = itemShape,
                                    ) { onDestinationClick(destination) }
                                }
                            }
                        }
                    }
                }
            }
        }

        SingletonImageLoader.setSafe(
            SingletonImageLoader.Factory { context ->
                ImageLoader.Builder(context)
                    .components {
                        add(AppIconKeyer())
                        add(AppIconFetcher.Factory(context))
                    }
                    .build()
            }
        )

        isLoading = false
    }
}

@Composable
private fun RowScope.DockNavigationItem(
    destination: BottomBarDestination,
    selected: Boolean,
    showAllLabels: Boolean,
    shape: Shape,
    onClick: () -> Unit,
) {
    val colors = APatchTheme.colors
    val showLabel = showAllLabels || selected
    val label = stringResource(destination.label)
    val weight by animateFloatAsState(
        if (selected && !showAllLabels) 1.85f else 1f,
        animationSpec = tween(250, easing = FastOutSlowInEasing),
        label = "dockItemWidth",
    )
    val selectedBackground by animateColorAsState(
        if (selected) colors.accentSubtle else Color.Transparent,
        label = "dockItemBackground",
    )
    val iconTint by animateColorAsState(
        if (selected) colors.accent else colors.textSecondary,
        label = "dockItemTint",
    )
    val labelColor by animateColorAsState(
        if (selected) colors.textPrimary else colors.textSecondary,
        label = "dockLabelColor",
    )
    Row(
        modifier = Modifier
            .weight(weight)
            .fillMaxHeight()
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(selectedBackground)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .semantics { contentDescription = label }
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Crossfade(selected, Modifier.size(20.dp), animationSpec = tween(190), label = "dockIcon") { active ->
            APIcon(
                imageVector = if (active) destination.iconSelected else destination.iconNotSelected,
                contentDescription = null,
                tint = iconTint,
            )
        }
        AnimatedVisibility(
            visible = showLabel,
            enter = expandHorizontally(tween(250), expandFrom = Alignment.Start) + fadeIn(tween(170, 60)),
            exit = shrinkHorizontally(tween(230), shrinkTowards = Alignment.Start) + fadeOut(tween(150)),
        ) {
            APText(
                text = label,
                modifier = Modifier.padding(start = 4.dp).clearAndSetSemantics {},
                style = APatchTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
