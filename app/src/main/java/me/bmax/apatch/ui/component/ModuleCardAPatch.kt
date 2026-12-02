package me.bmax.apatch.ui.component

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

private const val MODULE_CARD_PRESSED_SCALE = 0.94f

@Composable
internal fun ModuleCardAPatch(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    val indication = APPressOverlayIndication(shape, pressedScale = MODULE_CARD_PRESSED_SCALE)
    val pressModifier = if (onClick != null) {
        Modifier.combinedClickable(
            interactionSource = null,
            indication = indication,
            onClick = onClick,
            onLongClick = onLongClick,
        )
    } else {
        val interactionSource = remember { MutableInteractionSource() }
        Modifier.observeModuleCardPress(interactionSource).indication(interactionSource, indication)
    }

    APSurface(
        modifier = modifier.fillMaxWidth().then(pressModifier),
        shape = shape,
        content = content,
    )
}

private fun Modifier.observeModuleCardPress(interactionSource: MutableInteractionSource): Modifier =
    pointerInput(interactionSource) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = true)
            val press = PressInteraction.Press(down.position)
            interactionSource.tryEmit(press)

            var released = false
            try {
                released = waitForUpOrCancellation() != null
            } finally {
                interactionSource.tryEmit(
                    if (released) PressInteraction.Release(press) else PressInteraction.Cancel(press)
                )
            }
        }
    }
