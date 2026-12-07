package me.bmax.apatch.util

import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.job

/**
 * Accumulates line-oriented process output and publishes a snapshot at most once per
 * [intervalMs]. [flush] publishes the final contents immediately.
 */
class LogBuffer(
    private val scope: CoroutineScope,
    private val intervalMs: Long = 100L,
    private val maxLength: Int? = null,
    private val onSnapshot: (String) -> Unit,
) {
    private val builder = StringBuilder()
    private var lastEmitAt = 0L
    private var pendingJob: Job? = null

    fun append(line: String) = synchronized(this) {
        builder.append(line).append('\n')
        trimLocked()

        val remaining = intervalMs - (SystemClock.elapsedRealtime() - lastEmitAt)
        if (remaining <= 0) {
            publishLocked()
        } else if (pendingJob == null) {
            pendingJob = scope.launch(Dispatchers.Default) {
                delay(remaining)
                synchronized(this@LogBuffer) {
                    if (pendingJob === coroutineContext.job) {
                        pendingJob = null
                        publishLocked()
                    }
                }
            }
        }
    }

    /** Clears the buffer and appends [line] in a single immediate update. */
    fun clearAndAppend(line: String) = synchronized(this) {
        builder.clear()
        if (line.isNotEmpty()) {
            builder.append(line).append('\n')
            trimLocked()
        }
        publishLocked()
    }

    fun clear() = clearAndAppend("")

    fun snapshot(): String = synchronized(this) { builder.toString() }

    /** Publishes the latest buffer immediately; call when the process finishes. */
    fun flush() = synchronized(this) { publishLocked() }

    private fun publishLocked() {
        pendingJob?.cancel()
        pendingJob = null
        lastEmitAt = SystemClock.elapsedRealtime()
        onSnapshot(builder.toString())
    }

    private fun trimLocked() {
        val limit = maxLength ?: return
        if (builder.length > limit) {
            builder.delete(0, builder.length - limit)
        }
    }
}
