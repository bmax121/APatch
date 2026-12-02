package me.bmax.apatch.ui.component.bottombar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlin.math.abs
import kotlinx.coroutines.delay
import me.bmax.apatch.ui.component.APIcon
import me.bmax.apatch.ui.component.APText
import me.bmax.apatch.ui.component.APSnackbarHost
import me.bmax.apatch.ui.component.APSnackbarHostState
import me.bmax.apatch.ui.theme.apatch.APatchTheme
import me.bmax.apatch.ui.theme.blurEffect
import me.bmax.apatch.util.ui.LocalAPBottomBarPadding
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import me.bmax.apatch.util.ui.LocalAPBottomBarVisible

@Composable
internal fun APatchDockLayout(
    destinations: List<BottomBarDestination>,
    selectedPage: Int,
    onSelectPage: (Int) -> Unit,
    snackbarHostState: APSnackbarHostState,
    backdrop: LayerBackdrop?,
    content: @Composable (PaddingValues) -> Unit,
) {
    val colors = APatchTheme.colors
    var dockVisible by remember(selectedPage) { mutableStateOf(true) }
    var touching by remember(selectedPage) { mutableStateOf(false) }
    var resumed by remember { mutableStateOf(false) }
    LifecycleResumeEffect(selectedPage) {
        dockVisible = true
        resumed = true
        onPauseOrDispose { resumed = false }
    }
    val showBottomBar = dockVisible
    LaunchedEffect(selectedPage, showBottomBar, resumed, touching) {
        if (showBottomBar && resumed && !touching) {
            delay(5_000)
            dockVisible = false
        }
    }
    val density = LocalDensity.current
    var dockHeight by remember { mutableStateOf(0.dp) }
    CompositionLocalProvider(
        LocalAPBottomBarPadding provides dockHeight,
        LocalAPBottomBarVisible provides showBottomBar,
    ) {
        val navigationInsets = WindowInsets.navigationBars.union(WindowInsets.displayCutout)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .pointerInput(selectedPage) {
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
            content(PaddingValues(bottom = dockHeight))
            APSnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter)
                    .windowInsetsPadding(navigationInsets.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                    .padding(bottom = if (showBottomBar) dockHeight + 12.dp else 12.dp),
            )
            AnimatedVisibility(
                visible = showBottomBar,
                modifier = Modifier.align(Alignment.BottomCenter)
                    .windowInsetsPadding(navigationInsets.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)),
                enter = slideInVertically(tween(250)) { it } + fadeIn(tween(210)),
                exit = slideOutVertically(tween(210)) { it } + fadeOut(tween(170)),
            ) {
                val dockInset = 6.dp
                val dockRadius = 24.dp
                val dockShape = RoundedCornerShape(dockRadius)
                val itemShape = RoundedCornerShape(dockRadius - dockInset)
                val showAllLabels = destinations.size == 2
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
                        .then(
                            if (backdrop != null) {
                                Modifier.blurEffect(
                                    backdrop = backdrop,
                                    shape = dockShape,
                                    blendColor = colors.surfaceDock.copy(alpha = 0.8f),
                                )
                            } else {
                                Modifier.background(colors.surfaceDock)
                            }
                        )
                        .border(1.dp, colors.border, dockShape)
                        .padding(dockInset)
                        .selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    destinations.forEachIndexed { index, destination ->
                        DockNavigationItem(
                            destination,
                            selected = selectedPage == index,
                            showAllLabels = showAllLabels,
                            shape = itemShape,
                        ) { onSelectPage(index) }
                    }
                }
            }
        }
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
