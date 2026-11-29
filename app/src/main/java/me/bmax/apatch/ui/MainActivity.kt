package me.bmax.apatch.ui

import android.content.res.Configuration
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
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil3.ImageLoader
import coil3.SingletonImageLoader
import com.ramcosta.composedestinations.DestinationsNavHost
import com.ramcosta.composedestinations.animations.NavHostAnimatedDestinationStyle
import com.ramcosta.composedestinations.generated.NavGraphs
import com.ramcosta.composedestinations.rememberNavHostEngine
import com.ramcosta.composedestinations.utils.isRouteOnBackStackAsState
import com.ramcosta.composedestinations.utils.rememberDestinationsNavigator
import me.bmax.apatch.APApplication
import me.bmax.apatch.ui.component.APIcon
import me.bmax.apatch.ui.component.APSnackbarHostState
import me.bmax.apatch.ui.component.APText
import me.bmax.apatch.ui.screen.BottomBarDestination
import me.bmax.apatch.ui.theme.APatchTheme
import me.bmax.apatch.ui.viewmodel.SuperUserViewModel
import me.bmax.apatch.util.ui.LocalAPBottomBarPadding
import me.bmax.apatch.util.ui.LocalSnackbarHost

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
                val configuration = LocalConfiguration.current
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
                val showFloatingDock = configuration.orientation == Configuration.ORIENTATION_PORTRAIT &&
                    (currentRoute == null || currentRoute in bottomBarRoutes)

                val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                val dockClearance = if (showFloatingDock) 76.dp + navBottomInset else 0.dp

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

                CompositionLocalProvider(
                    LocalSnackbarHost provides snackBarHostState,
                    LocalAPBottomBarPadding provides dockClearance,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colors.background)
                    ) {
                        if (configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal))
                            ) {
                                SideBar(
                                    navController = navController,
                                    modifier = Modifier
                                        .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Vertical))
                                        .padding(start = 12.dp, top = 12.dp, bottom = 12.dp),
                                    visibleDestinations = visibleDestinations
                                )
                                DestinationsNavHost(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    navGraph = NavGraphs.root,
                                    navController = navController,
                                    engine = rememberNavHostEngine(navHostContentAlignment = Alignment.TopCenter),
                                    defaultTransitions = defaultTransitions
                                )
                            }
                        } else {
                            DestinationsNavHost(
                                modifier = Modifier.fillMaxSize(),
                                navGraph = NavGraphs.root,
                                navController = navController,
                                engine = rememberNavHostEngine(navHostContentAlignment = Alignment.TopCenter),
                                defaultTransitions = defaultTransitions
                            )

                            AnimatedVisibility(
                                visible = showFloatingDock,
                                enter = fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                                    slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it },
                                exit = fadeOut(tween(200, easing = FastOutSlowInEasing)) +
                                    slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { it },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .windowInsetsPadding(
                                        WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                                    )
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                            ) {
                                FloatingDockBar(navController, visibleDestinations)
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
private fun FloatingDockBar(
    navController: NavHostController,
    visibleDestinations: Set<BottomBarDestination>,
) {
    val navigator = navController.rememberDestinationsNavigator()
    val colors = APatchTheme.colors
    val dockShape = RoundedCornerShape(24.dp)
    val itemShape = RoundedCornerShape(18.dp)

    Crossfade(
        targetState = visibleDestinations,
        label = "FloatingDockCrossfade",
    ) { destinations ->
        Layout(
            modifier = Modifier
                .widthIn(max = 500.dp)
                .fillMaxWidth()
                .height(62.dp)
                .shadow(
                    elevation = if (colors.isDark) 18.dp else 12.dp,
                    shape = dockShape,
                    ambientColor = colors.scrim,
                    spotColor = colors.scrim,
                )
                .clip(dockShape)
                .background(colors.surfaceDock, dockShape)
                .border(1.dp, colors.borderStrong, dockShape)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            content = {
                destinations.forEach { destination ->
                    val selected by navController.isRouteOnBackStackAsState(destination.direction)
                    val interactionSource = remember { MutableInteractionSource() }
                    val bgColor by animateColorAsState(
                        targetValue = if (selected) colors.accentSubtle else Color.Transparent,
                        animationSpec = tween(260, easing = FastOutSlowInEasing),
                        label = "dockItemBg",
                    )
                    val borderColor by animateColorAsState(
                        targetValue = if (selected) colors.accentBorder else Color.Transparent,
                        animationSpec = tween(260, easing = FastOutSlowInEasing),
                        label = "dockItemBorder",
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (selected) colors.accent else colors.textSecondary,
                        animationSpec = tween(240, easing = FastOutSlowInEasing),
                        label = "dockItemTint",
                    )
                    val scale by animateFloatAsState(
                        targetValue = if (selected) 1.05f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                        label = "dockItemScale",
                    )
                    val horizontalPadding by animateDpAsState(
                        targetValue = if (selected) 14.dp else 12.dp,
                        animationSpec = tween(260, easing = FastOutSlowInEasing),
                        label = "dockItemPad",
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxHeight()
                            .clip(itemShape)
                            .background(bgColor, itemShape)
                            .border(1.dp, borderColor, itemShape)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = {
                                    if (selected) {
                                        navigator.popBackStack(destination.direction, false)
                                    }
                                    navigator.navigate(destination.direction) {
                                        popUpTo(NavGraphs.root) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                            .padding(horizontal = horizontalPadding),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Crossfade(
                            targetState = selected,
                            animationSpec = tween(200),
                            label = "dockIconCrossfade",
                        ) { isSelected ->
                            APIcon(
                                imageVector = if (isSelected) destination.iconSelected else destination.iconNotSelected,
                                contentDescription = stringResource(destination.label),
                                tint = iconTint,
                                modifier = Modifier
                                    .size(21.dp)
                                    .scale(scale),
                            )
                        }
                        AnimatedVisibility(
                            visible = selected,
                            enter = expandHorizontally(
                                animationSpec = tween(260, easing = FastOutSlowInEasing),
                                expandFrom = Alignment.Start,
                            ) + fadeIn(tween(220, delayMillis = 40, easing = FastOutSlowInEasing)),
                            exit = shrinkHorizontally(
                                animationSpec = tween(260, easing = FastOutSlowInEasing),
                                shrinkTowards = Alignment.Start,
                            ) + fadeOut(tween(180, easing = FastOutSlowInEasing)),
                        ) {
                            Row {
                                Spacer(Modifier.width(7.dp))
                                APText(
                                    text = stringResource(destination.label),
                                    style = APatchTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.accent,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            },
        ) { measurables, constraints ->
            val count = measurables.size.coerceAtLeast(1)
            val maxTotalWidth = constraints.maxWidth
            val itemHeight = constraints.maxHeight
            val maxSingleWidth = (maxTotalWidth * 0.48f).toInt().coerceAtLeast(1)
            val placeables = measurables.map {
                it.measure(
                    Constraints(
                        minWidth = 0,
                        maxWidth = maxSingleWidth,
                        minHeight = itemHeight,
                        maxHeight = itemHeight,
                    )
                )
            }
            val totalUsed = placeables.sumOf { it.width }
            val leftover = (maxTotalWidth - totalUsed).coerceAtLeast(0)
            val gap = leftover.toFloat() / count
            layout(maxTotalWidth, itemHeight) {
                var x = gap / 2f
                placeables.forEach { placeable ->
                    placeable.placeRelative(x.toInt(), 0)
                    x += placeable.width + gap
                }
            }
        }
    }
}

@Composable
private fun SideBar(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    visibleDestinations: Set<BottomBarDestination>,
) {
    val navigator = navController.rememberDestinationsNavigator()
    val colors = APatchTheme.colors
    val railShape = RoundedCornerShape(22.dp)

    Crossfade(
        targetState = visibleDestinations,
        label = "SideBarStateCrossfade",
        modifier = modifier,
    ) { destinations ->
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .width(72.dp)
                .shadow(10.dp, railShape, ambientColor = colors.scrim, spotColor = colors.scrim)
                .clip(railShape)
                .background(colors.surfaceDock, railShape)
                .border(1.dp, colors.borderStrong, railShape)
                .padding(vertical = 12.dp, horizontal = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            destinations.forEach { destination ->
                val selected by navController.isRouteOnBackStackAsState(destination.direction)
                val bgColor by animateColorAsState(
                    targetValue = if (selected) colors.accentSubtle else Color.Transparent,
                    animationSpec = tween(240, easing = FastOutSlowInEasing),
                    label = "railBg",
                )
                val borderColor by animateColorAsState(
                    targetValue = if (selected) colors.accentBorder else Color.Transparent,
                    animationSpec = tween(240, easing = FastOutSlowInEasing),
                    label = "railBorder",
                )
                val tint by animateColorAsState(
                    targetValue = if (selected) colors.accent else colors.textSecondary,
                    animationSpec = tween(240, easing = FastOutSlowInEasing),
                    label = "railTint",
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(bgColor)
                        .border(1.dp, borderColor, RoundedCornerShape(16.dp))
                        .clickable {
                            if (selected) {
                                navigator.popBackStack(destination.direction, false)
                            }
                            navigator.navigate(destination.direction) {
                                popUpTo(NavGraphs.root) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    APIcon(
                        imageVector = if (selected) destination.iconSelected else destination.iconNotSelected,
                        contentDescription = stringResource(destination.label),
                        tint = tint,
                        modifier = Modifier.size(21.dp),
                    )
                    APText(
                        text = stringResource(destination.label),
                        style = APatchTheme.typography.labelSmall,
                        color = tint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
