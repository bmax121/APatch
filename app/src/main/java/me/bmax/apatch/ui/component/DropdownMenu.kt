package me.bmax.apatch.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import me.bmax.apatch.ui.theme.apatch.APatchTheme

private val LocalMenuActionsEnabled = compositionLocalOf { true }

@Composable
fun APDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    anchorHeight: Dp = 40.dp,
    openAbove: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val visibility = remember { MutableTransitionState(false) }
    visibility.targetState = expanded
    if (!expanded && !visibility.currentState && visibility.isIdle) return
    val colors = APatchTheme.colors
    val density = LocalDensity.current
    val shape = RoundedCornerShape(16.dp)
    val offsetY = with(density) {
        if (openAbove) -(anchorHeight + 8.dp).roundToPx() else (anchorHeight + 6.dp).roundToPx()
    }
    val alignment = if (openAbove) Alignment.BottomEnd else Alignment.TopEnd
    val origin = TransformOrigin(
        if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1f else 0f,
        if (openAbove) 1f else 0f,
    )
    val travel = with(density) { if (openAbove) 8.dp.roundToPx() else -8.dp.roundToPx() }

    Popup(
        alignment = alignment,
        offset = IntOffset(0, offsetY),
        onDismissRequest = { if (expanded) onDismissRequest() },
        properties = PopupProperties(focusable = true),
    ) {
        AnimatedVisibility(
            visibleState = visibility,
            enter = fadeIn(tween(150)) + scaleIn(
                initialScale = 0.86f,
                transformOrigin = origin,
                animationSpec = tween(240, easing = FastOutSlowInEasing),
            ) + slideInVertically(tween(240)) { travel },
            exit = fadeOut(tween(130)) + scaleOut(
                targetScale = 0.92f,
                transformOrigin = origin,
                animationSpec = tween(160),
            ) + slideOutVertically(tween(160)) { travel / 2 },
        ) {
            Column(
                modifier = modifier
                    .width(IntrinsicSize.Max)
                    .widthIn(min = 180.dp, max = 260.dp)
                    .shadow(
                        elevation = 16.dp,
                        shape = shape,
                        ambientColor = colors.scrim,
                        spotColor = colors.scrim,
                    )
                    .clip(shape)
                    .background(colors.surface, shape)
                    .border(1.dp, colors.borderStrong, shape)
                    .padding(6.dp),
            ) {
                CompositionLocalProvider(LocalMenuActionsEnabled provides expanded) {
                    content()
                }
            }
        }
    }
}

@Composable
fun APDropdownMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tint: Color = APatchTheme.colors.textPrimary,
    leading: @Composable (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(11.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(enabled = LocalMenuActionsEnabled.current, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(10.dp))
        } else if (icon != null) {
            APIcon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(10.dp))
        }
        APText(
            text = text,
            style = APatchTheme.typography.bodyMedium,
            color = tint,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}
