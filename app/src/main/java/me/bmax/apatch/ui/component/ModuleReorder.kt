package me.bmax.apatch.ui.component

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs

internal class ModuleReorder(private val state: LazyListState) {
    private var draggedId by mutableStateOf<String?>(null)
    private var top by mutableFloatStateOf(0f)
    private var order by mutableStateOf(emptyList<String>())

    fun <T> arranged(modules: List<T>, id: (T) -> String): List<T> {
        if (draggedId == null) return modules
        val positions = order.withIndex().associate { it.value to it.index }
        return modules.sortedBy { positions[id(it)] ?: Int.MAX_VALUE }
    }

    fun isDragging(id: String) = draggedId == id

    fun itemModifier(id: String): Modifier = Modifier.zIndex(1f).graphicsLayer {
        val item = state.layoutInfo.visibleItemsInfo.firstOrNull { it.key == id }
        translationY = if (item != null) top - item.offset else 0f
        scaleX = 1.02f
        scaleY = 1.02f
    }

    fun Modifier.dragModules(
        ids: List<String>,
        onDrop: (id: String, targetId: String) -> Unit,
    ): Modifier = pointerInput(ids) {
        if (ids.size < 2) return@pointerInput
        val edge = 56.dp.toPx()
        val maxSpeed = 900.dp.toPx()
        coroutineScope {
            var scrolling: Job? = null
            var finger = 0f
            fun stop() {
                scrolling?.cancel()
                draggedId = null
                order = emptyList()
            }
            try {
                detectDragGesturesAfterLongPress(
                    onDragStart = { touch ->
                        val layout = state.layoutInfo
                        val y = touch.y + layout.viewportStartOffset
                        val item = layout.visibleItemsInfo.firstOrNull {
                            it.key in ids && y >= it.offset && y < it.offset + it.size
                        }
                        if (item != null) {
                            top = item.offset.toFloat()
                            order = ids
                            draggedId = item.key as String
                            finger = y
                            scrolling = launch {
                                var previousFrame = withFrameNanos { it }
                                while (true) {
                                    val frame = withFrameNanos { it }
                                    val viewport = state.layoutInfo
                                    val fraction = when {
                                        finger < viewport.viewportStartOffset + edge ->
                                            (finger - viewport.viewportStartOffset) / edge - 1f
                                        finger > viewport.viewportEndOffset - edge ->
                                            1f - (viewport.viewportEndOffset - finger) / edge
                                        else -> 0f
                                    }
                                    if (fraction != 0f) {
                                        val seconds = ((frame - previousFrame) / 1e9f).coerceAtMost(0.032f)
                                        state.scrollBy(fraction.coerceIn(-1f, 1f) * maxSpeed * seconds)
                                        reorderVisible()
                                    }
                                    previousFrame = frame
                                }
                            }
                        }
                    },
                    onDragCancel = { stop() },
                    onDragEnd = {
                        val id = draggedId
                        val targetId = if (id == null) null else ids.getOrNull(order.indexOf(id))
                        stop()
                        if (id != null && targetId != null && id != targetId) onDrop(id, targetId)
                    },
                ) { _, delta ->
                    if (draggedId != null) {
                        top += delta.y
                        finger += delta.y
                        reorderVisible()
                    }
                }
            } finally {
                stop()
            }
        }
    }

    private fun reorderVisible() {
        val id = draggedId ?: return
        val items = state.layoutInfo.visibleItemsInfo
        val item = items.firstOrNull { it.key == id } ?: return
        val from = order.indexOf(id)
        val visiblePositions = items.map { order.indexOf(it.key) }.filter { it >= 0 }
        if (visiblePositions.zipWithNext().any { (first, second) -> first > second }) return
        val center = top + item.size / 2f
        val target = items.asSequence()
            .filter { it.key != id && it.key in order }
            .filter {
                val midpoint = it.offset + it.size / 2f
                if (it.index < item.index) center < midpoint else center > midpoint
            }
            .minByOrNull { abs(center - it.offset - it.size / 2f) } ?: return
        val to = order.indexOf(target.key)
        order = order.toMutableList().apply { add(to, removeAt(from)) }
    }
}
