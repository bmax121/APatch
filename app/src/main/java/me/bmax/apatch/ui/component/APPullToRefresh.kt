package me.bmax.apatch.ui.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import me.bmax.apatch.ui.theme.apatch.APatchTheme

@Composable
fun APPullToRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    topPaddingDp: androidx.compose.ui.unit.Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val density = LocalDensity.current
    val thresholdPx = with(density) { 80.dp.toPx() }
    val maxPullPx = with(density) { 120.dp.toPx() }
    var pullOffset by remember { mutableFloatStateOf(0f) }

    val connection = remember(isRefreshing, onRefresh) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y < 0f && pullOffset > 0f) {
                    val consumed = available.y.coerceAtLeast(-pullOffset)
                    pullOffset += consumed
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (!isRefreshing && source == NestedScrollSource.UserInput && available.y > 0f) {
                    val newOffset = (pullOffset + available.y * 0.45f).coerceIn(0f, maxPullPx)
                    val used = newOffset - pullOffset
                    pullOffset = newOffset
                    return Offset(0f, if (used > 0f) available.y else 0f)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (!isRefreshing && pullOffset >= thresholdPx) {
                    onRefresh()
                }
                pullOffset = 0f
                return Velocity.Zero
            }
        }
    }

    val indicatorOffset by animateDpAsState(
        targetValue = when {
            isRefreshing -> 16.dp
            pullOffset > 0f -> with(density) { (pullOffset * 0.55f).toDp() }
            else -> (-48).dp
        },
        animationSpec = spring(),
        label = "pullOffset",
    )

    val colors = APatchTheme.colors
    val visibleAlpha = if (isRefreshing || pullOffset > 8f) 1f else 0f

    Box(modifier = modifier.nestedScroll(connection)) {
        content()

        if (visibleAlpha > 0f) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = topPaddingDp)
                    .offset(y = indicatorOffset)
                    .alpha(visibleAlpha)
                    .size(40.dp)
                    .shadow(6.dp, CircleShape)
                    .clip(CircleShape)
                    .background(colors.surface, CircleShape)
                    .border(1.dp, colors.borderStrong, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                APCircularProgress(size = 20.dp, strokeWidth = 2.4.dp)
            }
        }
    }
}
