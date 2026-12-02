package me.bmax.apatch.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

private const val PressAlpha = 0.10f
private const val FocusAlpha = 0.08f
private const val HoverAlpha = 0.06f
private val pressIn = tween<Float>(70)
private val pressOut = tween<Float>(140)

internal val APPressIndication = APPressOverlayIndication()

internal data class APPressOverlayIndication(
    private val shape: Shape = RectangleShape,
    private val pressedScale: Float = 1f,
) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        PressNode(interactionSource, shape, pressedScale)

    private class PressNode(
        private val interactionSource: InteractionSource,
        private val shape: Shape,
        private val pressedScale: Float,
    ) : Modifier.Node(), DrawModifierNode {
        private val pressProgress = Animatable(0f)
        private var focused by mutableStateOf(false)
        private var hovered by mutableStateOf(false)

        override fun onAttach() {
            focused = false
            hovered = false
            coroutineScope.launch {
                pressProgress.snapTo(0f)
                interactionSource.interactions
                    .onEach { interaction ->
                        when (interaction) {
                            is FocusInteraction.Focus -> focused = true
                            is FocusInteraction.Unfocus -> focused = false
                            is HoverInteraction.Enter -> hovered = true
                            is HoverInteraction.Exit -> hovered = false
                        }
                    }
                    .filterIsInstance<PressInteraction>()
                    .collectLatest { interaction ->
                        when (interaction) {
                            is PressInteraction.Press -> pressProgress.animateTo(1f, pressIn)
                            is PressInteraction.Release -> {
                                // A quick tap in a scrollable list can report press and release together.
                                if (pressProgress.value < 0.25f) {
                                    pressProgress.animateTo(1f, pressIn)
                                }
                                pressProgress.animateTo(0f, pressOut)
                            }
                            is PressInteraction.Cancel -> pressProgress.animateTo(0f, pressOut)
                        }
                    }
            }
        }

        override fun ContentDrawScope.draw() {
            val progress = pressProgress.value
            val alpha = maxOf(
                PressAlpha * progress,
                if (focused) FocusAlpha else 0f,
                if (hovered) HoverAlpha else 0f,
            )
            scale(lerp(1f, pressedScale, progress)) {
                this@draw.drawContent()
                if (alpha > 0f) {
                    val outline = shape.createOutline(size, layoutDirection, this)
                    drawOutline(outline, Color.Black, alpha = alpha)
                }
            }
        }
    }
}
