package me.bmax.apatch.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import me.bmax.apatch.ui.theme.apatch.APatchTheme
import kotlin.coroutines.resume

enum class APSnackbarDuration(val millis: Long) {
    Short(3000L),
    Long(6000L),
}

enum class APSnackbarResult {
    Dismissed,
    ActionPerformed,
}

@Stable
data class APSnackbarData(
    val message: String,
    val actionLabel: String? = null,
    val duration: APSnackbarDuration = APSnackbarDuration.Short,
)

@Stable
class APSnackbarHostState {
    private val mutex = Mutex()
    var currentData by mutableStateOf<APSnackbarData?>(null)
        private set
    private var continuation: CancellableContinuation<APSnackbarResult>? = null

    suspend fun showSnackbar(
        message: String,
        actionLabel: String? = null,
        duration: APSnackbarDuration = APSnackbarDuration.Short,
    ): APSnackbarResult = mutex.withLock {
        try {
            return suspendCancellableCoroutine { cont ->
                continuation = cont
                currentData = APSnackbarData(message, actionLabel, duration)
                cont.invokeOnCancellation {
                    currentData = null
                    continuation = null
                }
            }
        } finally {
            currentData = null
            continuation = null
        }
    }

    fun performAction() {
        continuation?.let {
            if (it.isActive) it.resume(APSnackbarResult.ActionPerformed)
        }
    }

    fun dismiss() {
        continuation?.let {
            if (it.isActive) it.resume(APSnackbarResult.Dismissed)
        }
    }
}

@Composable
fun APSnackbarHost(
    hostState: APSnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val data = hostState.currentData
    val colors = APatchTheme.colors

    LaunchedEffect(data) {
        if (data != null) {
            delay(data.duration.millis)
            hostState.dismiss()
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedVisibility(
            visible = data != null,
            enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 2 },
            exit = fadeOut(tween(150)) + slideOutVertically(tween(180)) { it / 2 },
        ) {
            val current = data ?: return@AnimatedVisibility
            val shape = RoundedCornerShape(16.dp)
            Row(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .shadow(
                        elevation = if (colors.isDark) 12.dp else 8.dp,
                        shape = shape,
                        ambientColor = colors.scrim,
                        spotColor = colors.scrim,
                    )
                    .clip(shape)
                    .background(if (colors.isDark) colors.surfaceVariant else colors.textPrimary)
                    .border(1.dp, colors.borderStrong, shape)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                APText(
                    text = current.message,
                    style = APatchTheme.typography.bodyMedium,
                    color = if (colors.isDark) colors.textPrimary else colors.background,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (current.actionLabel != null) {
                    Spacer(Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.accent.copy(alpha = if (colors.isDark) 0.2f else 0.25f))
                            .clickable { hostState.performAction() }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        APText(
                            text = current.actionLabel,
                            style = APatchTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (colors.isDark) colors.accent else colors.accent.copy(alpha = 1f),
                        )
                    }
                }
            }
        }
    }
}
