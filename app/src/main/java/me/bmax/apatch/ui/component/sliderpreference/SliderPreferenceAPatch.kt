package me.bmax.apatch.ui.component.sliderpreference

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import me.bmax.apatch.ui.component.APIcon
import me.bmax.apatch.ui.component.APText
import me.bmax.apatch.ui.theme.apatch.APatchTheme

@Composable
fun SliderPreferenceAPatch(
    title: String,
    value: Float,
    onValueChangeFinished: (Float) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    icon: ImageVector? = null,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    valueTextFormatter: (Float) -> String = { "${(it * 100).toInt()}%" },
    onClick: (() -> Unit)? = null,
) {
    val colors = APatchTheme.colors
    var sliderValue by remember(value) { mutableFloatStateOf(value) }
    val interactionSource = remember { MutableInteractionSource() }
    val cardIndication = if (onClick != null) LocalIndication.current else null
    val headerClick = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick,
        )
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .indication(interactionSource, cardIndication),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(headerClick)
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(colors.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    APIcon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp),
                        tint = colors.textSecondary,
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                APText(
                    text = title,
                    style = APatchTheme.typography.bodyLarge,
                    color = colors.textPrimary,
                )
                if (summary != null) {
                    APText(
                        text = summary,
                        style = APatchTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))
            APText(
                text = valueTextFormatter(sliderValue),
                style = APatchTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        }

        val trackColor = colors.surfaceVariant
        val activeColor = colors.accent
        val span = (valueRange.endInclusive - valueRange.start).takeIf { it > 0f } ?: 1f
        var widthPx by remember { mutableFloatStateOf(1f) }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .padding(horizontal = 16.dp)
                .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(valueRange, widthPx) {
                    fun valueAt(x: Float): Float {
                        val fraction = (x / widthPx).coerceIn(0f, 1f)
                        return valueRange.start + fraction * span
                    }

                    awaitEachGesture {
                        val down = awaitFirstDown()
                        sliderValue = valueAt(down.position.x)
                        down.consume()
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                onValueChangeFinished(sliderValue)
                                break
                            }
                            sliderValue = valueAt(change.position.x)
                            change.consume()
                        }
                    }
                },
        ) {
            val trackHeight = 6.dp.toPx()
            val thumbRadius = 10.dp.toPx()
            val trackY = (size.height - trackHeight) / 2f
            val fraction = ((sliderValue - valueRange.start) / span).coerceIn(0f, 1f)
            val corner = CornerRadius(trackHeight / 2f)

            drawRoundRect(
                color = trackColor,
                topLeft = Offset(0f, trackY),
                size = Size(size.width, trackHeight),
                cornerRadius = corner,
            )
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(0f, trackY),
                size = Size(size.width * fraction, trackHeight),
                cornerRadius = corner,
            )
            drawCircle(
                color = activeColor,
                radius = thumbRadius,
                center = Offset(
                    x = thumbRadius + (size.width - thumbRadius * 2f) * fraction,
                    y = size.height / 2f,
                ),
            )
        }
    }
}
